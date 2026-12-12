package com.offlinetranslator.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.nl.translate.TranslateLanguage
import com.offlinetranslator.app.data.HistoryStorage
import com.offlinetranslator.app.data.TranslationRepository
import com.offlinetranslator.app.model.SupportedLanguages
import com.offlinetranslator.app.model.TranslationRecord
import com.offlinetranslator.app.util.OcrHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TranslatorUiState(
    val sourceLangCode: String = TranslateLanguage.ENGLISH,
    val targetLangCode: String = TranslateLanguage.VIETNAMESE,
    val detectedLangCode: String? = null,
    val inputText: String = "",
    val translatedText: String = "",
    val isTranslating: Boolean = false,
    val isScanningOcr: Boolean = false,
    val downloadedLanguages: Set<String> = emptySet(),
    val downloadingLanguages: Set<String> = emptySet(),
    val requireWifiForDownload: Boolean = false,
    val history: List<TranslationRecord> = emptyList(),
    val showFavoritesOnly: Boolean = false,
    val statusMessage: String? = null
)

class TranslatorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TranslationRepository()
    private val historyStorage = HistoryStorage(application)

    private val _uiState = MutableStateFlow(TranslatorUiState())
    val uiState: StateFlow<TranslatorUiState> = _uiState.asStateFlow()

    init {
        refreshDownloadedModels()
        loadHistory()
    }

    fun refreshDownloadedModels() {
        viewModelScope.launch {
            try {
                val downloaded = repository.getDownloadedLanguageCodes()
                _uiState.update { it.copy(downloadedLanguages = downloaded) }
            } catch (e: Exception) {
                setStatus("Không thể kiểm tra danh sách gói ngôn ngữ: ${e.localizedMessage ?: "Lỗi"}")
            }
        }
    }

    private fun loadHistory() {
        viewModelScope.launch {
            val saved = historyStorage.loadAll()
            _uiState.update { it.copy(history = saved) }
        }
    }

    fun onInputTextChanged(text: String) {
        _uiState.update {
            it.copy(
                inputText = text,
                translatedText = if (text.isBlank()) "" else it.translatedText,
                detectedLangCode = if (text.isBlank()) null else it.detectedLangCode
            )
        }
    }

    fun onVoiceInputRecognized(spokenText: String) {
        if (spokenText.isBlank()) return
        _uiState.update { it.copy(inputText = spokenText, detectedLangCode = null) }
        translateNow()
    }

    fun scanImageAndTranslate(imageUri: Uri) {
        val currentSourceLang = _uiState.value.sourceLangCode
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningOcr = true, statusMessage = null) }
            try {
                val extractedText = OcrHelper.recognizeTextFromUri(
                    context = getApplication(),
                    imageUri = imageUri,
                    sourceLangCode = currentSourceLang
                )
                if (extractedText.isBlank()) {
                    _uiState.update {
                        it.copy(
                            isScanningOcr = false,
                            statusMessage = "Không tìm thấy văn bản rõ nét trong ảnh. Hãy thử chụp gần và đủ sáng hơn."
                        )
                    }
                    return@launch
                }
                _uiState.update {
                    it.copy(
                        isScanningOcr = false,
                        inputText = extractedText,
                        detectedLangCode = null
                    )
                }
                translateNow()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isScanningOcr = false,
                        statusMessage = "Quét chữ thất bại: ${e.localizedMessage ?: "Lỗi không xác định"}"
                    )
                }
            }
        }
    }

    fun selectSourceLanguage(code: String) {
        _uiState.update { current ->
            val adjustedTarget = if (code != SupportedLanguages.AUTO_DETECT_CODE && code == current.targetLangCode) {
                if (current.sourceLangCode != SupportedLanguages.AUTO_DETECT_CODE) {
                    current.sourceLangCode
                } else {
                    if (code == TranslateLanguage.VIETNAMESE) TranslateLanguage.ENGLISH else TranslateLanguage.VIETNAMESE
                }
            } else {
                current.targetLangCode
            }
            current.copy(
                sourceLangCode = code,
                targetLangCode = adjustedTarget,
                detectedLangCode = null
            )
        }
    }

    fun selectTargetLanguage(code: String) {
        if (code == SupportedLanguages.AUTO_DETECT_CODE) return
        _uiState.update { current ->
            val adjustedSource = if (code == current.sourceLangCode) {
                current.targetLangCode
            } else {
                current.sourceLangCode
            }
            current.copy(
                sourceLangCode = adjustedSource,
                targetLangCode = code
            )
        }
    }

    fun swapLanguages() {
        _uiState.update { current ->
            val effectiveSource = if (current.sourceLangCode == SupportedLanguages.AUTO_DETECT_CODE) {
                current.detectedLangCode ?: TranslateLanguage.ENGLISH
            } else {
                current.sourceLangCode
            }
            if (effectiveSource == current.targetLangCode) return@update current
            current.copy(
                sourceLangCode = current.targetLangCode,
                targetLangCode = effectiveSource,
                detectedLangCode = null,
                inputText = current.translatedText.ifBlank { current.inputText },
                translatedText = ""
            )
        }
    }

    fun toggleWifiOnly(enabled: Boolean) {
        _uiState.update { it.copy(requireWifiForDownload = enabled) }
    }

    fun translateNow() {
        val state = _uiState.value
        val text = state.inputText.trim()
        if (text.isBlank()) {
            setStatus("Vui lòng nhập văn bản cần dịch.")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isTranslating = true, statusMessage = null) }
            try {
                val resolvedSource = if (state.sourceLangCode == SupportedLanguages.AUTO_DETECT_CODE) {
                    val detected = repository.detectLanguage(text)
                    if (detected == null) {
                        _uiState.update { it.copy(isTranslating = false) }
                        setStatus("Không nhận diện được ngôn ngữ. Hãy chọn ngôn ngữ nguồn thủ công.")
                        return@launch
                    }
                    _uiState.update { it.copy(detectedLangCode = detected) }
                    detected
                } else {
                    state.sourceLangCode
                }

                val target = state.targetLangCode
                val downloaded = repository.getDownloadedLanguageCodes()
                val missingModels = listOf(resolvedSource, target)
                    .distinct()
                    .filter { it !in downloaded }

                if (missingModels.isNotEmpty()) {
                    val missingNames = missingModels.mapNotNull { SupportedLanguages.findByCode(it)?.vietnameseName }
                    setStatus("Đang tải gói offline: ${missingNames.joinToString(", ")}...")
                }

                val result = repository.translate(
                    text = text,
                    sourceLangCode = resolvedSource,
                    targetLangCode = target,
                    requireWifiForDownload = state.requireWifiForDownload,
                    autoDownloadIfNeeded = true
                )

                val updatedDownloaded = repository.getDownloadedLanguageCodes()
                val newRecord = TranslationRecord(
                    sourceLangCode = resolvedSource,
                    targetLangCode = target,
                    sourceText = text,
                    translatedText = result
                )
                val updatedHistory = listOf(newRecord) + _uiState.value.history.filterNot {
                    it.sourceText == text &&
                        it.sourceLangCode == resolvedSource &&
                        it.targetLangCode == target &&
                        !it.isFavorite
                }
                historyStorage.saveAll(updatedHistory)

                _uiState.update {
                    it.copy(
                        translatedText = result,
                        isTranslating = false,
                        downloadedLanguages = updatedDownloaded,
                        history = updatedHistory,
                        statusMessage = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isTranslating = false) }
                setStatus(
                    "Không thể dịch (nếu chưa tải gói ngôn ngữ, cần kết nối mạng lần đầu): ${e.localizedMessage ?: "Lỗi không xác định"}"
                )
            }
        }
    }

    fun downloadLanguage(code: String) {
        if (code in _uiState.value.downloadingLanguages) return
        viewModelScope.launch {
            _uiState.update { it.copy(downloadingLanguages = it.downloadingLanguages + code) }
            try {
                repository.downloadLanguageModel(code, _uiState.value.requireWifiForDownload)
                val updated = repository.getDownloadedLanguageCodes()
                val name = SupportedLanguages.findByCode(code)?.vietnameseName ?: code
                _uiState.update {
                    it.copy(
                        downloadedLanguages = updated,
                        downloadingLanguages = it.downloadingLanguages - code,
                        statusMessage = "Đã tải xong gói $name (dùng offline)."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        downloadingLanguages = it.downloadingLanguages - code,
                        statusMessage = "Tải gói thất bại. Kiểm tra kết nối mạng/Wi-Fi: ${e.localizedMessage ?: ""}"
                    )
                }
            }
        }
    }

    fun deleteLanguage(code: String) {
        viewModelScope.launch {
            try {
                repository.deleteLanguageModel(code)
                val updated = repository.getDownloadedLanguageCodes()
                val name = SupportedLanguages.findByCode(code)?.vietnameseName ?: code
                _uiState.update {
                    it.copy(
                        downloadedLanguages = updated,
                        statusMessage = "Đã xóa gói $name khỏi thiết bị."
                    )
                }
            } catch (e: Exception) {
                setStatus("Không thể xóa gói ngôn ngữ: ${e.localizedMessage ?: ""}")
            }
        }
    }

    fun toggleFavorite(recordId: String) {
        viewModelScope.launch {
            val updated = _uiState.value.history.map { record ->
                if (record.id == recordId) record.copy(isFavorite = !record.isFavorite) else record
            }
            historyStorage.saveAll(updated)
            _uiState.update { it.copy(history = updated) }
        }
    }

    fun deleteHistoryItem(recordId: String) {
        viewModelScope.launch {
            val updated = _uiState.value.history.filterNot { it.id == recordId }
            historyStorage.saveAll(updated)
            _uiState.update { it.copy(history = updated) }
        }
    }

    fun clearHistory(keepFavorites: Boolean = true) {
        viewModelScope.launch {
            val updated = if (keepFavorites) {
                _uiState.value.history.filter { it.isFavorite }
            } else {
                emptyList()
            }
            historyStorage.saveAll(updated)
            _uiState.update {
                it.copy(
                    history = updated,
                    statusMessage = if (keepFavorites) "Đã xóa lịch sử (giữ lại mục yêu thích)." else "Đã xóa toàn bộ lịch sử."
                )
            }
        }
    }

    fun toggleShowFavoritesOnly(favoritesOnly: Boolean) {
        _uiState.update { it.copy(showFavoritesOnly = favoritesOnly) }
    }

    fun loadRecordIntoTranslator(record: TranslationRecord) {
        _uiState.update {
            it.copy(
                sourceLangCode = record.sourceLangCode,
                targetLangCode = record.targetLangCode,
                detectedLangCode = null,
                inputText = record.sourceText,
                translatedText = record.translatedText
            )
        }
    }

    fun clearInput() {
        _uiState.update {
            it.copy(inputText = "", translatedText = "", detectedLangCode = null)
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun setStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    override fun onCleared() {
        super.onCleared()
        repository.close()
    }
}
