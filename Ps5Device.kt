package com.gametranslate.shared.ps5

import kotlinx.serialization.Serializable

/**
 * حالة تسجيل الجهاز مع PlayStation. التسجيل الفعلي (الاقتران برمز الـ 8 أرقام) غير منفذ بعد،
 * لذلك لا يضبط أي كود في المشروع حالياً القيمة REGISTERED.
 */
@Serializable
enum class Ps5Registration { NOT_REGISTERED, REGISTERED }

/** جهاز PS5 محفوظ محلياً: الاسم وعنوان IP فقط. لا أسرار هنا. */
@Serializable
data class Ps5Device(
    val id: String,
    val name: String,
    val host: String,
    val registration: Ps5Registration = Ps5Registration.NOT_REGISTERED
)

/** منطق قائمة الأجهزة (بلا اعتماد على Android كي يُختبر على JVM). */
object Ps5Devices {
    fun isValidIpv4(host: String): Boolean {
        val p = host.split('.')
        return p.size == 4 && p.all { it.isNotEmpty() && it.length <= 3 && it.all(Char::isDigit) && (it.toIntOrNull() ?: -1) in 0..255 }
    }

    /** يعيد القائمة الجديدة ورسالة خطأ (أو null عند النجاح). */
    fun add(list: List<Ps5Device>, name: String, host: String): Pair<List<Ps5Device>, String?> {
        val h = host.trim()
        val n = name.trim().ifEmpty { "PS5" }
        if (!isValidIpv4(h)) return list to "عنوان IP غير صالح (مثال: 192.168.1.20)"
        if (list.any { it.host == h }) return list to "هذا الجهاز مضاف مسبقاً"
        return (list + Ps5Device(id = h, name = n, host = h)) to null
    }

    fun remove(list: List<Ps5Device>, id: String): List<Ps5Device> = list.filterNot { it.id == id }
}
