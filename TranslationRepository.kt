package com.offlinetranslator.app.data

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.tasks.await

/**
 * Quản lý nhận diện ngôn ngữ, tải/xóa mô hình offline và dịch văn bản qua Google ML Kit.
 */
class TranslationRepository {

    private val modelManager = RemoteModelManager.getInstance()
    private val languageIdentifier = LanguageIdentification.getClient()
    private val activeTranslators = mutableMapOf<Pair<String, String>, Translator>()

    suspend fun getDownloadedLanguageCodes(): Set<String> {
        val models = modelManager.getDownloadedModels(TranslateRemoteModel::class.java).await()
        return models.map { it.language }.toSet()
    }

    suspend fun downloadLanguageModel(languageCode: String, requireWifi: Boolean) {
        val model = TranslateRemoteModel.Builder(languageCode).build()
        val conditionsBuilder = DownloadConditions.Builder()
        if (requireWifi) {
            conditionsBuilder.requireWifi()
        }
        modelManager.download(model, conditionsBuilder.build()).await()
    }

    suspend fun deleteLanguageModel(languageCode: String) {
        val model = TranslateRemoteModel.Builder(languageCode).build()
        modelManager.deleteDownloadedModel(model).await()
        val keysToRemove = activeTranslators.keys.filter {
            it.first == languageCode || it.second == languageCode
        }
        keysToRemove.forEach { key ->
            activeTranslators.remove(key)?.close()
        }
    }

    suspend fun detectLanguage(text: String): String? {
        if (text.isBlank()) return null
        val tag = languageIdentifier.identifyLanguage(text).await()
        if (tag == "und") return null
        val normalizedTag = tag.substringBefore("-")
        return TranslateLanguage.fromLanguageTag(normalizedTag)
    }

    suspend fun translate(
        text: String,
        sourceLangCode: String,
        targetLangCode: String,
        requireWifiForDownload: Boolean,
        autoDownloadIfNeeded: Boolean = true
    ): String {
        if (text.isBlank()) return ""
        if (sourceLangCode == targetLangCode) return text

        val key = sourceLangCode to targetLangCode
        val translator = activeTranslators.getOrPut(key) {
            val options = TranslatorOptions.Builder()
                .setSourceLanguage(sourceLangCode)
                .setTargetLanguage(targetLangCode)
                .build()
            Translation.getClient(options)
        }

        if (autoDownloadIfNeeded) {
            val conditionsBuilder = DownloadConditions.Builder()
            if (requireWifiForDownload) {
                conditionsBuilder.requireWifi()
            }
            translator.downloadModelIfNeeded(conditionsBuilder.build()).await()
        }

        return translator.translate(text).await()
    }

    fun close() {
        activeTranslators.values.forEach { it.close() }
        activeTranslators.clear()
        languageIdentifier.close()
    }
}
