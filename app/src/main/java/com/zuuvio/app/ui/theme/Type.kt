package com.zuuvio.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.zuuvio.app.R
import com.zuuvio.app.model.AppFont

val JetBrainsSansFamily = FontFamily(
    Font(R.font.jetbrains_sans_regular, weight = FontWeight.Normal),
    Font(R.font.jetbrains_sans_semibold, weight = FontWeight.Medium),
    Font(R.font.jetbrains_sans_semibold, weight = FontWeight.SemiBold),
    Font(R.font.jetbrains_sans_bold, weight = FontWeight.Bold),
    Font(R.font.jetbrains_sans_bold, weight = FontWeight.ExtraBold)
)

val GoogleSansFlexFamily = FontFamily(
    Font(R.font.google_sans_flex_rounded_regular, weight = FontWeight.Light),
    Font(R.font.google_sans_flex_rounded_medium, weight = FontWeight.Normal),
    Font(R.font.google_sans_flex_rounded_semibold, weight = FontWeight.Medium),
    Font(R.font.google_sans_flex_rounded_bold, weight = FontWeight.SemiBold),
    Font(R.font.google_sans_flex_rounded_extrabold, weight = FontWeight.Bold),
    Font(R.font.google_sans_flex_rounded_extrabold, weight = FontWeight.ExtraBold)
)

val PlusJakartaFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, weight = FontWeight.Light),
    Font(R.font.plus_jakarta_sans_medium, weight = FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_semibold, weight = FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_bold, weight = FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_extrabold, weight = FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, weight = FontWeight.ExtraBold)
)

fun fontFamilyFor(appFont: AppFont): FontFamily = when (appFont) {
    AppFont.JETBRAINS_SANS -> JetBrainsSansFamily
    AppFont.GOOGLE_SANS_FLEX -> GoogleSansFlexFamily
    AppFont.PLUS_JAKARTA -> PlusJakartaFamily
    AppFont.SYSTEM -> FontFamily.Default
}

fun reikaiTypography(appFont: AppFont = AppFont.JETBRAINS_SANS): Typography {
    val f = fontFamilyFor(appFont)
    return Typography(
        displayLarge = TextStyle(fontFamily = f, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 40.sp, letterSpacing = (-1.0).sp),
        headlineLarge = TextStyle(fontFamily = f, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.6).sp),
        headlineMedium = TextStyle(fontFamily = f, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.3).sp),
        headlineSmall = TextStyle(fontFamily = f, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
        titleLarge = TextStyle(fontFamily = f, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp),
        titleMedium = TextStyle(fontFamily = f, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
        titleSmall = TextStyle(fontFamily = f, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
        bodyLarge = TextStyle(fontFamily = f, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
        bodyMedium = TextStyle(fontFamily = f, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = f, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
        labelLarge = TextStyle(fontFamily = f, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 17.sp),
        labelMedium = TextStyle(fontFamily = f, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 15.sp),
        labelSmall = TextStyle(fontFamily = f, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 14.sp)
    )
}

val NuvioTypography = reikaiTypography(AppFont.JETBRAINS_SANS)
