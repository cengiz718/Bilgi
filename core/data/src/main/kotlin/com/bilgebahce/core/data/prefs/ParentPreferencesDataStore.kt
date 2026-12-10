package com.bilgebahce.core.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bilgebahce.core.model.ParentSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "bilge_parent_prefs")

@Singleton
class ParentPreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val ACTIVE_PROFILE_ID = longPreferencesKey("active_profile_id")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PRIVACY_CONSENT = booleanPreferencesKey("privacy_consent")
        val DAILY_LIMIT_MINUTES = intPreferencesKey("daily_limit_minutes")
        val BEDTIME_START_HOUR = intPreferencesKey("bedtime_start_hour")
        val BEDTIME_END_HOUR = intPreferencesKey("bedtime_end_hour")
        val SOUND_EFFECTS = booleanPreferencesKey("sound_effects")
        val BG_MUSIC = booleanPreferencesKey("bg_music")
        val TTS_AUTO_READ = booleanPreferencesKey("tts_auto_read")
        val ENGLISH_ENABLED = booleanPreferencesKey("english_enabled")
        val ARTS_MUSIC_ENABLED = booleanPreferencesKey("arts_music_enabled")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val DYSLEXIA_FONT = booleanPreferencesKey("dyslexia_font")
        val FONT_SCALE = floatPreferencesKey("font_scale")
    }

    val activeProfileId: Flow<Long> = context.dataStore.data.map { it[Keys.ACTIVE_PROFILE_ID] ?: -1L }

    val settingsFlow: Flow<ParentSettings> = context.dataStore.data.map { prefs ->
        val pinHash = prefs[Keys.PIN_HASH] ?: ""
        ParentSettings(
            pinHash = pinHash,
            isPinSet = pinHash.isNotEmpty(),
            privacyConsentAccepted = prefs[Keys.PRIVACY_CONSENT] ?: false,
            dailyLimitMinutes = prefs[Keys.DAILY_LIMIT_MINUTES] ?: 45,
            bedtimeStartHour = prefs[Keys.BEDTIME_START_HOUR] ?: 21,
            bedtimeEndHour = prefs[Keys.BEDTIME_END_HOUR] ?: 7,
            soundEffectsEnabled = prefs[Keys.SOUND_EFFECTS] ?: true,
            backgroundMusicEnabled = prefs[Keys.BG_MUSIC] ?: false,
            ttsAutoReadEnabled = prefs[Keys.TTS_AUTO_READ] ?: true,
            englishEnabled = prefs[Keys.ENGLISH_ENABLED] ?: true,
            artsMusicEnabled = prefs[Keys.ARTS_MUSIC_ENABLED] ?: true,
            highContrastMode = prefs[Keys.HIGH_CONTRAST] ?: false,
            dyslexiaFontMode = prefs[Keys.DYSLEXIA_FONT] ?: false,
            fontScaleMultiplier = prefs[Keys.FONT_SCALE] ?: 1.0f
        )
    }

    suspend fun setActiveProfileId(id: Long) {
        context.dataStore.edit { it[Keys.ACTIVE_PROFILE_ID] = id }
    }

    suspend fun setPrivacyConsentAccepted(accepted: Boolean) {
        context.dataStore.edit { it[Keys.PRIVACY_CONSENT] = accepted }
    }

    suspend fun savePin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2(pin, salt)
        context.dataStore.edit { it[Keys.PIN_HASH] = "$PIN_FORMAT:${salt.toHex()}:$hash" }
    }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        if (storedHash.isEmpty()) return true
        val parts = storedHash.split(":")
        if (parts.size != 3 || parts[0] != PIN_FORMAT) return false
        return pbkdf2(pin, parts[1].hexToBytes()) == parts[2]
    }

    suspend fun updateSettings(transform: (ParentSettings) -> ParentSettings) {
        context.dataStore.edit { prefs ->
            val current = ParentSettings(
                pinHash = prefs[Keys.PIN_HASH] ?: "",
                isPinSet = !(prefs[Keys.PIN_HASH].isNullOrEmpty()),
                privacyConsentAccepted = prefs[Keys.PRIVACY_CONSENT] ?: false,
                dailyLimitMinutes = prefs[Keys.DAILY_LIMIT_MINUTES] ?: 45,
                bedtimeStartHour = prefs[Keys.BEDTIME_START_HOUR] ?: 21,
                bedtimeEndHour = prefs[Keys.BEDTIME_END_HOUR] ?: 7,
                soundEffectsEnabled = prefs[Keys.SOUND_EFFECTS] ?: true,
                backgroundMusicEnabled = prefs[Keys.BG_MUSIC] ?: false,
                ttsAutoReadEnabled = prefs[Keys.TTS_AUTO_READ] ?: true,
                englishEnabled = prefs[Keys.ENGLISH_ENABLED] ?: true,
                artsMusicEnabled = prefs[Keys.ARTS_MUSIC_ENABLED] ?: true,
                highContrastMode = prefs[Keys.HIGH_CONTRAST] ?: false,
                dyslexiaFontMode = prefs[Keys.DYSLEXIA_FONT] ?: false,
                fontScaleMultiplier = prefs[Keys.FONT_SCALE] ?: 1.0f
            )
            val updated = transform(current)
            prefs[Keys.DAILY_LIMIT_MINUTES] = updated.dailyLimitMinutes
            prefs[Keys.BEDTIME_START_HOUR] = updated.bedtimeStartHour
            prefs[Keys.BEDTIME_END_HOUR] = updated.bedtimeEndHour
            prefs[Keys.SOUND_EFFECTS] = updated.soundEffectsEnabled
            prefs[Keys.BG_MUSIC] = updated.backgroundMusicEnabled
            prefs[Keys.TTS_AUTO_READ] = updated.ttsAutoReadEnabled
            prefs[Keys.ENGLISH_ENABLED] = updated.englishEnabled
            prefs[Keys.ARTS_MUSIC_ENABLED] = updated.artsMusicEnabled
            prefs[Keys.HIGH_CONTRAST] = updated.highContrastMode
            prefs[Keys.DYSLEXIA_FONT] = updated.dyslexiaFontMode
            prefs[Keys.FONT_SCALE] = updated.fontScaleMultiplier
        }
    }

    private fun pbkdf2(pin: String, salt: ByteArray): String {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PIN_ITERATIONS, 256)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return key.toHex()
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray =
        ByteArray(length / 2) { i -> substring(i * 2, i * 2 + 2).toInt(16).toByte() }

    companion object {
        private const val PIN_FORMAT = "v2"
        private const val PIN_ITERATIONS = 100_000
    }
}
