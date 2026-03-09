package com.example.test.immersive

import kotlinx.coroutines.flow.MutableStateFlow

class PermissionStateRepository : BaseStateRepository() {
    override val stateFlow = MutableStateFlow(ItemState.DISABLED)

    override suspend fun requestState(state: ItemState): Boolean {
        return false
    }
}
