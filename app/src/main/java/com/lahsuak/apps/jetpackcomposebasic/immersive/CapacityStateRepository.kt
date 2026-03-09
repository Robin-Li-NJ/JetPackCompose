package com.example.test.immersive

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class CapacityStateRepository(
    private val featureAvailStateRepo: BaseStateRepository,
    private val toggleStateRepo: BaseStateRepository,
    private val permissionStateRepo: BaseStateRepository,
    private val ambientLightStateRepo: BaseStateRepository,
    workingScope: CoroutineScope,
) {
    val capacityStateFlow = combine(
        featureAvailStateRepo.stateFlow,
        toggleStateRepo.stateFlow,
        permissionStateRepo.stateFlow,
        ambientLightStateRepo.stateFlow

    ) { available, toggle, permission, ambientLight, ->
        CapacityState(
            featureAvailableState = available.value,
            toggleState = toggle.value,
            permissionState = permission.value,
            ambientLightState = ambientLight.value,
        )
    }.stateIn(
        scope = workingScope,
        started = SharingStarted.Lazily,
        initialValue = CapacityState()
    )

    suspend fun requestToggleState(enabled: Boolean) {
        toggleStateRepo.requestState(if (enabled) ItemState.ENABLED else ItemState.DISABLED)
    }

    suspend fun requestPermissionState(granted: Boolean) {
        // for now, only support granted request
        if (granted.not()) {
            return
        }
        permissionStateRepo.requestState(if (granted) ItemState.ENABLED else ItemState.DISABLED)
    }
}

data class CapacityState(
    val featureAvailableState: Int = 0,
    val toggleState: Int = 0,
    val permissionState: Int = 0,
    val ambientLightState: Int = 0,
) {
    fun isCapacityEnabled(): Boolean = featureAvailableState == ItemState.ENABLED.value &&
            toggleState == ItemState.ENABLED.value &&
            permissionState == ItemState.ENABLED.value &&
            ambientLightState == ItemState.ENABLED.value
}
