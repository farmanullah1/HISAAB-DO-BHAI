package com.example.core.i18n

/**
 * Supported in-app display languages.
 *
 * - [ENGLISH]: Default LTR English
 * - [URDU]: Urdu script (`ur`) with full RTL layout mirroring
 * - [ROMAN_URDU]: Romanized Urdu (`ur-Latn`) with LTR layout
 */
enum class AppLanguage(
    val languageTag: String,
    val nativeLabel: String,
    val shortLabel: String,
    val isRtl: Boolean
) {
    ENGLISH(
        languageTag = "en",
        nativeLabel = "English",
        shortLabel = "EN",
        isRtl = false
    ),
    URDU(
        languageTag = "ur",
        nativeLabel = "اردو",
        shortLabel = "اردو",
        isRtl = true
    ),
    ROMAN_URDU(
        languageTag = "ur-Latn",
        nativeLabel = "Roman Urdu",
        shortLabel = "RU",
        isRtl = false
    );

    companion object {
        fun fromNameOrDefault(raw: String?): AppLanguage =
            entries.firstOrNull { it.name == raw || it.languageTag.equals(raw, ignoreCase = true) }
                ?: ENGLISH
    }
}
