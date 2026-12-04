package com.gametranslate.shared.psn

import java.net.URI
import java.net.URLDecoder

/**
 * نتيجة تحليل الرابط الذي يلصقه المستخدم بعد تسجيل الدخول في موقع PlayStation.
 * رمز التفويض مؤقت وحساس: لا يظهر في toString ولا في السجلات.
 */
sealed class PsnLinkResult {
    data class Success(val code: String, val clientId: String?) : PsnLinkResult() {
        override fun toString() = "Success(code=***, clientId=$clientId)"
    }

    data class Failure(val reason: Reason) : PsnLinkResult()

    enum class Reason(val messageAr: String) {
        EMPTY("لم يتم لصق أي رابط."),
        NOT_A_URL("النص الملصوق ليس رابطاً صحيحاً. انسخ الرابط كاملاً من شريط عنوان المتصفح."),
        WRONG_HOST("الرابط لا يعود إلى صفحة PlayStation الرسمية المتوقعة."),
        WRONG_PATH("هذا ليس رابط إعادة التوجيه الخاص بـ Remote Play."),
        ERROR_RETURNED("أعاد موقع PlayStation خطأً بدلاً من رمز تفويض. أعد تسجيل الدخول من البداية."),
        MISSING_CODE("الرابط ناقص: لا يحتوي على رمز التفويض (code). انسخه كاملاً بعد انتهاء تسجيل الدخول.")
    }
}

object PsnRedirectParser {
    const val EXPECTED_HOST = "remoteplay.dl.playstation.net"
    const val EXPECTED_PATH = "/remoteplay/redirect"
    private const val MAX_CODE_LENGTH = 512

    fun parse(raw: String?): PsnLinkResult {
        // يزيل المسافات وأسطر الفصل وعلامات الاقتباس التي يضيفها النسخ واللصق أحياناً.
        val cleaned = raw.orEmpty()
            .filter { !it.isWhitespace() }
            .trim('"', '\'', '<', '>', '“', '”')
        if (cleaned.isEmpty()) return PsnLinkResult.Failure(PsnLinkResult.Reason.EMPTY)

        val uri = try {
            URI(cleaned)
        } catch (e: Exception) {
            return PsnLinkResult.Failure(PsnLinkResult.Reason.NOT_A_URL)
        }
        if (!"https".equals(uri.scheme, ignoreCase = true) || uri.host == null) {
            return PsnLinkResult.Failure(PsnLinkResult.Reason.NOT_A_URL)
        }
        if (!EXPECTED_HOST.equals(uri.host, ignoreCase = true)) {
            return PsnLinkResult.Failure(PsnLinkResult.Reason.WRONG_HOST)
        }
        if (uri.path.orEmpty().trimEnd('/') != EXPECTED_PATH) {
            return PsnLinkResult.Failure(PsnLinkResult.Reason.WRONG_PATH)
        }

        val params = parseQuery(uri.rawQuery.orEmpty())
        if (params.containsKey("error")) {
            return PsnLinkResult.Failure(PsnLinkResult.Reason.ERROR_RETURNED)
        }
        val code = params["code"]
        if (code.isNullOrBlank() || code.length > MAX_CODE_LENGTH) {
            return PsnLinkResult.Failure(PsnLinkResult.Reason.MISSING_CODE)
        }
        return PsnLinkResult.Success(code, params["cid"]?.takeIf { it.isNotBlank() })
    }

    private fun parseQuery(query: String): Map<String, String> {
        val out = HashMap<String, String>()
        for (pair in query.split('&')) {
            if (pair.isEmpty()) continue
            val i = pair.indexOf('=')
            val key = decode(if (i < 0) pair else pair.substring(0, i))
            val value = if (i < 0) "" else decode(pair.substring(i + 1))
            if (!out.containsKey(key)) out[key] = value
        }
        return out
    }

    private fun decode(s: String): String = try {
        URLDecoder.decode(s, "UTF-8")
    } catch (e: Exception) {
        s
    }
}
