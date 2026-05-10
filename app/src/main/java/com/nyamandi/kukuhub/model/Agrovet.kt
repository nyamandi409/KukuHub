package com.nyamandi.kukuhub.model



data class Agrovet(
    val id: String = "",
    val name: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val phone: String = "",
    val county: String = "",
    val services: String = "",
    val type: String = "agrovet"
)