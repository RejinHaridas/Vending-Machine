package com.example.myapplication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.myapplication.inventory.InventoryRepository
import com.example.myapplication.repository.VendLogRepository

class VendingViewModelFactory(
    private val repository: VendLogRepository,
    private val transport: VmcTransport,
    private val inventoryRepo: InventoryRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(VendingViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return VendingViewModel(
                repository,
                transport,
                inventoryRepo
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}