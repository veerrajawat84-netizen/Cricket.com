package com.example.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.CameraMode
import com.example.core.model.CommentaryLanguage
import com.example.core.model.GraphicsPreset
import com.example.core.model.GraphicsSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "cricket_settings")

class SettingsStore(private val context: Context) {
    private object Keys {
        val PRESET = stringPreferencesKey("preset")
        val RES_SCALE = floatPreferencesKey("res_scale")
        val SHADOWS = intPreferencesKey("shadows")
        val CROWD = intPreferencesKey("crowd")
        val TEXTURES = intPreferencesKey("textures")
        val AA = intPreferencesKey("aa")
        val TARGET_FPS = intPreferencesKey("target_fps")
        val COMMENTARY = stringPreferencesKey("commentary")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val SFX_VOL = floatPreferencesKey("sfx_vol")
        val HAPTICS = booleanPreferencesKey("haptics")
        val CAMERA = stringPreferencesKey("camera")
    }

    val settingsFlow: Flow<GraphicsSettings> = context.settingsDataStore.data.map { prefs ->
        val presetName = prefs[Keys.PRESET] ?: GraphicsPreset.HIGH.name
        val preset = GraphicsPreset.entries.firstOrNull { it.name == presetName } ?: GraphicsPreset.HIGH
        val commName = prefs[Keys.COMMENTARY] ?: CommentaryLanguage.ENGLISH.name
        val comm = CommentaryLanguage.entries.firstOrNull { it.name == commName } ?: CommentaryLanguage.ENGLISH
        val camName = prefs[Keys.CAMERA] ?: CameraMode.BROADCAST.name
        val cam = CameraMode.entries.firstOrNull { it.name == camName } ?: CameraMode.BROADCAST
        GraphicsSettings(
            preset = preset,
            resolutionScale = prefs[Keys.RES_SCALE] ?: preset.resolutionScale,
            shadowQuality = prefs[Keys.SHADOWS] ?: preset.shadowQuality,
            crowdQuality = prefs[Keys.CROWD] ?: preset.crowdQuality,
            textureQuality = prefs[Keys.TEXTURES] ?: preset.textureQuality,
            antiAliasing = prefs[Keys.AA] ?: preset.antiAliasing,
            targetFps = prefs[Keys.TARGET_FPS] ?: preset.targetFps,
            commentaryLanguage = comm,
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            sfxVolume = prefs[Keys.SFX_VOL] ?: 0.85f,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            cameraMode = cam
        )
    }

    suspend fun saveSettings(settings: GraphicsSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.PRESET] = settings.preset.name
            prefs[Keys.RES_SCALE] = settings.resolutionScale
            prefs[Keys.SHADOWS] = settings.shadowQuality
            prefs[Keys.CROWD] = settings.crowdQuality
            prefs[Keys.TEXTURES] = settings.textureQuality
            prefs[Keys.AA] = settings.antiAliasing
            prefs[Keys.TARGET_FPS] = settings.targetFps
            prefs[Keys.COMMENTARY] = settings.commentaryLanguage.name
            prefs[Keys.SFX_ENABLED] = settings.sfxEnabled
            prefs[Keys.SFX_VOL] = settings.sfxVolume
            prefs[Keys.HAPTICS] = settings.hapticsEnabled
            prefs[Keys.CAMERA] = settings.cameraMode.name
        }
    }
}
