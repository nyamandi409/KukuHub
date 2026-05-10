package com.nyamandi.kukuhub.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.nyamandi.kukuhub.model.Post
import com.nyamandi.kukuhub.model.UserProfile
import com.nyamandi.kukuhub.model.VaccinationRecord
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.*

class HomeViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private val uid: String
        get() = auth.currentUser?.uid ?: ""

    val profile = flow {
        if (uid.isNotEmpty()) {
            val doc = firestore.collection("users").document(uid).get().await()
            emit(doc.toObject(UserProfile::class.java) ?: UserProfile())
        } else {
            emit(UserProfile())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfile())

    val proactiveMilestone = profile.map { user ->
        when (user.flockAgeDays) {
            in 0..3 -> "🐤 Brooding Phase: Focus on warmth (32-35°C) and electrolyte water."
            in 4..7 -> "🐣 Growing Fast: Marek's disease and Newcastle/Bronchitis vaccinations should be done."
            in 8..14 -> "🐥 Milestone: Gumboro 1st Dose is due. Watch for huddling signs."
            in 15..21 -> "🐓 Feathering: Transitioning to Growers Mash. Newcastle 2nd Dose typically due."
            else -> "🌿 Maintenance: Keep records of egg production and health changes daily."
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Loading...")

    // Real Community Posts from Firestore (latest 3)
    private val _latestPosts = MutableStateFlow<List<Post>>(emptyList())
    val latestPosts = _latestPosts.asStateFlow()

    // Diagnosis state
    private val _diagnosisResult = MutableStateFlow<String?>(null)
    val diagnosisResult = _diagnosisResult.asStateFlow()

    private val _isDiagnosing = MutableStateFlow(false)
    val isDiagnosing = _isDiagnosing.asStateFlow()

    val dailyTip = flow {
        val tips = listOf(
            "Keep brooder temperature at 32°C for day-old chicks",
            "Change water daily to prevent bacterial growth",
            "Vaccinate against Marek's disease on day 1",
            "Add apple cider vinegar (1ml/litre) to water to boost immunity",
            "Monitor feed conversion ratio weekly for optimal growth",
            "Separate sick birds immediately to prevent disease spread",
            "Clean and disinfect the poultry house at least once a month",
            "Provide balanced feed based on the bird's age and purpose",
            "Ensure proper ventilation to prevent ammonia buildup",
            "Keep records of daily feed consumption and egg production",
            "Check for mites and lice regularly, especially in the evening",
            "Provide grit for free-range birds to aid digestion",
            "Avoid sudden changes in feed or environment to reduce stress",
            "Ensure birds have at least 14-16 hours of light for egg laying",
            "Quarantine new birds for 14 days before joining the flock"
        )

        emit(tips.random())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val nextVaccine = flow {
        if (uid.isNotEmpty()) {
            val snapshot = firestore.collection("users").document(uid).collection("vaccinations").get().await()
            val upcoming = snapshot.toObjects(VaccinationRecord::class.java)
                .filter { it.nextDueDate != null && it.nextDueDate!! > System.currentTimeMillis() }
                .minByOrNull { it.nextDueDate!! }
            upcoming?.let {
                val daysUntil = ((it.nextDueDate!! - System.currentTimeMillis()) / (1000 * 60 * 60 * 24)).toInt()
                emit(VaccineAlert(it.vaccineName, daysUntil))
            } ?: emit(null)
        } else emit(null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        loadLatestPosts()
    }

    fun loadLatestPosts() {
        viewModelScope.launch {
            try {
                val snapshot = firestore.collection("posts")
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .limit(3)
                    .get()
                    .await()
                val posts = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Post::class.java)?.copy(id = doc.id)
                }
                _latestPosts.value = posts
            } catch (e: Exception) {
                _latestPosts.value = emptyList()
            }
        }
    }

    fun diagnose(symptoms: String) {
        viewModelScope.launch {
            _isDiagnosing.value = true
            val lower = symptoms.lowercase()
            val result = buildString {

                when {
                    lower.contains("green") && (lower.contains("diarrhea") || lower.contains("stool") || lower.contains("droppings")) -> {
                        appendLine("🔴 Likely Disease: Newcastle Disease (ND)")
                        appendLine("📌 Symptoms matched: green/yellow diarrhea, possible nervous signs")
                        appendLine("💊 Treatment: No cure — isolate birds immediately. Use supportive electrolytes & vitamins.")
                        appendLine("🛡️ Prevention: Vaccinate with Lasota strain at day 7, 21, and every 3 months.")
                    }
                    lower.contains("bloody") || lower.contains("blood") -> {
                        appendLine("🔴 Likely Disease: Coccidiosis")
                        appendLine("📌 Symptoms matched: bloody droppings, lethargy")
                        appendLine("💊 Treatment: Amprolium or Toltrazuril for 5 days. Keep litter dry.")
                        appendLine("🛡️ Prevention: Keep bedding dry, avoid overcrowding, use coccidiostats in starter feed.")
                    }
                    lower.contains("gasping") || lower.contains("breathing") || lower.contains("rattling") -> {
                        appendLine("🔴 Likely Disease: Infectious Bronchitis (IB) or CRD")
                        appendLine("📌 Symptoms matched: respiratory distress, gasping")
                        appendLine("💊 Treatment: Tylosin or Oxytetracycline for 5 days. Improve ventilation.")
                        appendLine("🛡️ Prevention: Vaccinate against IB. Avoid cold drafts on chicks.")
                    }
                    lower.contains("swollen") && (lower.contains("eye") || lower.contains("face") || lower.contains("head")) -> {
                        appendLine("🔴 Likely Disease: Fowl Cholera or Mycoplasma")
                        appendLine("📌 Symptoms matched: facial/head swelling")
                        appendLine("💊 Treatment: Sulfonamides or Tetracyclines for 5–7 days.")
                        appendLine("🛡️ Prevention: Biosecurity measures, avoid introducing new birds without quarantine.")
                    }
                    lower.contains("limping") || lower.contains("leg") || lower.contains("lame") -> {
                        appendLine("🟡 Likely Condition: Marek's Disease or Leg Weakness")
                        appendLine("📌 Symptoms matched: leg problems, lameness")
                        appendLine("💊 Treatment: No cure for Marek's. Provide B-vitamin supplements for leg weakness.")
                        appendLine("🛡️ Prevention: Marek's vaccine at hatch (day 1). Ensure adequate calcium and phosphorus.")
                    }
                    lower.contains("diarrhea") || lower.contains("loose") || lower.contains("watery") -> {
                        appendLine("🟡 Likely Disease: Salmonellosis or E.coli infection")
                        appendLine("📌 Symptoms matched: watery/loose droppings")
                        appendLine("💊 Treatment: Enrofloxacin or Ampicillin for 5 days. Probiotics to restore gut flora.")
                        appendLine("🛡️ Prevention: Clean water, clean feeders daily, biosecurity.")
                    }
                    lower.contains("pale") || lower.contains("weak") || lower.contains("letharg") -> {
                        appendLine("🟡 Likely Condition: Anaemia or Internal Parasites")
                        appendLine("📌 Symptoms matched: pale comb, weakness")
                        appendLine("💊 Treatment: Deworm with Albendazole. Add iron supplement to water.")
                        appendLine("🛡️ Prevention: Regular deworming every 3 months. Clean housing.")
                    }
                    lower.contains("cough") || lower.contains("sneeze") || lower.contains("snick") -> {
                        appendLine("🔴 Likely Disease: Mycoplasmosis (CRD)")
                        appendLine("📌 Symptoms matched: coughing, sneezing, snicking sounds")
                        appendLine("💊 Treatment: Tylosin, Tylvalosin or Enrofloxacin for 5 days.")
                        appendLine("🛡️ Prevention: Maintain good air quality, reduce dust, biosecurity.")
                    }
                    lower.contains("comb") && (lower.contains("black") || lower.contains("dark") || lower.contains("blue")) -> {
                        appendLine("🔴 Likely Disease: Fowl Typhoid or Acute Stress")
                        appendLine("📌 Symptoms matched: darkened or blueish comb")
                        appendLine("💊 Treatment: Antibiotics like Amoxicillin. Reduce heat stress.")
                        appendLine("🛡️ Prevention: Clean water source, vaccinate against Typhoid.")
                    }
                    lower.contains("worm") || lower.contains("parasite") -> {
                        appendLine("🟡 Condition: Helminthiasis (Worms)")
                        appendLine("📌 Symptoms matched: visible worms or general unthriftiness")
                        appendLine("💊 Treatment: Piperazine or Levamisole.")
                        appendLine("🛡️ Prevention: Regular deworming schedule every 8-12 weeks.")
                    }
                    else -> {
                        appendLine("⚠️ I need more details to diagnose accurately.")
                        appendLine("")
                        appendLine("Please describe one or more of these:")
                        appendLine("• Droppings colour/texture (green, bloody, watery)")
                        appendLine("• Breathing (gasping, rattling, wheezing)")
                        appendLine("• Physical signs (swollen head, limping, ruffled feathers)")
                        appendLine("• Behaviour (not eating, huddling, hiding)")
                        appendLine("")
                        appendLine("📞 Also consider calling a vet — use the Find Vet tab.")
                    }
                }
            }
            _diagnosisResult.value = result.trim()
            _isDiagnosing.value = false
        }
    }

    fun clearDiagnosis() {
        _diagnosisResult.value = null
    }

    data class VaccineAlert(val vaccineName: String, val daysUntil: Int)
}