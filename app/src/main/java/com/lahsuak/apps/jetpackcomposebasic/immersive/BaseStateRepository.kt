package com.example.test.immersive

import kotlinx.coroutines.flow.StateFlow

abstract class BaseStateRepository {
    abstract val stateFlow: StateFlow<ItemState>
    abstract suspend fun requestState(state: ItemState): Boolean
}

enum class ItemState(val value: Int) {
    DISABLED(0),
    ENABLED(1);

    fun isEnabled(): Boolean {
        return this == ENABLED
    }
}
