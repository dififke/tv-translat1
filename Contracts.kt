package com.gametranslate.shared.core

import com.gametranslate.shared.model.AppSettings
import com.gametranslate.shared.model.RegionPreset
import com.gametranslate.shared.model.TranslationItem
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** قراءة النص من صورة. التنفيذ الفعلي (ML Kit) في طبقة Android، ويمكن إضافة مصادر أخرى لاحقاً. */
fun interface FrameOcr {
    suspend fun recognize(image: ByteArray, region: RegionPreset): List<String>
}

interface HistoryStore {
    suspend fun add(items: List<TranslationItem>)
    suspend fun recent(limit: Int): List<TranslationItem>
    suspend fun clear()
}

class InMemoryHistoryStore : HistoryStore {
    private val list = mutableListOf<TranslationItem>()
    private val mutex = Mutex()

    override suspend fun add(items: List<TranslationItem>) {
        mutex.withLock {
            list.addAll(items)
        }
    }

    override suspend fun recent(limit: Int): List<TranslationItem> {
        return mutex.withLock {
            list.asReversed().take(limit)
        }
    }

    override suspend fun clear() {
        mutex.withLock {
            list.clear()
        }
    }
}

data class ApiKeys(val gemini: String = "", val openAi: String = "")

interface SettingsRepository {
    val settings: StateFlow<AppSettings>
    fun update(transform: (AppSettings) -> AppSettings)
    fun keys(): ApiKeys
    fun updateKeys(gemini: String?, openAi: String?)
}
