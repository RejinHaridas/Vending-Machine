package com.example.myapplication

import android.app.Application
import com.example.myapplication.inventory.InventoryDb
import com.example.myapplication.inventory.InventoryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class VmcApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val inventory by lazy { InventoryRepository(InventoryDb.get(this)) }

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            inventory.seedIfEmpty(defaultProductId = 1)
            inventory.recoverInterruptedJobs()
        }
    }
}