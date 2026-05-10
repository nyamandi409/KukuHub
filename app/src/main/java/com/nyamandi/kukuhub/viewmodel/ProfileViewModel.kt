package com.nyamandi.kukuhub.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nyamandi.kukuhub.model.HealthLog
import com.nyamandi.kukuhub.model.Purchase
import com.nyamandi.kukuhub.model.SaleItem
import com.nyamandi.kukuhub.model.UserProfile
import com.nyamandi.kukuhub.model.VaccinationRecord
import com.nyamandi.kukuhub.repository.CloudinaryRepository
import com.nyamandi.kukuhub.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    private val repository: ProfileRepository = ProfileRepository(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {

    private val firestore = FirebaseFirestore.getInstance()

    private val _uid = MutableStateFlow(auth.currentUser?.uid ?: "")
    private val uid: String get() = _uid.value

    val profile = _uid.flatMapLatest { id ->
        repository.getUserProfile(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfile())

    val healthLogs = _uid.flatMapLatest { id ->
        repository.getHealthLogs(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vaccinations = _uid.flatMapLatest { id ->
        repository.getVaccinations(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _purchases = MutableStateFlow<List<Purchase>>(emptyList())
    val purchases = _purchases.asStateFlow()

    private val _saleItems = MutableStateFlow<List<SaleItem>>(emptyList())
    val saleItems = _saleItems.asStateFlow()

    private val _selectedSaleItem = MutableStateFlow<SaleItem?>(null)
    val selectedSaleItem = _selectedSaleItem.asStateFlow()

    private val _isEditing = MutableStateFlow(false)
    val isEditing = _isEditing.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    init {
        loadPurchases()
        loadSaleItems()
    }

    private fun loadPurchases() {
        viewModelScope.launch {
            try {
                if (uid.isEmpty()) return@launch
                val snapshot = firestore
                    .collection("users").document(uid)
                    .collection("purchases")
                    .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                    .get()
                    .await()
                _purchases.value = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Purchase::class.java)?.copy(id = doc.id)
                }
            } catch (e: Exception) {
                _purchases.value = emptyList()
            }
        }
    }

    private fun loadSaleItems() {
        viewModelScope.launch {
            try {
                val snapshot = firestore.collection("sale_items")
                    .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                    .get()
                    .await()
                _saleItems.value = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(SaleItem::class.java)?.copy(id = doc.id)
                }
            } catch (e: Exception) {
                _saleItems.value = emptyList()
            }
        }
    }

    fun fetchSaleItem(itemId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val doc = firestore.collection("sale_items").document(itemId).get().await()
                _selectedSaleItem.value = doc.toObject(SaleItem::class.java)?.copy(id = doc.id)
            } catch (e: Exception) {
                _error.value = "Failed to load item: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun addSaleItem(name: String, price: Int, description: String, imageUrl: String = "") {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val item = SaleItem(
                    sellerUid = uid,
                    sellerName = profile.value.name,
                    sellerPhone = profile.value.phone,
                    name = name,
                    price = price,
                    description = description,
                    imageUrl = imageUrl
                )
                firestore.collection("sale_items").add(item).await()
                loadSaleItems()
            } catch (e: Exception) {
                _error.value = "Failed to add item: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteSaleItem(itemId: String) {
        viewModelScope.launch {
            try {
                firestore.collection("sale_items").document(itemId).delete().await()
                loadSaleItems()
            } catch (e: Exception) {
                _error.value = "Failed to delete item: ${e.message}"
            }
        }
    }

    fun purchaseHen(henType: String, price: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                if (uid.isEmpty()) return@launch
                val purchase = Purchase(
                    uid = uid,
                    itemName = henType,
                    price = price,
                    timestamp = System.currentTimeMillis()
                )
                firestore.collection("users").document(uid)
                    .collection("purchases")
                    .add(purchase)
                    .await()
                loadPurchases()
            } catch (e: Exception) {
                _error.value = "Purchase failed: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun uploadProfilePhoto(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val cloudinary = CloudinaryRepository(context)
                val result = cloudinary.uploadImage(uri)
                val url = result.getOrElse { throw it }
                
                repository.updateUserProfile(uid, mapOf("profilePicUrl" to url))
                _error.value = null
            } catch (e: Exception) {
                _error.value = "Photo upload failed: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun toggleEdit() {
        _isEditing.value = !_isEditing.value
    }

    fun updateField(field: String, value: Any) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                repository.updateUserProfile(uid, mapOf(field to value))
                _error.value = null
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun addHealthLog(note: String, symptoms: String, action: String) {
        viewModelScope.launch {
            try {
                val log = HealthLog(uid = uid, note = note, symptoms = symptoms, actionTaken = action)
                repository.addHealthLog(log)
                _error.value = null
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    fun deleteHealthLog(logId: String) {
        viewModelScope.launch {
            try {
                repository.deleteHealthLog(uid, logId)
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    fun addVaccination(vaccineName: String, dateAdministered: Long, nextDueDate: Long?, administeredBy: String) {
        viewModelScope.launch {
            try {
                val record = VaccinationRecord(
                    uid = uid,
                    vaccineName = vaccineName,
                    dateAdministered = dateAdministered,
                    nextDueDate = nextDueDate,
                    administeredBy = administeredBy
                )
                repository.addVaccination(record)
                _error.value = null
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    fun deleteVaccination(recordId: String) {
        viewModelScope.launch {
            try {
                repository.deleteVaccination(uid, recordId)
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    fun deleteAccount(onComplete: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                if (uid.isEmpty()) return@launch


                val healthLogs = firestore.collection("users").document(uid).collection("health_logs").get().await()
                healthLogs.forEach { it.reference.delete().await() }

                val vaccinations = firestore.collection("users").document(uid).collection("vaccinations").get().await()
                vaccinations.forEach { it.reference.delete().await() }

                val purchases = firestore.collection("users").document(uid).collection("purchases").get().await()
                purchases.forEach { it.reference.delete().await() }


                val posts = firestore.collection("posts").whereEqualTo("userId", uid).get().await()
                posts.forEach { it.reference.delete().await() }


                val saleItems = firestore.collection("sale_items").whereEqualTo("sellerUid", uid).get().await()
                saleItems.forEach { it.reference.delete().await() }


                val postsWithComments = firestore.collection("posts").get().await()
                postsWithComments.forEach { postDoc ->
                    val userComments = postDoc.reference.collection("comments").whereEqualTo("userId", uid).get().await()
                    userComments.forEach { commentDoc ->

                        val currentComments = postDoc.getLong("comments") ?: 0
                        postDoc.reference.update("comments", (currentComments - 1).coerceAtLeast(0))
                        commentDoc.reference.delete().await()
                    }
                }


                firestore.collection("users").document(uid).delete().await()

                auth.currentUser?.delete()?.await()

                onComplete()
            } catch (e: Exception) {
                _error.value = "Account deletion failed: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearError() {
        _error.value = null
    }
}