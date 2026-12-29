package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "morakmeen_prefs")

class PreferencesManager(private val context: Context) {
    companion object {
        private val DARK_THEME = booleanPreferencesKey("dark_theme")
        private val SESSION_TOKEN = stringPreferencesKey("session_token")
        private val ACTIVE_ROOM_ID = stringPreferencesKey("active_room_id")
        private val NOTIF_TASKS = booleanPreferencesKey("notif_tasks")
        private val NOTIF_MESSAGES = booleanPreferencesKey("notif_messages")
        private val NOTIF_COMPETITION = booleanPreferencesKey("notif_competition")
        private val NOTIF_ANNOUNCEMENTS = booleanPreferencesKey("notif_announcements")
    }

    val darkThemeFlow: Flow<Boolean> = context.dataStore.data.map { it[DARK_THEME] ?: true }
    val activeRoomIdFlow: Flow<String?> = context.dataStore.data.map { it[ACTIVE_ROOM_ID] }
    val notifTasksFlow: Flow<Boolean> = context.dataStore.data.map { it[NOTIF_TASKS] ?: true }
    val notifMessagesFlow: Flow<Boolean> = context.dataStore.data.map { it[NOTIF_MESSAGES] ?: true }
    val notifCompetitionFlow: Flow<Boolean> = context.dataStore.data.map { it[NOTIF_COMPETITION] ?: true }
    val notifAnnouncementsFlow: Flow<Boolean> = context.dataStore.data.map { it[NOTIF_ANNOUNCEMENTS] ?: true }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[DARK_THEME] = enabled }
    }

    suspend fun getSessionToken(): String? = context.dataStore.data.first()[SESSION_TOKEN]

    suspend fun setSessionToken(token: String?) {
        context.dataStore.edit { prefs ->
            if (token == null) prefs.remove(SESSION_TOKEN) else prefs[SESSION_TOKEN] = token
        }
    }

    suspend fun setActiveRoomId(roomId: String?) {
        context.dataStore.edit { prefs ->
            if (roomId == null) prefs.remove(ACTIVE_ROOM_ID) else prefs[ACTIVE_ROOM_ID] = roomId
        }
    }

    suspend fun setNotifPreference(key: String, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            when (key) {
                "tasks" -> prefs[NOTIF_TASKS] = enabled
                "messages" -> prefs[NOTIF_MESSAGES] = enabled
                "competition" -> prefs[NOTIF_COMPETITION] = enabled
                "announcements" -> prefs[NOTIF_ANNOUNCEMENTS] = enabled
            }
        }
    }
}
