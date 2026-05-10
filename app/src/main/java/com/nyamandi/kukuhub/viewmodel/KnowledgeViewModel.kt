package com.nyamandi.kukuhub.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import com.nyamandi.kukuhub.model.KnowledgeArticle
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class KnowledgeViewModel : ViewModel() {

    private val firestore = FirebaseFirestore.getInstance()

    private val _articles = MutableStateFlow<List<KnowledgeArticle>>(emptyList())
    val articles = _articles.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory = _selectedCategory.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    val categories = listOf("All", "Diseases", "Vaccines")

    val categoryArticles = combine(_articles, _searchQuery, _selectedCategory) { articles, query, category ->
        articles.filter { article ->
            val matchesQuery = query.isBlank() ||
                    article.title.contains(query, ignoreCase = true) ||
                    article.content.contains(query, ignoreCase = true) ||
                    article.symptoms.contains(query, ignoreCase = true) ||
                    article.tags.any { it.contains(query, ignoreCase = true) }
            val matchesCategory = category == null || category == "All" ||
                    article.category.equals(category, ignoreCase = true)
            matchesQuery && matchesCategory
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        fetchArticles()
    }

    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun setCategory(category: String?) { _selectedCategory.value = category }

    fun fetchArticles() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val snapshot = firestore.collection("articles").get().await()
                Log.d("KnowledgeVM", "Fetched ${snapshot.size()} articles from Firestore")

                val list = snapshot.documents.mapNotNull { doc ->
                    try {
                        val category = (doc.getString("category") ?: "").trim()
                        
                        // Only include Diseases and Vaccines
                        if (!category.equals("Diseases", ignoreCase = true) && 
                            !category.equals("Vaccines", ignoreCase = true)) {
                            return@mapNotNull null
                        }

                        val imageUrl = (doc.getString("imageUrl")
                            ?: doc.getString("imageURL")
                            ?: doc.getString("image_url")
                            ?: "").trim()

                        KnowledgeArticle(
                            id = doc.id,
                            category = category,
                            title = (doc.getString("title") ?: "").trim(),
                            content = (doc.getString("content") ?: "").trim(),
                            symptoms = (doc.getString("symptoms") ?: "").trim(),
                            treatment = (doc.getString("treatment") ?: "").trim(),
                            prevention = (doc.getString("prevention") ?: "").trim(),
                            imageUrl = imageUrl.ifEmpty { getFallbackImage(category) },
                            source = (doc.getString("source") ?: "").trim(),
                            tags = (doc.get("tags") as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
                        )
                    } catch (e: Exception) {
                        Log.e("KnowledgeVM", "Error parsing doc ${doc.id}: ${e.message}")
                        null
                    }
                }

                if (list.isEmpty()) {
                    Log.d("KnowledgeVM", "No relevant articles found — using sample data")
                    _articles.value = getSampleArticles()
                } else {
                    _articles.value = list
                }
            } catch (e: Exception) {
                Log.e("KnowledgeVM", "Firestore error: ${e.message}")
                _articles.value = getSampleArticles()
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun getFallbackImage(category: String): String {
        return when (category.lowercase()) {
            "diseases" -> "https://images.unsplash.com/photo-1548199569-7f5539dc6b3f?w=400"
            "vaccines" -> "https://images.unsplash.com/photo-1548199569-7f5539dc6b3f?w=400"
            else       -> "https://images.unsplash.com/photo-1548199569-7f5539dc6b3f?w=400"
        }
    }

    private fun getSampleArticles(): List<KnowledgeArticle> {
        return listOf(
            KnowledgeArticle(
                id = "1",
                category = "Diseases",
                title = "Newcastle Disease",
                content = "Newcastle disease is a highly contagious viral disease of birds affecting the respiratory, nervous and digestive systems.",
                symptoms = "Sneezing, gasping for air, nasal discharge, coughing, greenish watery diarrhea, nervousness, twisted necks, paralysis.",
                treatment = "There is no specific treatment for Newcastle disease. Supportive care and antibiotics to control secondary infections may help.",
                prevention = "Vaccination is the only way to prevent the disease. Maintain high biosecurity standards.",
                imageUrl = "https://images.unsplash.com/photo-1548199569-7f5539dc6b3f?w=400",
                tags = listOf("Newcastle", "Viral", "Poultry")
            ),
            KnowledgeArticle(
                id = "2",
                category = "Diseases",
                title = "Fowl Pox",
                content = "Fowl pox is a slow-spreading viral disease of chickens and turkeys characterized by lesions on the skin.",
                symptoms = "Scabs on comb and wattles, yellow lesions in mouth/throat (wet pox), drop in egg production.",
                treatment = "No cure for the virus itself. Treat lesions with antiseptics and provide supportive care.",
                prevention = "Vaccination of healthy birds at 6-10 weeks of age.",
                imageUrl = "https://images.unsplash.com/photo-1548199569-7f5539dc6b3f?w=400",
                tags = listOf("Fowl Pox", "Viral", "Skin Lesions")
            ),
            KnowledgeArticle(
                id = "3",
                category = "Vaccines",
                title = "Gumboro Vaccine",
                content = "Infectious Bursal Disease (IBD/Gumboro) vaccine protects young chicks from a highly contagious viral infection.",
                imageUrl = "https://images.unsplash.com/photo-1548199569-7f5539dc6b3f?w=400",
                tags = listOf("Gumboro", "IBD", "Chicks")
            ),
            KnowledgeArticle(
                id = "4",
                category = "Vaccines",
                title = "Newcastle Vaccine",
                content = "Vaccination schedules are critical for preventing Newcastle disease. Usually administered via eye drops or drinking water.",
                imageUrl = "https://images.unsplash.com/photo-1548199569-7f5539dc6b3f?w=400",
                tags = listOf("Vaccines", "Prevention", "Newcastle")
            )
        )
    }
}
