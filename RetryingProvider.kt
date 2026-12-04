package com.gametranslate.shared.translate

import kotlinx.coroutines.delay

/**
 * يغلّف أي مزوّد ترجمة ويعيد المحاولة تلقائياً عند أخطاء مؤقتة فقط (انقطاع الشبكة أو حد الطلبات)
 * بتأخير متزايد. أخطاء المفتاح والاستجابة غير الصالحة لا تُعاد لأنها لن تنجح.
 * دالة `sleep` قابلة للاستبدال كي تُختبر المنطق دون انتظار حقيقي.
 */
class RetryingProvider(
    private val inner: TranslationProvider,
    private val maxAttempts: Int = 3,
    private val baseDelayMs: Long = 600,
    private val sleep: suspend (Long) -> Unit = { delay(it) }
) : TranslationProvider {
    override val name: String get() = inner.name
    override val cacheable: Boolean get() = inner.cacheable

    override suspend fun translate(request: TranslationRequest): List<String> {
        var attempt = 0
        while (true) {
            try {
                return inner.translate(request)
            } catch (e: TranslationException) {
                attempt++
                val retryable = e is TranslationException.Network || e is TranslationException.RateLimited
                if (!retryable || attempt >= maxAttempts) throw e
                sleep(baseDelayMs * (1L shl (attempt - 1)))
            }
        }
    }
}
