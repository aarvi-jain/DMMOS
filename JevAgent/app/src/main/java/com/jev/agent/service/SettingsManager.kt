package com.jev.agent.service

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "jev_settings")

class SettingsManager(private val context: Context) {

    companion object {
        val SERVER_URL = stringPreferencesKey("server_url")
        val WS_URL = stringPreferencesKey("ws_url")
        val USER_ID = stringPreferencesKey("user_id")
        val AUTO_SEND_VOICE = booleanPreferencesKey("auto_send_voice")
        val SHOW_ROUTING_INFO = booleanPreferencesKey("show_routing_info")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val MODEL_OVERRIDE = stringPreferencesKey("model_override")
    }

    val serverUrl: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[SERVER_URL] ?: "http://172.22.65.220:8080"
    }

    val wsUrl: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[WS_URL] ?: "ws://172.22.65.220:8080/ws"
    }

    val userId: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[USER_ID] ?: "default_user"
    }

    val autoSendVoice: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[AUTO_SEND_VOICE] ?: true
    }

    val showRoutingInfo: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[SHOW_ROUTING_INFO] ?: true
    }

    val hapticFeedback: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[HAPTIC_FEEDBACK] ?: true
    }

    val modelOverride: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[MODEL_OVERRIDE]
    }

    suspend fun setServerUrl(url: String) {
        context.dataStore.edit { it[SERVER_URL] = url }
    }

    suspend fun setWsUrl(url: String) {
        context.dataStore.edit { it[WS_URL] = url }
    }

    suspend fun setUserId(id: String) {
        context.dataStore.edit { it[USER_ID] = id }
    }

    suspend fun setAutoSendVoice(enabled: Boolean) {
        context.dataStore.edit { it[AUTO_SEND_VOICE] = enabled }
    }

    suspend fun setShowRoutingInfo(show: Boolean) {
        context.dataStore.edit { it[SHOW_ROUTING_INFO] = show }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.dataStore.edit { it[HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setModelOverride(model: String?) {
        context.dataStore.edit {
            if (model != null) {
                it[MODEL_OVERRIDE] = model
            } else {
                it.remove(MODEL_OVERRIDE)
            }
        }
    }
}
