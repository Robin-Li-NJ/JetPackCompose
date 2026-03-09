package com.lahsuak.apps.jetpackcomposebasic.immersive

import com.example.test.immersive.BaseStateRepository
import com.example.test.immersive.ItemState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class AmbientLightStateRepository() : BaseStateRepository() {
    override val stateFlow: StateFlow<ItemState> = MutableStateFlow(ItemState.DISABLED)

    override suspend fun requestState(state: ItemState): Boolean {
        return false
    }
}