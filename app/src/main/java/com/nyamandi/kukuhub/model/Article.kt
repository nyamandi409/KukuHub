package com.nyamandi.kukuhub.model

data class Article(
    val id: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = "",
    val imageUrl: String = "",
    val source: String = "",
    val createdAt: Long = 0
)