package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext

class HealthRepository(private val dao: HealthDao) {

    val profileFlow: Flow<UserProfile?> = dao.getProfileFlow()
    val reportFlow: Flow<HealthReport?> = dao.getReportFlow()
    val chatMessagesFlow: Flow<List<ChatMessage>> = dao.getChatMessagesFlow()
    val preferencesFlow: Flow<UserPreferences?> = dao.getPreferencesFlow()

    suspend fun getProfile(): UserProfile? = dao.getProfile()
    suspend fun saveProfile(profile: UserProfile) = dao.insertProfile(profile)

    suspend fun getReport(): HealthReport? = dao.getReport()
    suspend fun saveReport(report: HealthReport) = dao.insertReport(report)
    suspend fun deleteReport() = dao.deleteReport()

    suspend fun insertChatMessage(message: ChatMessage) = dao.insertChatMessage(message)
    suspend fun clearChatHistory() = dao.clearChatHistory()

    suspend fun savePreferences(prefs: UserPreferences) = dao.insertPreferences(prefs)
    suspend fun getPreferences(): UserPreferences? = dao.getPreferences()

    suspend fun askGeminiCoach(
        userPrompt: String,
        customKey: String? = null
    ): String = withContext(Dispatchers.IO) {
        val keyToUse = if (!customKey.isNullOrBlank()) {
            customKey.trim()
        } else {
            BuildConfig.GEMINI_API_KEY
        }

        if (keyToUse.isBlank() || keyToUse == "MY_GEMINI_API_KEY") {
            return@withContext "API_KEY_MISSING"
        }

        val profile = dao.getProfile()
        val report = dao.getReport()

        val promptContext = StringBuilder()
        promptContext.append("You are a friendly, highly skilled, and expert diet coach, dietitian, and wellness advisor in the 'CrazyDiet' application.\n")
        promptContext.append("Provide supportive, professional, short, and highly actionable suggestions. Be conversational but clean.\n\n")
        
        if (profile != null) {
            promptContext.append("User's Fitness Profile:\n")
            if (profile.name.isNotBlank()) promptContext.append("- Name: ${profile.name}\n")
            if (profile.height != null && profile.height > 0) promptContext.append("- Height: ${profile.height} cm\n")
            if (profile.weight != null && profile.weight > 0) promptContext.append("- Weight: ${profile.weight} kg\n")
            if (profile.bloodGroup.isNotBlank()) promptContext.append("- Blood Type: ${profile.bloodGroup}\n")
            if (profile.exercise.isNotBlank()) promptContext.append("- Weekly Activity Level: ${profile.exercise}\n")
            if (profile.allergies.isNotBlank()) promptContext.append("- Known Food Allergies: ${profile.allergies}\n")
            if (profile.conditions.isNotBlank()) promptContext.append("- Chronic Conditions: ${profile.conditions}\n")
        } else {
            promptContext.append("User's Fitness Profile: Has not filled in details yet.\n")
        }

        if (report != null) {
            promptContext.append("\nUser's Bio-Markers Health Report (Date: ${report.date}):\n")
            promptContext.append("- Vitamin D: ${report.vitDVal} ng/mL (Status: ${report.vitDStatus}, normal range: >30)\n")
            promptContext.append("- HbA1c (Blood Sugar average): ${report.hbA1cVal}% (Status: ${report.hbA1cStatus}, normal < 5.7)\n")
            promptContext.append("- LDL Cholesterol: ${report.ldlVal} mg/dL (Status: ${report.ldlStatus}, normal < 100)\n")
            promptContext.append("- Ferritin (Iron Storage): ${report.ferritinVal} ng/mL (Status: ${report.ferritinStatus}, normal range: 30-400)\n")
            promptContext.append("- TSH (Thyroid Stimulating Hormone): ${report.tshVal} mIU/L (Status: ${report.tshStatus}, normal range: 0.4 - 4.0)\n")
            promptContext.append("- Hemoglobin: ${report.hemoglobinVal} g/dL (Status: ${report.hemoglobinStatus}, normal range: 13.8 - 17.2)\n")
        } else {
            promptContext.append("\nUser's Bio-Markers Health Report: Not uploaded yet.\n")
        }

        val messages = dao.getChatMessagesFlow().firstOrNull() ?: emptyList()

        val consolidatedPrompt = StringBuilder()
        consolidatedPrompt.append("SYSTEM INSTRUCTIONS & CONTEXT:\n")
        consolidatedPrompt.append(promptContext.toString())
        consolidatedPrompt.append("\n---\n")
        consolidatedPrompt.append("CONVERSATION HISTORY:\n")
        messages.takeLast(8).forEach { msg ->
            val sender = if (msg.role == "user") "User" else "AI Coach"
            consolidatedPrompt.append("[$sender]: ${msg.text}\n")
        }
        consolidatedPrompt.append("\n[New User Request]: $userPrompt\n")
        consolidatedPrompt.append("[AI Diet Coach Response]:")

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = consolidatedPrompt.toString())))),
            generationConfig = GenerationConfig(temperature = 0.7f)
        )

        try {
            val response = RetrofitClient.service.generateContent(keyToUse, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "I had a connection glitch or received an empty response. Please ask again!"
        } catch (e: Exception) {
            "Error: ${e.localizedMessage ?: "Failed to connect to CrazyDiet AI server. Please verify your Internet connection or check your API key."}"
        }
    }
}
