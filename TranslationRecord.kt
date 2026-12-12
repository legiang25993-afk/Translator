package com.offlinetranslator.app.model

import java.util.UUID

data class TranslationRecord(
    val id: String = UUID.randomUUID().toString(),
    val sourceLangCode: String,
    val targetLangCode: String,
    val sourceText: String,
    val translatedText: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false
)
