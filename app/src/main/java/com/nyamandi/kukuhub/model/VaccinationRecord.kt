package com.nyamandi.kukuhub.model

import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class VaccinationRecord(
    @get:Exclude val id: String = "",
    val uid: String = "",
    val vaccineName: String = "",
    val dateAdministered: Long = System.currentTimeMillis(),
    val nextDueDate: Long? = null,
    val administeredBy: String = ""
)
