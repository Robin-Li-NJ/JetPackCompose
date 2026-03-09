package com.example.test.immersive

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn

class ToggleStateRepository(
    private val context: Context,
    private val ioScope: CoroutineScope,
) : BaseStateRepository() {
    val toggleStatePerfKey = intPreferencesKey("toggle")
    val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
        name = "immersive_toggle_pref",
        corruptionHandler = ReplaceFileCorruptionHandler(
            produceNewData = {
                mutablePreferencesOf()
            }
        )
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    override val stateFlow = context.dataStore.data.map {
        it[toggleStatePerfKey] ?: DEFAULT_TOGGLE_STATE.value
    }.mapLatest { value ->
        ItemState.entries.firstOrNull { it.value == value } ?: DEFAULT_TOGGLE_STATE
    }.stateIn(
        scope = ioScope,
        started = SharingStarted.Eagerly,
        initialValue = DEFAULT_TOGGLE_STATE
    )

    override suspend fun requestState(state: ItemState): Boolean {
        return context.dataStore.edit {  prefs ->
            prefs[toggleStatePerfKey] = state.value
        }.let {
            true
        }
    }

    companion object {
        private val DEFAULT_TOGGLE_STATE = ItemState.ENABLED
    }
}
