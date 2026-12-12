package com.offlinetranslator.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.offlinetranslator.app.model.SupportedLanguages
import com.offlinetranslator.app.ui.TranslatorViewModel
import com.offlinetranslator.app.ui.screens.HistoryScreen
import com.offlinetranslator.app.ui.screens.LanguageManagerScreen
import com.offlinetranslator.app.ui.screens.TranslatorScreen
import com.offlinetranslator.app.ui.theme.OfflineTranslatorTheme
import com.offlinetranslator.app.util.TextToSpeechHelper
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OfflineTranslatorTheme {
                OfflineTranslatorApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineTranslatorApp(viewModel: TranslatorViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val ttsHelper = remember { TextToSpeechHelper(context) }
    DisposableEffect(Unit) {
        onDispose { ttsHelper.shutdown() }
    }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearStatusMessage()
    }

    val topTitle = when (selectedTab) {
        0 -> "Dịch Offline"
        1 -> "Gói Ngôn Ngữ"
        else -> "Lịch Sử & Yêu Thích"
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(title = { Text(topTitle) })
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.Translate, contentDescription = null) },
                    label = { Text("Dịch") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = {
                        selectedTab = 1
                        viewModel.refreshDownloadedModels()
                    },
                    icon = { Icon(Icons.Rounded.CloudDownload, contentDescription = null) },
                    label = { Text("Gói ngôn ngữ") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.History, contentDescription = null) },
                    label = { Text("Lịch sử") }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> TranslatorScreen(
                    uiState = uiState,
                    onSourceLanguageSelected = viewModel::selectSourceLanguage,
                    onTargetLanguageSelected = viewModel::selectTargetLanguage,
                    onSwapLanguages = viewModel::swapLanguages,
                    onInputTextChanged = viewModel::onInputTextChanged,
                    onTranslateClick = viewModel::translateNow,
                    onClearInput = viewModel::clearInput,
                    onOcrImageSelected = viewModel::scanImageAndTranslate,
                    onVoiceInputRecognized = viewModel::onVoiceInputRecognized,
                    onSpeak = { text, langCode ->
                        val locale = SupportedLanguages.findByCode(langCode)?.locale
                        val ok = locale != null && ttsHelper.speak(text, locale)
                        if (!ok) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Thiết bị chưa hỗ trợ giọng đọc cho ngôn ngữ này.")
                            }
                        }
                    },
                    onShowMessage = { msg ->
                        coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )

                1 -> LanguageManagerScreen(
                    uiState = uiState,
                    onDownloadClick = viewModel::downloadLanguage,
                    onDeleteClick = viewModel::deleteLanguage,
                    onToggleWifiOnly = viewModel::toggleWifiOnly
                )

                2 -> HistoryScreen(
                    uiState = uiState,
                    onToggleFavoritesOnly = viewModel::toggleShowFavoritesOnly,
                    onRecordClick = { record ->
                        viewModel.loadRecordIntoTranslator(record)
                        selectedTab = 0
                    },
                    onToggleFavorite = viewModel::toggleFavorite,
                    onDeleteRecord = viewModel::deleteHistoryItem,
                    onClearHistory = { viewModel.clearHistory(keepFavorites = true) }
                )
            }
        }
    }
}
