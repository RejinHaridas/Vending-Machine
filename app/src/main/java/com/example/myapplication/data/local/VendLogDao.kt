package com.example.myapplication.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VendLogDao {

    // ------------------------------------------------
    // INSERT A NEW VEND LOG
    // ------------------------------------------------

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVendLog(
        vendLog: VendLogEntity
    )


    // ------------------------------------------------
    // GET ALL LOGS
    // Latest logs appear first
    // ------------------------------------------------

    @Query(
        """
        SELECT * FROM vend_logs
        ORDER BY timestamp DESC
        """
    )
    fun getAllLogs(): Flow<List<VendLogEntity>>


    // ------------------------------------------------
    // GET ONLY SUCCESSFUL VENDS
    // ------------------------------------------------

    @Query(
        """
        SELECT * FROM vend_logs
        WHERE result = 'SUCCESS'
        ORDER BY timestamp DESC
        """
    )
    fun getSuccessfulLogs(): Flow<List<VendLogEntity>>


    // ------------------------------------------------
    // GET FAILED VENDS
    // ------------------------------------------------

    @Query(
        """
        SELECT * FROM vend_logs
        WHERE result != 'SUCCESS'
        ORDER BY timestamp DESC
        """
    )
    fun getFailedLogs(): Flow<List<VendLogEntity>>
}