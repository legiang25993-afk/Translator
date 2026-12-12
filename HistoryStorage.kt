package com.offlinetranslator.app.data

import android.content.Context
import com.offlinetranslator.app.model.TranslationRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Lưu trữ lịch sử dịch và mục yêu thích hoàn toàn ngoại tuyến bằng tệp JSON trong bộ nhớ nội bộ.
 */
class HistoryStorage(context: Context) {

    private val historyFile = File(context.filesDir, "translation_history.json")
    private val maxItems = 150

    suspend fun loadAll(): List<TranslationRecord> = withContext(Dispatchers.IO) {
        if (!historyFile.exists()) return@withContext emptyList()
        try {
            val content = historyFile.readText(Charsets.UTF_8)
            val jsonArray = JSONArray(content)
            buildList {
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    add(
                        TranslationRecord(
                            id = obj.getString("id"),
                            sourceLangCode = obj.getString("sourceLangCode"),
                            targetLangCode = obj.getString("targetLangCode"),
                            sourceText = obj.getString("sourceText"),
                            translatedText = obj.getString("translatedText"),
                            timestampMillis = obj.getLong("timestampMillis"),
                            isFavorite = obj.optBoolean("isFavorite", false)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun saveAll(records: List<TranslationRecord>) = withContext(Dispatchers.IO) {
        val trimmed = records.take(maxItems)
        val jsonArray = JSONArray()
        trimmed.forEach { record ->
            val obj = JSONObject().apply {
                put("id", record.id)
                put("sourceLangCode", record.sourceLangCode)
                put("targetLangCode", record.targetLangCode)
                put("sourceText", record.sourceText)
                put("translatedText", record.translatedText)
                put("timestampMillis", record.timestampMillis)
                put("isFavorite", record.isFavorite)
            }
            jsonArray.put(obj)
        }
        historyFile.writeText(jsonArray.toString(), Charsets.UTF_8)
    }
}
