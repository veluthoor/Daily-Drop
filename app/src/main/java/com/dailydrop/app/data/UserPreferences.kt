package com.dailydrop.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

class UserPreferences(private val context: Context) {
    companion object {
        private val USER_ID = stringPreferencesKey("user_id")
        private val DISPLAY_NAME = stringPreferencesKey("display_name")
        private val GROUP_ID = stringPreferencesKey("group_id")
    }

    val userId: Flow<String?> = context.dataStore.data.map { it[USER_ID] }
    val displayName: Flow<String?> = context.dataStore.data.map { it[DISPLAY_NAME] }
    val groupId: Flow<String?> = context.dataStore.data.map { it[GROUP_ID] }

    suspend fun saveUser(displayName: String, groupId: String? = null) {
        context.dataStore.edit { prefs ->
            val userId = prefs[USER_ID] ?: UUID.randomUUID().toString()
            prefs[USER_ID] = userId
            prefs[DISPLAY_NAME] = displayName
            groupId?.let { prefs[GROUP_ID] = it }
        }
    }

    suspend fun getUserId(): String? {
        var id: String? = null
        context.dataStore.data.collect { prefs ->
            id = prefs[USER_ID]
        }
        return id
    }

    suspend fun setGroupId(groupId: String) {
        context.dataStore.edit { prefs ->
            prefs[GROUP_ID] = groupId
        }
    }
}
