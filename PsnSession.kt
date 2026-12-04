package com.gametranslate.shared.psn

/**
 * بيانات جلسة PSN بعد نجاح التحقق الحقيقي. تُخزَّن عبر SecureStore (Android Keystore) فقط.
 * toString لا يكشف الرموز.
 */
data class PsnSession(
    val accessToken: String,
    val refreshToken: String?,
    val expiresAtMs: Long
) {
    fun isExpired(nowMs: Long, skewMs: Long = 60_000): Boolean = nowMs + skewMs >= expiresAtMs
    fun canRefresh(): Boolean = !refreshToken.isNullOrBlank()

    override fun toString() = "PsnSession(accessToken=***, refreshToken=***, expiresAtMs=$expiresAtMs)"
}

/** حالة الحساب كما تظهر في الواجهة. لا تُعتبر LINKED إلا بعد نجاح التحقق الفعلي. */
enum class PsnAccountState { NOT_LINKED, LINKING, LINKED, EXPIRED, FAILED }

fun psnAccountState(session: PsnSession?, nowMs: Long): PsnAccountState = when {
    session == null -> PsnAccountState.NOT_LINKED
    session.isExpired(nowMs) -> PsnAccountState.EXPIRED
    else -> PsnAccountState.LINKED
}
