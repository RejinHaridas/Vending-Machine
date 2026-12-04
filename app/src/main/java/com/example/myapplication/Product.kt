package com.example.myapplication

data class Product(
    val id: Int,
    val name: String,
    val price: Double,
    val slotNumber: Int,
    val motorNumber: Byte,
    val imageRes: Int,
    val available: Boolean = true
)

data class CartItem(
    val product: Product,
    val quantity: Int
)