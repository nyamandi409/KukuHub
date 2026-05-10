package com.nyamandi.kukuhub.model

import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

@IgnoreExtraProperties
data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    
    @get:PropertyName("profilePicUrl")
    @set:PropertyName("profilePicUrl")
    var profilePhotoUrl: String = "",
    
    val county: String = "",
    val location: String = "",
    
    val flockCount: Int = 0,
    val flockBreed: String = "",
    
    @get:PropertyName("flockAge")
    @set:PropertyName("flockAge")
    var flockAgeDays: Int = 0,
    
    @get:PropertyName("nearestAgrovet")
    @set:PropertyName("nearestAgrovet")
    var nearestAgrovetName: String = "",
    
    val nearestAgrovetPhone: String = "",
    val bio: String = "",
    val bannerUrl: String = "",
    val username: String = ""
)
