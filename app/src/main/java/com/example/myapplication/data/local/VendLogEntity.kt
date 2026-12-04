package com.example.myapplication.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vend_logs")
data class VendLogEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val productId: Int,

    val productName: String,

    val slotNumber: Int,

    val motorNumber: Int,

    val quantity: Int,

    val timestamp: Long = System.currentTimeMillis(),

    val result: String
)