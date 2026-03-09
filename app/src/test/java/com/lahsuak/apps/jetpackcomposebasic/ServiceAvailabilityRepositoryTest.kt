package com.lahsuak.apps.jetpackcomposebasic

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.util.Log
import com.lahsuak.apps.jetpackcomposebasic.repo.ServiceAvailabilityRepository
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

class ServiceAvailabilityRepositoryTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    @MockK(relaxed = true)
    private lateinit var context: Context

    @MockK(relaxed = true)
    private lateinit var packageManager: PackageManager

    private val broadcastReceiverSlot = slot<BroadcastReceiver>()

    private lateinit var serviceAvailabilityRepo: ServiceAvailabilityRepository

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

        every { context.packageManager } returns packageManager
        every {
            packageManager.getPackageInfo(
                any() as String,
                any() as Int
            )
        } throws PackageManager.NameNotFoundException()

        every { context.registerReceiver(capture(broadcastReceiverSlot), any()) } returns mockk()
        every {
            context.registerReceiver(
                capture(broadcastReceiverSlot),
                any(),
                any()
            )
        } returns mockk()

        serviceAvailabilityRepo = ServiceAvailabilityRepository(context, testScope)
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
            serviceAvailabilityRepo.isAvailable.collect {
                println("isAvailable: $it")
                availability.set(it)
            }
        }
        testDispatcher.scheduler.advanceUntilIdle()
        assert(!availability.get())
        assert(broadcastReceiverSlot.isCaptured)

        every {
            packageManager.getPackageInfo(
                any() as String,
                any() as Int
            )
        } returns mockk(relaxed = true)
        broadcastReceiverSlot.captured.onReceive(mockk(relaxed = true), mockk(relaxed = true))
        testDispatcher.scheduler.advanceUntilIdle()
        assert(availability.get())

        every {
            packageManager.getPackageInfo(
                any() as String,
                any() as Int
            )
        } throws PackageManager.NameNotFoundException()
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