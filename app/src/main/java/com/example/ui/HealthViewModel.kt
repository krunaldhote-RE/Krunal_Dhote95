package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.example.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class HealthViewModel(application: Application) : AndroidViewModel(application) {

    private val db: HealthDatabase = Room.databaseBuilder(
        application,
        HealthDatabase::class.java, "crazydiet_db"
    ).build()

    private val repository = HealthRepository(db.healthDao())

    // UI exposed states
    val profile: StateFlow<UserProfile> = repository.profileFlow
        .map { it ?: UserProfile() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfile())

    val report: StateFlow<HealthReport?> = repository.reportFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val chatMessages: StateFlow<List<ChatMessage>> = repository.chatMessagesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preferences: StateFlow<UserPreferences> = repository.preferencesFlow
        .map { it ?: UserPreferences() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    // Transient UI Loading states
    private val _uploadingState = MutableStateFlow<String?>(null)
    val uploadingState: StateFlow<String?> = _uploadingState.asStateFlow()

    private val _isChatSending = MutableStateFlow(false)
    val isChatSending: StateFlow<Boolean> = _isChatSending.asStateFlow()

    init {
        // Ensure defaults are initialized in DB if empty
        viewModelScope.launch {
            val prof = repository.getProfile()
            if (prof == null) {
                repository.saveProfile(UserProfile(name = "Friend"))
            }

            val prefs = repository.getPreferences()
            if (prefs == null) {
                repository.savePreferences(UserPreferences(selectedDiet = "veg", selectedFitnessPlan = "home"))
            }

            // If no messages at all, insert welcome message
            repository.chatMessagesFlow.first().let { msgs ->
                if (msgs.isEmpty()) {
                    repository.insertChatMessage(
                        ChatMessage(
                            role = "ai",
                            text = "Hi, I'm your CrazyDiet AI coach. Upload a report or fill your profile, then ask me anything."
                        )
                    )
                }
            }
        }
    }

    fun saveProfile(
        name: String,
        height: Double?,
        weight: Double?,
        bloodGroup: String,
        exercise: String,
        allergies: String,
        conditions: String,
        photoBase64: String?
    ) {
        viewModelScope.launch {
            repository.saveProfile(
                UserProfile(
                    id = 0,
                    name = name,
                    photoBase64 = photoBase64,
                    height = height,
                    weight = weight,
                    bloodGroup = bloodGroup,
                    exercise = exercise,
                    allergies = allergies,
                    conditions = conditions
                )
            )
        }
    }

    fun startUploadJob() {
        viewModelScope.launch {
            _uploadingState.value = "Detecting tables…"
            delay(900)
            _uploadingState.value = "Extracting biomarkers…"
            delay(900)
            _uploadingState.value = "Cross-checking reference ranges…"
            delay(900)

            // Insert full mock report after loading finishes
            val dateStr = java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date())
            repository.saveReport(
                HealthReport(
                    id = 0,
                    date = dateStr,
                    vitDVal = 18.0,
                    vitDStatus = "Low",
                    hbA1cVal = 5.4,
                    hbA1cStatus = "Normal",
                    ldlVal = 142.0,
                    ldlStatus = "Borderline High",
                    ferritinVal = 22.0,
                    ferritinStatus = "Low",
                    tshVal = 3.1,
                    tshStatus = "Normal",
                    hemoglobinVal = 13.2,
                    hemoglobinStatus = "Slightly Low"
                )
            )
            _uploadingState.value = null
        }
    }

    fun deleteReport() {
        viewModelScope.launch {
            repository.deleteReport()
        }
    }

    fun saveDietPreference(diet: String) {
        viewModelScope.launch {
            val currentPrefs = repository.getPreferences() ?: UserPreferences()
            repository.savePreferences(currentPrefs.copy(selectedDiet = diet))
        }
    }

    fun saveFitnessPlanPreference(plan: String) {
        viewModelScope.launch {
            val currentPrefs = repository.getPreferences() ?: UserPreferences()
            repository.savePreferences(currentPrefs.copy(selectedFitnessPlan = plan))
        }
    }

    fun sendChatMessage(text: String, customApiKey: String? = null) {
        if (text.isBlank()) return
        viewModelScope.launch {
            // Append User's Message
            repository.insertChatMessage(ChatMessage(role = "user", text = text))
            _isChatSending.value = true

            // Send to Gemini API (returns error message if key is missing)
            val reply = repository.askGeminiCoach(text, customApiKey)

            if (reply == "API_KEY_MISSING") {
                // Fallback answer when API key is missing
                val loadedReport = repository.getReport()
                val fallbackReply = if (loadedReport != null) {
                    "Based on your latest report, your Vitamin D (${loadedReport.vitDVal} ng/mL) and Ferritin (${loadedReport.ferritinVal} ng/mL) are Low. That is likely behind your fatigue. I'd add iron-rich spinach, peanuts, and 15 minutes of morning sunlight. Configure the Gemini API key in AI Studio or paste it in the coach menu for active, live answers."
                } else {
                    "Add a blood report or update your profile in the side tabs so I can analyze your metrics! For baseline health, stay well-hydrated and focus on consistent sleep and walking. Configure a Gemini key to chat with my fully-functional LLM engine!"
                }
                repository.insertChatMessage(ChatMessage(role = "ai", text = fallbackReply))
            } else {
                repository.insertChatMessage(ChatMessage(role = "ai", text = reply))
            }
            _isChatSending.value = false
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearChatHistory()
            repository.insertChatMessage(
                ChatMessage(
                    role = "ai",
                    text = "Chat history cleared. Hi! I'm your CrazyDiet AI coach. Upload a report or update your profile, then ask me anything."
                )
            )
        }
    }
}
