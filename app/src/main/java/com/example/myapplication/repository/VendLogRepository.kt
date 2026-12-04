package com.example.myapplication.repository

import com.example.myapplication.data.local.VendLogDao
import com.example.myapplication.data.local.VendLogEntity
import kotlinx.coroutines.flow.Flow

class VendLogRepository(
    private val vendLogDao: VendLogDao
) {

    // ---------------------------------------------
    // SAVE A VENDING LOG
    // ---------------------------------------------

    suspend fun insertLog(
        vendLog: VendLogEntity
    ) {
        vendLogDao.insertVendLog(vendLog)
    }


    // ---------------------------------------------
    // GET ALL LOGS
    // ---------------------------------------------

    fun getAllLogs(): Flow<List<VendLogEntity>> {
        return vendLogDao.getAllLogs()
    }


    // ---------------------------------------------
    // GET SUCCESSFUL VENDS
    // ---------------------------------------------

    fun getSuccessfulLogs(): Flow<List<VendLogEntity>> {
        return vendLogDao.getSuccessfulLogs()
    }


    // ---------------------------------------------
    // GET FAILED VENDS
    // ---------------------------------------------

    fun getFailedLogs(): Flow<List<VendLogEntity>> {
        return vendLogDao.getFailedLogs()
    }
}