package com.offlinetranslator.app.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await
import java.io.File

/**
 * Trích xuất văn bản từ ảnh/camera hoàn toàn ngoại tuyến bằng Google ML Kit Text Recognition v2.
 * Hỗ trợ tự động chọn bộ nhận diện chữ Latinh (Tiếng Việt, Anh, Pháp...), Trung, Nhật, Hàn.
 */
object OcrHelper {

    fun createTempImageUri(context: Context): Uri {
        val dir = File(context.cacheDir, "ocr_images").apply { mkdirs() }
        val file = File(dir, "ocr_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    suspend fun recognizeTextFromUri(
        context: Context,
        imageUri: Uri,
        sourceLangCode: String
    ): String {
        val image = InputImage.fromFilePath(context, imageUri)
        val recognizer = createRecognizerForLanguage(sourceLangCode)
        return try {
            val result = recognizer.process(image).await()
            result.text.trim()
        } finally {
            recognizer.close()
        }
    }

    private fun createRecognizerForLanguage(langCode: String): TextRecognizer {
        return when (langCode) {
            TranslateLanguage.CHINESE ->
                TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
            TranslateLanguage.JAPANESE ->
                TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build())
            TranslateLanguage.KOREAN ->
                TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
            else ->
                TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        }
    }
}
