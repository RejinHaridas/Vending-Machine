package com.example.myapplication.inventory

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

enum class SlotStatus { OK, FAULTY, DISABLED }

enum class EventType {
    DISPENSE_REQUESTED,   // written just before the UART command is sent
    DISPENSE_OK,          // STM32 reported PRODUCT DISPENSED (drop sensor confirmed)
    DISPENSE_FAILED,      // STM32 reported PRODUCT DISPENSE FAILED
    DISPENSE_UNKNOWN,     // app/power died before a result arrived
    RESTOCK,
    ADJUST,
    FAULT_CLEARED
}

/** One sellable product. [id] is the product number sent in the UART frame. */
@Entity(tableName = "product")
data class Product(
    @PrimaryKey val id: Int,
    val name: String,
    val pricePaise: Long,          // store money as integer paise, never Float/Double
    val imageUri: String? = null
)

/** One physical slot = one motor. [motorNo] is 1..30. */
@Entity(tableName = "slot", indices = [Index("productId")])
data class Slot(
    @PrimaryKey val motorNo: Int,
    val productId: Int,
    val stock: Int,
    val capacity: Int,
    val refrigerated: Boolean,
    val status: SlotStatus = SlotStatus.OK,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Append-only log of every stock change. It is the audit trail and also the
 * outbox for syncing to the backend: the server dedupes on [eventId].
 */
@Entity(tableName = "stock_event", indices = [Index("synced"), Index("jobId")])
data class StockEvent(
    @PrimaryKey val eventId: String = UUID.randomUUID().toString(),
    val jobId: String?,            // groups REQUESTED with its OK/FAILED/UNKNOWN
    val orderId: String?,          // links to the payment, needed for refunds
    val motorNo: Int,
    val productId: Int,
    val type: EventType,
    val delta: Int,                // stock change applied by this event
    val stockAfter: Int,
    val createdAt: Long = System.currentTimeMillis(),
    val synced: Boolean = false
)
