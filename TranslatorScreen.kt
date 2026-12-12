package com.offlinetranslator.app.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.offlinetranslator.app.model.LanguageItem
import com.offlinetranslator.app.model.SupportedLanguages
import com.offlinetranslator.app.ui.TranslatorUiState
import com.offlinetranslator.app.util.OcrHelper

@Composable
fun TranslatorScreen(
    uiState: TranslatorUiState,
    onSourceLanguageSelected: (String) -> Unit,
    onTargetLanguageSelected: (String) -> Unit,
    onSwapLanguages: () -> Unit,
    onInputTextChanged: (String) -> Unit,
    onTranslateClick: () -> Unit,
    onClearInput: () -> Unit,
    onOcrImageSelected: (Uri) -> Unit,
    onVoiceInputRecognized: (String) -> Unit,
    onSpeak: (text: String, langCode: String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            onOcrImageSelected(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = OcrHelper.createTempImageUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            onShowMessage("Cần cấp quyền Camera để quét văn bản từ ảnh.")
        }
    }

    fun launchCameraOcr() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val uri = OcrHelper.createTempImageUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onOcrImageSelected(uri)
        }
    }

    val voiceInputLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                onVoiceInputRecognized(spoken)
            }
        }
    }

    fun launchVoiceInput() {
        val sourceLocale = SupportedLanguages.findByCode(uiState.sourceLangCode)?.locale
        val languageTag = if (uiState.sourceLangCode == SupportedLanguages.AUTO_DETECT_CODE) {
            java.util.Locale.getDefault().toLanguageTag()
        } else {
            sourceLocale?.toLanguageTag() ?: "vi-VN"
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Hãy nói câu cần dịch...")
        }
        try {
            voiceInputLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            onShowMessage("Thiết bị chưa cài dịch vụ nhận diện giọng nói (Google Speech Services).")
        }
    }

    val effectiveSourceCode = if (uiState.sourceLangCode == SupportedLanguages.AUTO_DETECT_CODE) {
        uiState.detectedLangCode
    } else {
        uiState.sourceLangCode
    }
    val isOfflineReady = (effectiveSourceCode == null || effectiveSourceCode in uiState.downloadedLanguages) &&
        (uiState.targetLangCode in uiState.downloadedLanguages)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LanguageDropdownButton(
                modifier = Modifier.weight(1f),
                selectedCode = uiState.sourceLangCode,
                detectedCode = uiState.detectedLangCode,
                languages = listOf(SupportedLanguages.autoDetectItem) + SupportedLanguages.all,
                downloadedLanguages = uiState.downloadedLanguages,
                onSelected = onSourceLanguageSelected
            )

            IconButton(onClick = onSwapLanguages) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = "Đảo ngôn ngữ",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            LanguageDropdownButton(
                modifier = Modifier.weight(1f),
                selectedCode = uiState.targetLangCode,
                detectedCode = null,
                languages = SupportedLanguages.all,
                downloadedLanguages = uiState.downloadedLanguages,
                onSelected = onTargetLanguageSelected
            )
        }

        AssistChip(
            onClick = {},
            label = {
                Text(
                    text = if (isOfflineReady) {
                        "Sẵn sàng dịch 100% Offline"
                    } else {
                        "Chưa tải đủ gói ngôn ngữ (cần mạng lần đầu)"
                    },
                    style = MaterialTheme.typography.labelMedium
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = if (isOfflineReady) Icons.Rounded.CheckCircle else Icons.Rounded.CloudOff,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = if (isOfflineReady) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                )
            }
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val sourceLabel = SupportedLanguages.findByCode(uiState.sourceLangCode)?.vietnameseName ?: ""
                    val detectedSuffix = uiState.detectedLangCode?.let { code ->
                        SupportedLanguages.findByCode(code)?.vietnameseName?.let { " ($it)" }
                    }.orEmpty()

                    Text(
                        text = sourceLabel + detectedSuffix,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row {
                        if (uiState.inputText.isNotBlank() && effectiveSourceCode != null) {
                            IconButton(onClick = { onSpeak(uiState.inputText, effectiveSourceCode) }) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = "Đọc văn bản gốc")
                            }
                        }
                        if (uiState.inputText.isNotBlank()) {
                            IconButton(onClick = onClearInput) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Xóa văn bản")
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.inputText,
                    onValueChange = onInputTextChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(135.dp),
                    placeholder = { Text("Nhập văn bản, nói hoặc chụp ảnh để dịch...") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { launchVoiceInput() },
                        enabled = !uiState.isScanningOcr && !uiState.isTranslating,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Nói", maxLines = 1)
                    }

                    FilledTonalButton(
                        onClick = { launchCameraOcr() },
                        enabled = !uiState.isScanningOcr && !uiState.isTranslating,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Camera", maxLines = 1)
                    }

                    FilledTonalButton(
                        onClick = { galleryPickerLauncher.launch("image/*") },
                        enabled = !uiState.isScanningOcr && !uiState.isTranslating,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ảnh", maxLines = 1)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onTranslateClick,
                    enabled = !uiState.isTranslating && !uiState.isScanningOcr && uiState.inputText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (uiState.isScanningOcr || uiState.isTranslating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (uiState.isScanningOcr) "Đang quét chữ từ ảnh..." else "Đang dịch...")
                    } else {
                        Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Dịch ngay")
                    }
                }
            }
        }

        if (uiState.translatedText.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = SupportedLanguages.findByCode(uiState.targetLangCode)?.vietnameseName ?: "",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )

                        Row {
                            IconButton(onClick = { onSpeak(uiState.translatedText, uiState.targetLangCode) }) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = "Đọc bản dịch")
                            }
                            IconButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(uiState.translatedText))
                                    onShowMessage("Đã sao chép bản dịch.")
                                }
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Sao chép")
                            }
                            IconButton(
                                onClick = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        putExtra(Intent.EXTRA_TEXT, uiState.translatedText)
                                        type = "text/plain"
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Chia sẻ bản dịch"))
                                }
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Chia sẻ")
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    Text(
                        text = uiState.translatedText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageDropdownButton(
    modifier: Modifier = Modifier,
    selectedCode: String,
    detectedCode: String?,
    languages: List<LanguageItem>,
    downloadedLanguages: Set<String>,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedItem = SupportedLanguages.findByCode(selectedCode)
    val label = if (selectedCode == SupportedLanguages.AUTO_DETECT_CODE && detectedCode != null) {
        SupportedLanguages.findByCode(detectedCode)?.vietnameseName ?: "Tự động"
    } else {
        selectedItem?.vietnameseName ?: selectedCode
    }

    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            languages.forEach { lang ->
                val isDownloaded = lang.code in downloadedLanguages
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${lang.vietnameseName} (${lang.nativeName})",
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isDownloaded) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Đã tải offline",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelected(lang.code)
                    }
                )
            }
        }
    }
}
