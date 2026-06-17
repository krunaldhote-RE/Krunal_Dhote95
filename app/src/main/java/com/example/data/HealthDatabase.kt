package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 0,
    val name: String = "",
    val photoBase64: String? = null,
    val height: Double? = null,
    val weight: Double? = null,
    val bloodGroup: String = "",
    val exercise: String = "",
    val allergies: String = "",
    val conditions: String = ""
)

@Entity(tableName = "health_report")
data class HealthReport(
    @PrimaryKey val id: Int = 0,
    val date: String = "",
    val vitDVal: Double = 18.0,
    val vitDStatus: String = "Low",
    val hbA1cVal: Double = 5.4,
    val hbA1cStatus: String = "Normal",
    val ldlVal: Double = 142.0,
    val ldlStatus: String = "Borderline High",
    val ferritinVal: Double = 22.0,
    val ferritinStatus: String = "Low",
    val tshVal: Double = 3.1,
    val tshStatus: String = "Normal",
    val hemoglobinVal: Double = 13.2,
    val hemoglobinStatus: String = "Slightly Low"
)

@Entity(tableName = "chat_message")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val role: String, // "ai" or "user"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_preferences")
data class UserPreferences(
    @PrimaryKey val id: Int = 0,
    val selectedDiet: String = "veg",
    val selectedFitnessPlan: String = "home"
)

@Dao
interface HealthDao {
    @Query("SELECT * FROM user_profile WHERE id = 0")
    fun getProfileFlow(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profile WHERE id = 0")
    suspend fun getProfile(): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: UserProfile)

    @Query("SELECT * FROM health_report WHERE id = 0")
    fun getReportFlow(): Flow<HealthReport?>

    @Query("SELECT * FROM health_report WHERE id = 0")
    suspend fun getReport(): HealthReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: HealthReport)

    @Query("DELETE FROM health_report WHERE id = 0")
    suspend fun deleteReport()

    @Query("SELECT * FROM chat_message ORDER BY timestamp ASC")
    fun getChatMessagesFlow(): Flow<List<ChatMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessage)

    @Query("DELETE FROM chat_message")
    suspend fun clearChatHistory()

    @Query("SELECT * FROM user_preferences WHERE id = 0")
    fun getPreferencesFlow(): Flow<UserPreferences?>

    @Query("SELECT * FROM user_preferences WHERE id = 0")
    suspend fun getPreferences(): UserPreferences?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreferences(prefs: UserPreferences)
}

@Database(
    entities = [UserProfile::class, HealthReport::class, ChatMessage::class, UserPreferences::class],
    version = 1,
    exportSchema = false
)
abstract class HealthDatabase : RoomDatabase() {
    abstract fun healthDao(): HealthDao
}
