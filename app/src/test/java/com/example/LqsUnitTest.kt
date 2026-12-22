package com.example

import com.example.core.model.BackupGameEntry
import com.example.core.model.BackupPayload
import com.example.core.model.DeviceTelemetry
import com.example.core.model.GamingProfileType
import com.example.core.model.UpdateCheckResult
import com.example.core.system.SecureUpdateSource
import com.example.ui.components.formatBytes
import com.example.ui.screens.computeOptimizationScore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LqsUnitTest {

    @Test
    fun `optimization score responds to high ram and high temperature`() {
        val healthy = DeviceTelemetry(
            ramTotalBytes = 8_000_000_000L,
            ramAvailableBytes = 5_000_000_000L,
            storageTotalBytes = 128_000_000_000L,
            storageAvailableBytes = 80_000_000_000L,
            batteryTempC = 29.0f
        )
        val stressed = DeviceTelemetry(
            ramTotalBytes = 8_000_000_000L,
            ramAvailableBytes = 500_000_000L,
            ramLowMemory = true,
            storageTotalBytes = 128_000_000_000L,
            storageAvailableBytes = 5_000_000_000L,
            batteryTempC = 44.0f
        )
        assertTrue(computeOptimizationScore(healthy) > computeOptimizationScore(stressed))
        assertTrue(computeOptimizationScore(stressed) >= 0.25f)
    }

    @Test
    fun `formatBytes handles null and scales accurately`() {
        assertEquals(null, formatBytes(null))
        assertTrue(formatBytes(512_000L)?.endsWith("KB") == true)
        assertTrue(formatBytes(50L * 1024L * 1024L)?.endsWith("MB") == true)
        assertTrue(formatBytes(4L * 1024L * 1024L * 1024L)?.endsWith("GB") == true)
    }

    @Test
    fun `gaming profile fallback defaults to balanced`() {
        assertEquals(GamingProfileType.PERFORMANCE, GamingProfileType.fromId("performance"))
        assertEquals(GamingProfileType.BATTERY_SAVER, GamingProfileType.fromId("battery_saver"))
        assertEquals(GamingProfileType.BALANCED, GamingProfileType.fromId("unknown_id"))
    }

    @Test
    fun `update source enforces https and reports not connected when unconfigured`() = runTest {
        val source = SecureUpdateSource()
        assertFalse(source.isConfigured)
        assertEquals(UpdateCheckResult.NotConnected, source.checkForUpdate("1.0.0", ""))
        val httpError = source.checkForUpdate("1.0.0", "http://insecure.example.com/update.json")
        assertTrue(httpError is UpdateCheckResult.Error)
        assertEquals(
            UpdateCheckResult.NotConnected,
            source.checkForUpdate("1.0.0", "https://updates.example.com/latest.json")
        )
    }

    @Test
    fun `sha256 integrity verifier validates matching and rejects tampered files`() {
        val tmp = File.createTempFile("lqs_update_test", ".bin")
        try {
            tmp.writeText("lqs-android-tweaks-payload")
            val validHash = SecureUpdateSource.computeSha256(tmp)
            assertTrue(SecureUpdateSource.verifyChecksum(tmp, validHash))
            assertFalse(SecureUpdateSource.verifyChecksum(tmp, "0000deadbeef"))
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun `device telemetry computes ram and storage fractions safely`() {
        val t = DeviceTelemetry(
            ramTotalBytes = 1000L,
            ramAvailableBytes = 250L,
            storageTotalBytes = 2000L,
            storageAvailableBytes = 500L
        )
        assertNotNull(t.ramUsageFraction)
        assertEquals(0.75f, t.ramUsageFraction!!, 0.001f)
        assertEquals(0.75f, t.storageUsedFraction!!, 0.001f)
    }
}
