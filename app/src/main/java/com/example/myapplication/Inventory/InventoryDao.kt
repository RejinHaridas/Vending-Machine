package com.example.myapplication.inventory

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface InventoryDao {

    // ---- reads ----
    @Query("SELECT * FROM slot ORDER BY motorNo")
    fun observeSlots(): Flow<List<Slot>>

    @Query("SELECT * FROM product ORDER BY id")
    fun observeProducts(): Flow<List<Product>>

    @Query("SELECT * FROM slot WHERE motorNo = :motorNo")
    suspend fun getSlot(motorNo: Int): Slot?

    @Query("SELECT COUNT(*) FROM slot")
    suspend fun slotCount(): Int

    // ---- writes ----
    @Upsert suspend fun upsertProduct(product: Product)
    @Upsert suspend fun upsertSlot(slot: Slot)

    /** Atomic guard: only decrements when stock > 0, returns rows changed (0 or 1). */
    @Query("UPDATE slot SET stock = stock - 1, updatedAt = :now WHERE motorNo = :motorNo AND stock > 0")
    suspend fun decrementStock(motorNo: Int, now: Long): Int

    @Query("UPDATE slot SET stock = :stock, updatedAt = :now WHERE motorNo = :motorNo")
    suspend fun setStock(motorNo: Int, stock: Int, now: Long)

    @Query("UPDATE slot SET status = :status, updatedAt = :now WHERE motorNo = :motorNo")
    suspend fun setStatus(motorNo: Int, status: SlotStatus, now: Long)

    // ---- event log / sync outbox ----
    @Insert suspend fun insertEvent(event: StockEvent)

    @Query("SELECT * FROM stock_event WHERE jobId = :jobId AND type = 'DISPENSE_REQUESTED' LIMIT 1")
    suspend fun getRequest(jobId: String): StockEvent?

    @Query(
        "SELECT COUNT(*) FROM stock_event WHERE jobId = :jobId " +
            "AND type IN ('DISPENSE_OK','DISPENSE_FAILED','DISPENSE_UNKNOWN')"
    )
    suspend fun terminalCount(jobId: String): Int

    /** Requests that never got a result (app killed or power cut mid-dispense). */
    @Query(
        "SELECT * FROM stock_event WHERE type = 'DISPENSE_REQUESTED' AND jobId NOT IN (" +
            "SELECT jobId FROM stock_event WHERE jobId IS NOT NULL " +
            "AND type IN ('DISPENSE_OK','DISPENSE_FAILED','DISPENSE_UNKNOWN'))"
    )
    suspend fun openJobs(): List<StockEvent>

    @Query("SELECT * FROM stock_event WHERE synced = 0 ORDER BY createdAt LIMIT :limit")
    suspend fun unsyncedEvents(limit: Int): List<StockEvent>

    @Query("UPDATE stock_event SET synced = 1 WHERE eventId IN (:ids)")
    suspend fun markSynced(ids: List<String>)
}

@Database(
    entities = [Product::class, Slot::class, StockEvent::class],
    version = 1,
    exportSchema = false
)
abstract class InventoryDb : RoomDatabase() {
    abstract fun dao(): InventoryDao

    companion object {
        @Volatile private var instance: InventoryDb? = null

        fun get(context: Context): InventoryDb =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext, InventoryDb::class.java, "inventory.db"
                ).build().also { instance = it }
            }
    }
}
