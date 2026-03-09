package com.lahsuak.apps.jetpackcomposebasic

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.util.Log
import com.lahsuak.apps.jetpackcomposebasic.repo.DeviceAvailabilityRepository
import io.mockk.MockKAnnotations
import io.mockk.clearAllMocks
import io.mockk.coVerify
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
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.util.concurrent.CancellationException
import java.util.concurrent.atomic.AtomicBoolean

class DeviceAvailabilityRepositoryTest {
    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    @MockK(relaxed = true)
    private lateinit var context: Context

    @MockK(relaxed = true)
    private lateinit var audioManager: AudioManager

    private val broadcastReceiverSlot = slot<BroadcastReceiver>()

    private lateinit var deviceAvailabilityRepo: DeviceAvailabilityRepository

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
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
        every { Log.i(any(), any(), any()) } answers {
            println("Mock log:${args[0]}, ${args[1]}, ${args[2]}")
            0
        }
        mockkConstructor(IntentFilter::class)
        every { anyConstructed<IntentFilter>().addAction(any()) } just runs
        every { anyConstructed<IntentFilter>().addDataScheme(any()) } just runs

        every { context.getSystemService(Context.AUDIO_SERVICE) } returns audioManager
        every { audioManager.getDevices(any()) } returns emptyArray()

        every { context.registerReceiver(capture(broadcastReceiverSlot), any()) } returns mockk()
        every {
            context.registerReceiver(
                capture(broadcastReceiverSlot),
                any(),
                any()
            )
        } returns mockk()

        deviceAvailabilityRepo = DeviceAvailabilityRepository(context, testScope)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @After
    fun cleanup() {
        clearAllMocks()
        Dispatchers.resetMain()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun testServiceAvailability() = runTest {
        val availability = AtomicBoolean(false)
        testScope.launch {
            deviceAvailabilityRepo.isAvailable.collect {
                println("isAvailable: $it")
                availability.set(it)
            }
        }
        testDispatcher.scheduler.advanceUntilIdle()
        assert(!availability.get())
        assert(broadcastReceiverSlot.isCaptured)

        val mockUsbDevice = mockk<AudioDeviceInfo>(relaxed = true)
        every { audioManager.getDevices(any()) } returns arrayOf(mockUsbDevice)
        every { mockUsbDevice.type } returns AudioDeviceInfo.TYPE_USB_DEVICE
        broadcastReceiverSlot.captured.onReceive(mockk(relaxed = true), mockk(relaxed = true))
        testDispatcher.scheduler.advanceUntilIdle()
        assert(availability.get())

        every { mockUsbDevice.type } returns AudioDeviceInfo.TYPE_BUILTIN_MIC
        broadcastReceiverSlot.captured.onReceive(mockk(relaxed = true), mockk(relaxed = true))
        testDispatcher.scheduler.advanceUntilIdle()
        assert(!availability.get())

        testScope.cancel(CancellationException())
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 1) {
            context.unregisterReceiver(any())
        }
    }
}