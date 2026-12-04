package com.gametranslate.shared

import com.gametranslate.shared.psn.*
import org.junit.Assert.*
import org.junit.Test

/** اختبارات منطق فقط بقيم وهمية؛ لا تتصل بـ PSN ولا تثبت نجاح ربط حقيقي. */
class PsnLinkTest {
    private val base = "https://remoteplay.dl.playstation.net/remoteplay/redirect"

    private fun fail(raw: String?) = (PsnRedirectParser.parse(raw) as PsnLinkResult.Failure).reason

    @Test fun parsesValidLink() {
        val r = PsnRedirectParser.parse("$base?code=FAKE_CODE_123&cid=fake-client") as PsnLinkResult.Success
        assertEquals("FAKE_CODE_123", r.code)
        assertEquals("fake-client", r.clientId)
    }

    @Test fun toleratesWhitespaceQuotesAndLineBreaks() {
        val r = PsnRedirectParser.parse("  \"$base?code=ABC\n&cid=X\"  ")
        assertTrue(r is PsnLinkResult.Success)
        assertEquals("ABC", (r as PsnLinkResult.Success).code)
    }

    @Test fun decodesPercentEncoding() {
        val r = PsnRedirectParser.parse("$base?code=a%2Bb%3D&cid=c") as PsnLinkResult.Success
        assertEquals("a+b=", r.code)
    }

    @Test fun rejectsEmptyAndGarbage() {
        assertEquals(PsnLinkResult.Reason.EMPTY, fail(null))
        assertEquals(PsnLinkResult.Reason.EMPTY, fail("   "))
        assertEquals(PsnLinkResult.Reason.NOT_A_URL, fail("not a url at all"))
        assertEquals(PsnLinkResult.Reason.NOT_A_URL, fail("http://remoteplay.dl.playstation.net/remoteplay/redirect?code=x"))
    }

    @Test fun rejectsWrongHostAndPath() {
        assertEquals(PsnLinkResult.Reason.WRONG_HOST, fail("https://evil.example.com/remoteplay/redirect?code=x"))
        assertEquals(PsnLinkResult.Reason.WRONG_HOST, fail("https://remoteplay.dl.playstation.net.evil.com/remoteplay/redirect?code=x"))
        assertEquals(PsnLinkResult.Reason.WRONG_PATH, fail("https://remoteplay.dl.playstation.net/other?code=x"))
    }

    @Test fun rejectsIncompleteLinks() {
        assertEquals(PsnLinkResult.Reason.MISSING_CODE, fail(base))
        assertEquals(PsnLinkResult.Reason.MISSING_CODE, fail("$base?code="))
        assertEquals(PsnLinkResult.Reason.MISSING_CODE, fail("$base?cid=only"))
    }

    @Test fun rejectsErrorResponse() {
        assertEquals(PsnLinkResult.Reason.ERROR_RETURNED, fail("$base?error=access_denied"))
    }

    @Test fun successToStringHidesCode() {
        val r = PsnRedirectParser.parse("$base?code=SECRETCODE&cid=c")
        assertFalse(r.toString().contains("SECRETCODE"))
    }

    @Test fun sessionExpiry() {
        val s = PsnSession("a", "r", expiresAtMs = 100_000)
        assertFalse(s.isExpired(nowMs = 0))
        assertTrue(s.isExpired(nowMs = 100_000))
        assertTrue(s.isExpired(nowMs = 50_000)) // ضمن هامش الأمان 60 ثانية
        assertTrue(s.canRefresh())
        assertFalse(PsnSession("a", null, 1).canRefresh())
        assertFalse(s.toString().contains("accessToken=a"))
    }

    @Test fun accountStateOnlyLinkedWithValidSession() {
        assertEquals(PsnAccountState.NOT_LINKED, psnAccountState(null, 0))
        assertEquals(PsnAccountState.LINKED, psnAccountState(PsnSession("a", "r", 1_000_000), 0))
        assertEquals(PsnAccountState.EXPIRED, psnAccountState(PsnSession("a", "r", 10), 1_000_000))
    }

    @Test fun redactorMasksSecrets() {
        val t = LogRedactor.redact(
            "GET $base?code=SECRET1&cid=ok Authorization: Bearer abc.def password=hunter2 {\"access_token\":\"XYZ\"}"
        )
        assertFalse(t.contains("SECRET1"))
        assertFalse(t.contains("abc.def"))
        assertFalse(t.contains("hunter2"))
        assertFalse(t.contains("XYZ"))
        assertTrue(t.contains("cid=ok"))
    }
}
