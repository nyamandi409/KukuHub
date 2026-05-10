package com.nyamandi.kukuhub.model

data class SaleItem(
    val id: String = "",
    val sellerUid: String = "",
    val sellerName: String = "",
    val sellerPhone: String = "",
    val name: String = "",
    val price: Int = 0,
    val description: String = "",
    val imageUrl: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
