package com.nyamandi.kukuhub.model

import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class HealthLog(
    @get:Exclude val id: String = "",
    val uid: String = "",
    val date: Long = System.currentTimeMillis(),
    val note: String = "",
    val symptoms: String = "",
    val actionTaken: String = ""
)
