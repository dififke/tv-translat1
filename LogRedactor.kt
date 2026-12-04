package com.gametranslate.shared.psn

/** يخفي الرموز وكلمات المرور من أي نص قبل كتابته في السجلات أو عرضه في رسالة خطأ. */
object LogRedactor {
    private const val MASK = "***"

    private val patterns = listOf(
        // معاملات في الروابط أو النماذج: code=..., access_token=..., password=...
        Regex("(?i)\\b(code|access_token|refresh_token|id_token|token|password|passwd|npsso|api[_-]?key|key)=([^&\\s\"']+)") to "$1=$MASK",
        // ترويسات: Authorization: Bearer xxx / X-Token: xxx / x-goog-api-key: xxx
        Regex("(?i)\\b(authorization|x-token|x-goog-api-key)\\s*:\\s*[^\\r\\n]+") to "$1: $MASK",
        Regex("(?i)\\bbearer\\s+[A-Za-z0-9._\\-]+") to "Bearer $MASK",
        // حقول JSON: "access_token":"..."
        Regex("(?i)(\"(?:access_token|refresh_token|id_token|password|npsso|apiKey|geminiKey|openAiKey)\"\\s*:\\s*\")[^\"]*(\")") to "$1$MASK$2"
    )

    fun redact(text: String): String = patterns.fold(text) { acc, (re, repl) -> re.replace(acc, repl) }
}
