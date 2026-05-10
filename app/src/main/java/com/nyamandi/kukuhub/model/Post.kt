package com.nyamandi.kukuhub.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class Post(
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userPhotoUrl: String = "",
    val content: String = "",
    val caption: String = "",
    val imageUrl: String = "",
    val category: String = "General",
    val likes: Int = 0,
    val likedBy: List<String> = emptyList(),
    val comments: Int = 0,
    val timestamp: Timestamp = Timestamp.now()
) {
    val displayContent: String
        get() = content.ifEmpty { caption }
}
