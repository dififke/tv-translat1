package com.gametranslate.shared

import com.gametranslate.shared.core.TextUtils
import com.gametranslate.shared.ps5.*
import com.gametranslate.shared.translate.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class RetryAndDevicesTest {
    private val req = TranslationRequest(listOf("Hello"), "en", "ar")

    private class Flaky(private val failures: Int, private val error: () -> TranslationException) : TranslationProvider {
        override val name = "flaky"
        var calls = 0
        override suspend fun translate(request: TranslationRequest): List<String> {
            calls++
            if (calls <= failures) throw error()
            return listOf("ok")
        }
    }

    @Test fun retriesNetworkErrorsThenSucceeds() = runBlocking {
        val delays = mutableListOf<Long>()
        val inner = Flaky(2) { TranslationException.Network() }
        val p = RetryingProvider(inner, maxAttempts = 3, baseDelayMs = 100, sleep = { delays.add(it) })
        assertEquals(listOf("ok"), p.translate(req))
        assertEquals(3, inner.calls)
        assertEquals(listOf(100L, 200L), delays)
    }

    @Test fun givesUpAfterMaxAttempts() = runBlocking {
        val inner = Flaky(10) { TranslationException.RateLimited() }
        val p = RetryingProvider(inner, maxAttempts = 3, sleep = { })
        try { p.translate(req); fail() } catch (e: TranslationException.RateLimited) { }
        assertEquals(3, inner.calls)
    }

    @Test fun doesNotRetryInvalidKey() = runBlocking {
        val inner = Flaky(10) { TranslationException.InvalidKey() }
        val p = RetryingProvider(inner, sleep = { })
        try { p.translate(req); fail() } catch (e: TranslationException.InvalidKey) { }
        assertEquals(1, inner.calls)
    }

    @Test fun ipValidation() {
        assertTrue(Ps5Devices.isValidIpv4("192.168.1.20"))
        assertFalse(Ps5Devices.isValidIpv4("192.168.1"))
        assertFalse(Ps5Devices.isValidIpv4("256.1.1.1"))
        assertFalse(Ps5Devices.isValidIpv4("a.b.c.d"))
        assertFalse(Ps5Devices.isValidIpv4(""))
    }

    @Test fun addRemoveDeviceAndDuplicates() {
        val (l1, e1) = Ps5Devices.add(emptyList(), " صالة ", "192.168.1.20")
        assertNull(e1)
        assertEquals("صالة", l1[0].name)
        assertEquals(Ps5Registration.NOT_REGISTERED, l1[0].registration)
        val (l2, e2) = Ps5Devices.add(l1, "x", "192.168.1.20")
        assertNotNull(e2); assertEquals(1, l2.size)
        val (_, e3) = Ps5Devices.add(l1, "x", "bad")
        assertNotNull(e3)
        assertTrue(Ps5Devices.remove(l1, "192.168.1.20").isEmpty())
    }

    @Test fun glossaryRoundTrip() {
        val m = mapOf("Kratos" to "كريتوس", "Atreus" to "أتريوس")
        assertEquals(m, TextUtils.parseGlossary(TextUtils.formatGlossary(m)))
    }
}
