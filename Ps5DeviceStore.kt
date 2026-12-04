package com.gametranslate.shared.data

import android.content.Context
import com.gametranslate.shared.ps5.Ps5Device
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** حفظ قائمة أجهزة PS5 (الاسم والعنوان فقط) في تفضيلات التطبيق. */
class Ps5DeviceStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("ps5_devices", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(Ps5Device.serializer())

    fun load(): List<Ps5Device> = try {
        prefs.getString("list", null)?.let { json.decodeFromString(serializer, it) } ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    fun save(list: List<Ps5Device>) {
        prefs.edit().putString("list", json.encodeToString(serializer, list)).apply()
    }
}
