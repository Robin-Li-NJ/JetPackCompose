package com.lahsuak.apps.jetpackcomposebasic

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.util.Log
import com.lahsuak.apps.jetpackcomposebasic.repo.DeviceAvailabilityRepository
import com.lahsuak.apps.jetpackcomposebasic.repo.KaraokeServiceKeepAliveRepository
import com.lahsuak.apps.jetpackcomposebasic.repo.ServiceAvailabilityRepository
import io.mockk.MockKAnnotations
import io.mockk.clearAllMocks
import io.mockk.coEvery
import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkStatic
import io.mockk.runs
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean

class KaraokeServiceKeepAliveRepositoryTest {
    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    @MockK(relaxed = true)
    private lateinit var context: Context

    private lateinit var karaokeServiceKeepAliveRepository: KaraokeServiceKeepAliveRepository

    @MockK(relaxed = true)
    private lateinit var serviceAvailabilityRepo: ServiceAvailabilityRepository

    @MockK(relaxed = true)
    private lateinit var deviceAvailabilityRepo: DeviceAvailabilityRepository

    private val serviceAvailableFlow = MutableStateFlow(false)
    private val deviceAvailableFlow = MutableStateFlow(false)

    @OptIn(ExperimentalCoroutinesApi::class)
    @Before
    fun setup() {
        MockKAnnotations.init(this)
        Dispatchers.setMain(testDispatcher)
        mockkStatic(Log::class)
        every { Log.i(any(), any()) } answers {
            println("Mock log:${args[0]}, ${args[1]}")
            0
        }
        mockkConstructor(IntentFilter::class)
        every { anyConstructed<IntentFilter>().addAction(any()) } just runs
        every { anyConstructed<IntentFilter>().addDataScheme(any()) } just runs

        mockkConstructor(Intent::class)
        every {
            anyConstructed<Intent>().setClassName(
                any() as String,
                any() as String
            )
        } returns mockk()

        every { serviceAvailabilityRepo.isAvailable } returns serviceAvailableFlow
        every { deviceAvailabilityRepo.isAvailable } returns deviceAvailableFlow

        karaokeServiceKeepAliveRepository = KaraokeServiceKeepAliveRepository(
            context, testScope, serviceAvailabilityRepo, deviceAvailabilityRepo
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @After
    fun cleanup() {
        clearAllMocks()
        Dispatchers.resetMain()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun testServiceKeepAliveInfoChange() = runTest {
        val serviceAvailable = AtomicBoolean(false)

        val serviceConnectionSlot = slot<ServiceConnection>()
        coEvery {
            context.bindService(any() as Intent, capture(serviceConnectionSlot), any() as Int)
        } answers {
            (args[1] as ServiceConnection).onServiceConnected(mockk(), mockk())
            true
        }
        coEvery {
            context.unbindService(any())
        } answers {
            (args[0] as ServiceConnection).onServiceDisconnected(mockk())
        }

        testScope.launch {
            karaokeServiceKeepAliveRepository.serviceAliveStateFlow.collect {
                println("service alive state: $it")
                serviceAvailable.set(it)
            }
        }

        serviceAvailableFlow.value = true
        deviceAvailableFlow.value = true

        testScope.testScheduler.advanceTimeBy(10_000)
        testScope.testScheduler.advanceUntilIdle()

        assert(serviceAvailable.get())
        assert(serviceConnectionSlot.isCaptured)

        println("Inject service disconnected")
        serviceConnectionSlot.captured.onServiceDisconnected(mockk())
        testScope.testScheduler.advanceTimeBy(2_000)
        assert(!serviceAvailable.get())
        testScope.testScheduler.advanceUntilIdle()
        assert(serviceAvailable.get())

        serviceAvailableFlow.value = false
        testScope.testScheduler.advanceTimeBy(10_000)
        testScope.testScheduler.advanceUntilIdle()
        assert(!serviceAvailable.get())

        serviceAvailableFlow.value = true
        testScope.testScheduler.advanceTimeBy(10_000)
        testScope.testScheduler.advanceUntilIdle()
        assert(serviceAvailable.get())


        deviceAvailableFlow.value = false
        testScope.testScheduler.advanceTimeBy(10_000)
        testScope.testScheduler.advanceUntilIdle()
        assert(!serviceAvailable.get())

        deviceAvailableFlow.value = true
        testScope.testScheduler.advanceTimeBy(10_000)
        testScope.testScheduler.advanceUntilIdle()
        assert(serviceAvailable.get())
    }
}