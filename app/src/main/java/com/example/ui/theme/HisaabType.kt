package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.i18n.AppLanguage

val DisplayFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans)
)

val BodyFontFamily = FontFamily(
    Font(R.font.inter)
)

val UrduFontFamily = FontFamily(
    Font(R.font.noto_naskh_arabic)
)

private const val TNUM = "tnum"               // tabular figures so amounts align cleanly

val HisaabTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 52.sp,
        letterSpacing = (-0.025).em,
        fontFeatureSettings = TNUM
    ),
    displayMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.015).em,
        fontFeatureSettings = TNUM
    ),
    headlineLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.01).em
    ),
    headlineMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.01).em
    ),
    headlineSmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.01).em
    ),
    titleMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.005.em,
        fontFeatureSettings = TNUM
    ),
    titleSmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = TNUM
    ),
    bodyLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.01.em
    ),
    labelMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.02.em
    ),
    labelSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.03.em
    )
)

/** Amount styles — always tabular with Plus Jakarta Sans numerals. */
object AmountStyle {
    val hero = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 48.sp,
        letterSpacing = (-0.02).em,
        fontFeatureSettings = TNUM
    )
    val large = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontFeatureSettings = TNUM
    )
    val card = large
    val row = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = TNUM
    )
    val small = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = TNUM
    )
}

/** Returns Urdu-script typography with extra vertical breathing room when Urdu is active. */
fun typographyFor(language: AppLanguage): Typography {
    if (language != AppLanguage.URDU) return HisaabTypography
    return HisaabTypography.copy(
        displayLarge = HisaabTypography.displayLarge.copy(fontFamily = UrduFontFamily, lineHeight = 60.sp),
        displayMedium = HisaabTypography.displayMedium.copy(fontFamily = UrduFontFamily, lineHeight = 50.sp),
        headlineLarge = HisaabTypography.headlineLarge.copy(fontFamily = UrduFontFamily, lineHeight = 46.sp),
        headlineMedium = HisaabTypography.headlineMedium.copy(fontFamily = UrduFontFamily, lineHeight = 42.sp),
        headlineSmall = HisaabTypography.headlineSmall.copy(fontFamily = UrduFontFamily, lineHeight = 36.sp),
        titleLarge = HisaabTypography.titleLarge.copy(fontFamily = UrduFontFamily, lineHeight = 34.sp),
        titleMedium = HisaabTypography.titleMedium.copy(fontFamily = UrduFontFamily, lineHeight = 28.sp),
        titleSmall = HisaabTypography.titleSmall.copy(fontFamily = UrduFontFamily, lineHeight = 24.sp),
        bodyLarge = HisaabTypography.bodyLarge.copy(fontFamily = UrduFontFamily, lineHeight = 30.sp),
        bodyMedium = HisaabTypography.bodyMedium.copy(fontFamily = UrduFontFamily, lineHeight = 26.sp),
        bodySmall = HisaabTypography.bodySmall.copy(fontFamily = UrduFontFamily, lineHeight = 22.sp),
        labelLarge = HisaabTypography.labelLarge.copy(fontFamily = UrduFontFamily, lineHeight = 24.sp),
        labelMedium = HisaabTypography.labelMedium.copy(fontFamily = UrduFontFamily, lineHeight = 20.sp),
        labelSmall = HisaabTypography.labelSmall.copy(fontFamily = UrduFontFamily, lineHeight = 18.sp)
    )
}
