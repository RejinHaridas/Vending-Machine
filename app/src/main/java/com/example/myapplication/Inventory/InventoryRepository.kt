package com.example.myapplication.inventory

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * Single entry point for all stock changes.
 *
 * Dispense lifecycle (stock is only reduced when the drop sensor confirms):
 *   1. beginDispense()      -> logs DISPENSE_REQUESTED, returns a jobId (null = cannot sell)
 *   2. send the UART command (your existing code)
 *   3. onDispensed(jobId)   -> stock - 1, logs DISPENSE_OK
 *      onDispenseFailed()   -> slot marked FAULTY, stock unchanged, logs DISPENSE_FAILED
 *
 * All methods are suspend; Room runs them off the main thread.
 */
class InventoryRepository(
    private val db: InventoryDb,
    private val lowStockThreshold: Int = 2
) {
    private val dao = db.dao()

    val slots: Flow<List<Slot>> = dao.observeSlots()
    val products: Flow<List<Product>> = dao.observeProducts()

    /** Slots the operator should visit: nearly empty, empty, or not OK. */
    val needsAttention: Flow<List<Slot>> = slots.map { list ->
        list.filter { it.stock <= lowStockThreshold || it.status != SlotStatus.OK }
    }

    // ---------------- selling ----------------

    suspend fun canSell(motorNo: Int, qty: Int = 1): Boolean {
        val s = dao.getSlot(motorNo) ?: return false
        return s.status == SlotStatus.OK && s.stock >= qty
    }

    suspend fun beginDispense(motorNo: Int, orderId: String?): String? = db.withTransaction {
        val s = dao.getSlot(motorNo) ?: return@withTransaction null
        if (s.status != SlotStatus.OK || s.stock < 1) return@withTransaction null
        val jobId = UUID.randomUUID().toString()
        dao.insertEvent(
            StockEvent(
                jobId = jobId, orderId = orderId, motorNo = motorNo, productId = s.productId,
                type = EventType.DISPENSE_REQUESTED, delta = 0, stockAfter = s.stock
            )
        )
        jobId
    }

    suspend fun onDispensed(jobId: String) = db.withTransaction {
        val req = dao.getRequest(jobId) ?: return@withTransaction
        if (dao.terminalCount(jobId) > 0) return@withTransaction   // duplicate reply, ignore
        val changed = dao.decrementStock(req.motorNo, System.currentTimeMillis())
        val after = dao.getSlot(req.motorNo)?.stock ?: 0
        dao.insertEvent(
            StockEvent(
                jobId = jobId, orderId = req.orderId, motorNo = req.motorNo,
                productId = req.productId, type = EventType.DISPENSE_OK,
                delta = if (changed > 0) -1 else 0, stockAfter = after
            )
        )
    }

    /** Failed drop: the order's payment needs a refund/retry, keyed by orderId in the event. */
    suspend fun onDispenseFailed(jobId: String) = db.withTransaction {
        val req = dao.getRequest(jobId) ?: return@withTransaction
        if (dao.terminalCount(jobId) > 0) return@withTransaction
        val now = System.currentTimeMillis()
        dao.setStatus(req.motorNo, SlotStatus.FAULTY, now)
        val after = dao.getSlot(req.motorNo)?.stock ?: 0
        dao.insertEvent(
            StockEvent(
                jobId = jobId, orderId = req.orderId, motorNo = req.motorNo,
                productId = req.productId, type = EventType.DISPENSE_FAILED,
                delta = 0, stockAfter = after
            )
        )
    }

    // ---- Simple path: one call from your EXISTING confirmation handlers ----
    // No jobId needed. Use these if your code already tracks the dispense result.
    // (They don't cover a power cut mid-dispense; beginDispense() does.)

    /** Call where your code already handles "PRODUCT DISPENSED". */
    suspend fun recordDispensed(motorNo: Int, orderId: String?) = db.withTransaction {
        val s = dao.getSlot(motorNo) ?: return@withTransaction
        val changed = dao.decrementStock(motorNo, System.currentTimeMillis())
        val after = dao.getSlot(motorNo)?.stock ?: 0
        dao.insertEvent(
            StockEvent(
                jobId = UUID.randomUUID().toString(), orderId = orderId, motorNo = motorNo,
                productId = s.productId, type = EventType.DISPENSE_OK,
                delta = if (changed > 0) -1 else 0, stockAfter = after
            )
        )
    }

    /** Call where your code already handles "PRODUCT DISPENSE FAILED". */
    suspend fun recordFailed(motorNo: Int, orderId: String?) = db.withTransaction {
        val s = dao.getSlot(motorNo) ?: return@withTransaction
        dao.setStatus(motorNo, SlotStatus.FAULTY, System.currentTimeMillis())
        dao.insertEvent(
            StockEvent(
                jobId = UUID.randomUUID().toString(), orderId = orderId, motorNo = motorNo,
                productId = s.productId, type = EventType.DISPENSE_FAILED,
                delta = 0, stockAfter = s.stock
            )
        )
    }

    /** Call once at app start. Anything left open means a reply was never received. */
    suspend fun recoverInterruptedJobs() = db.withTransaction {
        val now = System.currentTimeMillis()
        for (req in dao.openJobs()) {
            dao.setStatus(req.motorNo, SlotStatus.FAULTY, now)   // operator must verify the slot
            val after = dao.getSlot(req.motorNo)?.stock ?: 0
            dao.insertEvent(
                StockEvent(
                    jobId = req.jobId, orderId = req.orderId, motorNo = req.motorNo,
                    productId = req.productId, type = EventType.DISPENSE_UNKNOWN,
                    delta = 0, stockAfter = after
                )
            )
        }
    }

    // ---------------- operator / admin ----------------

    suspend fun restock(motorNo: Int, newCount: Int) = db.withTransaction {
        val s = dao.getSlot(motorNo) ?: return@withTransaction
        val count = newCount.coerceIn(0, s.capacity)
        dao.setStock(motorNo, count, System.currentTimeMillis())
        dao.insertEvent(
            StockEvent(
                jobId = null, orderId = null, motorNo = motorNo, productId = s.productId,
                type = EventType.RESTOCK, delta = count - s.stock, stockAfter = count
            )
        )
    }

    suspend fun clearFault(motorNo: Int) = db.withTransaction {
        val s = dao.getSlot(motorNo) ?: return@withTransaction
        dao.setStatus(motorNo, SlotStatus.OK, System.currentTimeMillis())
        dao.insertEvent(
            StockEvent(
                jobId = null, orderId = null, motorNo = motorNo, productId = s.productId,
                type = EventType.FAULT_CLEARED, delta = 0, stockAfter = s.stock
            )
        )
    }

    suspend fun disableSlot(motorNo: Int) =
        dao.setStatus(motorNo, SlotStatus.DISABLED, System.currentTimeMillis())

    suspend fun upsertProduct(product: Product) = dao.upsertProduct(product)

    /** Assign a product to a slot (price/name live on the product, not the slot). */
    suspend fun assignProduct(motorNo: Int, productId: Int, capacity: Int, stock: Int) {
        val old = dao.getSlot(motorNo)
        dao.upsertSlot(
            Slot(
                motorNo = motorNo, productId = productId, stock = stock.coerceIn(0, capacity),
                capacity = capacity, refrigerated = old?.refrigerated ?: isRefrigerated(motorNo),
                status = old?.status ?: SlotStatus.OK
            )
        )
    }

    /** First-run setup: creates the 30 slots, all empty, pointing at [defaultProductId]. */
    suspend fun seedIfEmpty(defaultProductId: Int, capacity: Int = 10, slotCount: Int = 30) {
        if (dao.slotCount() > 0) return
        for (m in 1..slotCount) {
            dao.upsertSlot(
                Slot(
                    motorNo = m, productId = defaultProductId, stock = 0,
                    capacity = capacity, refrigerated = isRefrigerated(m)
                )
            )
        }
    }

    // ---------------- backend sync (outbox) ----------------

    suspend fun pendingSyncBatch(limit: Int = 50): List<StockEvent> = dao.unsyncedEvents(limit)

    suspend fun markSynced(events: List<StockEvent>) {
        if (events.isNotEmpty()) dao.markSynced(events.map { it.eventId })
    }

    // Assumes 6 rows x 5 slots, numbered 1..30 row by row from the top.
    // The bottom two rows (21..30) are the chilled ones. Change this if your
    // motor numbering follows a different wiring order.
    private fun isRefrigerated(motorNo: Int) = motorNo > 20
}
