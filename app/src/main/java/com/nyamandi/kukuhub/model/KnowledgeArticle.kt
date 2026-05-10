package com.nyamandi.kukuhub.model

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class KnowledgeArticle(
    val id: String = "",
    val category: String = "",
    val title: String = "",
    val content: String = "",
    val symptoms: String = "",
    val treatment: String = "",
    val prevention: String = "",
    val imageUrl: String = "",
    val source: String = "",
    val tags: List<String> = emptyList()
)

