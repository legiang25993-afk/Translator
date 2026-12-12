package com.offlinetranslator.app.model

import com.google.mlkit.nl.translate.TranslateLanguage
import java.util.Locale

data class LanguageItem(
    val code: String,
    val vietnameseName: String,
    val nativeName: String,
    val locale: Locale
)

object SupportedLanguages {
    const val AUTO_DETECT_CODE = "auto"

    val autoDetectItem = LanguageItem(
        code = AUTO_DETECT_CODE,
        vietnameseName = "Tự động phát hiện",
        nativeName = "Auto",
        locale = Locale.getDefault()
    )

    val all: List<LanguageItem> = listOf(
        LanguageItem(TranslateLanguage.VIETNAMESE, "Tiếng Việt", "Tiếng Việt", Locale("vi", "VN")),
        LanguageItem(TranslateLanguage.ENGLISH, "Tiếng Anh", "English", Locale.US),
        LanguageItem(TranslateLanguage.JAPANESE, "Tiếng Nhật", "日本語", Locale.JAPAN),
        LanguageItem(TranslateLanguage.KOREAN, "Tiếng Hàn", "한국어", Locale.KOREA),
        LanguageItem(TranslateLanguage.CHINESE, "Tiếng Trung", "中文", Locale.SIMPLIFIED_CHINESE),
        LanguageItem(TranslateLanguage.FRENCH, "Tiếng Pháp", "Français", Locale.FRANCE),
        LanguageItem(TranslateLanguage.GERMAN, "Tiếng Đức", "Deutsch", Locale.GERMANY),
        LanguageItem(TranslateLanguage.SPANISH, "Tiếng Tây Ban Nha", "Español", Locale("es", "ES")),
        LanguageItem(TranslateLanguage.RUSSIAN, "Tiếng Nga", "Русский", Locale("ru", "RU")),
        LanguageItem(TranslateLanguage.THAI, "Tiếng Thái", "ไทย", Locale("th", "TH")),
        LanguageItem(TranslateLanguage.INDONESIAN, "Tiếng Indonesia", "Bahasa Indonesia", Locale("id", "ID")),
        LanguageItem(TranslateLanguage.ITALIAN, "Tiếng Ý", "Italiano", Locale.ITALY),
        LanguageItem(TranslateLanguage.PORTUGUESE, "Tiếng Bồ Đào Nha", "Português", Locale("pt", "PT")),
        LanguageItem(TranslateLanguage.ARABIC, "Tiếng Ả Rập", "العربية", Locale("ar", "SA")),
        LanguageItem(TranslateLanguage.HINDI, "Tiếng Hindi", "हिन्दी", Locale("hi", "IN")),
        LanguageItem(TranslateLanguage.DUTCH, "Tiếng Hà Lan", "Nederlands", Locale("nl", "NL")),
        LanguageItem(TranslateLanguage.POLISH, "Tiếng Ba Lan", "Polski", Locale("pl", "PL")),
        LanguageItem(TranslateLanguage.TURKISH, "Tiếng Thổ Nhĩ Kỳ", "Türkçe", Locale("tr", "TR")),
        LanguageItem(TranslateLanguage.MALAY, "Tiếng Mã Lai", "Bahasa Melayu", Locale("ms", "MY")),
        LanguageItem(TranslateLanguage.TAGALOG, "Tiếng Philippines", "Tagalog", Locale("tl", "PH"))
    )

    fun findByCode(code: String): LanguageItem? {
        if (code == AUTO_DETECT_CODE) return autoDetectItem
        return all.find { it.code == code }
    }
}
