package com.nyamandi.kukuhub.viewmodel

import android.app.Application
import android.location.Location
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import com.nyamandi.kukuhub.model.Agrovet
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.osmdroid.util.GeoPoint

class NearbyViewModel(application: Application) : AndroidViewModel(application) {

    private val firestore = FirebaseFirestore.getInstance()

    private val _agrovets = MutableStateFlow<List<Agrovet>>(emptyList())
    val agrovets = _agrovets.asStateFlow()

    private val _userLocation = MutableStateFlow<GeoPoint?>(null)
    val userLocation = _userLocation.asStateFlow()

    private val _selectedAgrovet = MutableStateFlow<Agrovet?>(null)
    val selectedAgrovet = _selectedAgrovet.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    // Type filter: null = all, "vet" = vets only, "agrovet" = agrovets only
    private val _typeFilter = MutableStateFlow<String?>(null)
    var currentTypeFilter: String? by mutableStateOf(null)
        private set

    val filteredAgrovets = combine(_agrovets, _searchQuery, _typeFilter) { agrovets, query, type ->
        agrovets.filter { agrovet ->
            val matchesQuery = query.isBlank() ||
                    agrovet.name.contains(query, ignoreCase = true) ||
                    agrovet.county.contains(query, ignoreCase = true) ||
                    agrovet.services.contains(query, ignoreCase = true)
            val matchesType = type == null || agrovet.type == type
            matchesQuery && matchesType
        }.sortedBy { agrovet ->
            // Sort by distance if user location is available
            val userLoc = _userLocation.value
            if (userLoc != null) {
                val results = FloatArray(1)
                Location.distanceBetween(
                    userLoc.latitude, userLoc.longitude,
                    agrovet.latitude, agrovet.longitude,
                    results
                )
                results[0]
            } else {
                Float.MAX_VALUE
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    init {
        loadAgrovets()
    }

    fun loadAgrovets() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val snapshot = firestore.collection("agrovets").get().await()
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Agrovet::class.java)?.copy(id = doc.id)
                }
                if (list.isEmpty()) {
                    _agrovets.value = getSampleAgrovets()
                } else {
                    _agrovets.value = list
                }
            } catch (e: Exception) {
                _agrovets.value = getSampleAgrovets()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun setUserLocation(lat: Double, lon: Double) {
        _userLocation.value = GeoPoint(lat, lon)
    }

    fun selectAgrovet(agrovet: Agrovet?) {
        _selectedAgrovet.value = agrovet
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setTypeFilter(type: String?) {
        currentTypeFilter = type
        _typeFilter.value = type
    }

    fun calculateDistance(agrovet: Agrovet): String {
        val userLoc = _userLocation.value ?: return "Unknown"
        val results = FloatArray(1)
        Location.distanceBetween(
            userLoc.latitude, userLoc.longitude,
            agrovet.latitude, agrovet.longitude,
            results
        )
        val distanceKm = results[0] / 1000
        return if (distanceKm < 1) {
            "${results[0].toInt()} m"
        } else {
            String.format("%.1f km", distanceKm)
        }
    }

    private fun getSampleAgrovets(): List<Agrovet> {
        return listOf(
            Agrovet(
                id = "1",
                name = "Kisumu Agrovet Supplies",
                latitude = -0.1022,
                longitude = 34.7617,
                phone = "+254 712 345 678",
                county = "Kisumu",
                services = "Feeds, Vaccines, Equipment, Day-old chicks",
                type = "agrovet"
            ),
            Agrovet(
                id = "2",
                name = "Dr. Ochieng Veterinary Clinic",
                latitude = -0.0917,
                longitude = 34.7689,
                phone = "+254 723 456 789",
                county = "Kisumu",
                services = "Treatment, Vaccination, Surgery, Consultation",
                type = "vet"
            ),
            Agrovet(
                id = "3",
                name = "Nakuru Farmers Depot",
                latitude = -0.2833,
                longitude = 36.0667,
                phone = "+254 734 567 890",
                county = "Nakuru",
                services = "Day-old chicks, Feed, Medicines, Equipment",
                type = "agrovet"
            ),
            Agrovet(
                id = "4",
                name = "Nairobi Poultry Centre",
                latitude = -1.2921,
                longitude = 36.8219,
                phone = "+254 745 678 901",
                county = "Nairobi",
                services = "Full poultry solutions, Feed, Vaccines",
                type = "agrovet"
            ),
            Agrovet(
                id = "5",
                name = "Dr. Wanjiku Animal Health",
                latitude = -1.2845,
                longitude = 36.8256,
                phone = "+254 756 789 012",
                county = "Nairobi",
                services = "Vaccination, Deworming, Consultation, Lab tests",
                type = "vet"
            ),
            Agrovet(
                id = "6",
                name = "Mombasa Vet Services",
                latitude = -4.0435,
                longitude = 39.6682,
                phone = "+254 767 890 123",
                county = "Mombasa",
                services = "Animal health, Surgery, Vaccination",
                type = "vet"
            ),
            Agrovet(
                id = "7",
                name = "Coast Agrovets Ltd",
                latitude = -4.0534,
                longitude = 39.6584,
                phone = "+254 778 901 234",
                county = "Mombasa",
                services = "Feeds, Medicines, Poultry equipment",
                type = "agrovet"
            )
        )
    }
}