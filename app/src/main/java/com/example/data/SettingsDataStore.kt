package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.operatorDataStore by preferencesDataStore(name = "nova_operator_settings")

data class OperatorSettings(
    val language: String = "id", // "id" or "en"
    val cloudVisionConsent: Boolean = true,
    val requireHighRiskConfirm: Boolean = true,
    val speakResponsesTts: Boolean = true,
    val continuousVoiceMode: Boolean = false,
    val autoVerifySteps: Boolean = true,
    val maxRetries: Int = 2
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val CLOUD_CONSENT = booleanPreferencesKey("cloud_vision_consent")
        val HIGH_RISK_CONFIRM = booleanPreferencesKey("require_high_risk_confirm")
        val SPEAK_TTS = booleanPreferencesKey("speak_responses_tts")
        val CONTINUOUS_VOICE = booleanPreferencesKey("continuous_voice_mode")
        val AUTO_VERIFY = booleanPreferencesKey("auto_verify_steps")
        val MAX_RETRIES = intPreferencesKey("max_retries")
    }

    val settingsFlow: Flow<OperatorSettings> = context.operatorDataStore.data.map { prefs ->
        OperatorSettings(
            language = prefs[Keys.LANGUAGE] ?: "id",
            cloudVisionConsent = prefs[Keys.CLOUD_CONSENT] ?: true,
            requireHighRiskConfirm = prefs[Keys.HIGH_RISK_CONFIRM] ?: true,
            speakResponsesTts = prefs[Keys.SPEAK_TTS] ?: true,
            continuousVoiceMode = prefs[Keys.CONTINUOUS_VOICE] ?: false,
            autoVerifySteps = prefs[Keys.AUTO_VERIFY] ?: true,
            maxRetries = prefs[Keys.MAX_RETRIES] ?: 2
        )
    }

    suspend fun updateLanguage(lang: String) {
        context.operatorDataStore.edit { it[Keys.LANGUAGE] = lang }
    }

    suspend fun setCloudConsent(enabled: Boolean) {
        context.operatorDataStore.edit { it[Keys.CLOUD_CONSENT] = enabled }
    }

    suspend fun setHighRiskConfirm(enabled: Boolean) {
        context.operatorDataStore.edit { it[Keys.HIGH_RISK_CONFIRM] = enabled }
    }

    suspend fun setSpeakTts(enabled: Boolean) {
        context.operatorDataStore.edit { it[Keys.SPEAK_TTS] = enabled }
    }

    suspend fun setContinuousVoice(enabled: Boolean) {
        context.operatorDataStore.edit { it[Keys.CONTINUOUS_VOICE] = enabled }
    }

    suspend fun setAutoVerify(enabled: Boolean) {
        context.operatorDataStore.edit { it[Keys.AUTO_VERIFY] = enabled }
    }

    suspend fun setMaxRetries(retries: Int) {
        context.operatorDataStore.edit { it[Keys.MAX_RETRIES] = retries.coerceIn(0, 5) }
    }
}
