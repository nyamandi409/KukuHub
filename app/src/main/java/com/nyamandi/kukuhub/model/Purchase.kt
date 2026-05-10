package com.nyamandi.kukuhub.model

data class Purchase(
    val id: String = "",
    val uid: String = "",
    val itemName: String = "",
    val price: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)