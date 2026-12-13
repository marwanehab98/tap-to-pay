package com.wallet.shortcut.ui

import android.content.Context
import android.graphics.Typeface
import androidx.annotation.FontRes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.AndroidFont
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontLoadingStrategy
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.wallet.shortcut.R

/*
 * Google Sans Flex, bundled because the app is offline and most phones don't ship it. Both files are cut down
 * to the weight axis (400-700): "text" is drawn for small sizes, "headline" for large ones with rounded ends.
 */
private val TextFontFamily = bundledFamily(R.font.google_sans_flex_text)
private val HeadlineFontFamily = bundledFamily(R.font.google_sans_flex_headline)

private fun bundledFamily(@FontRes resId: Int) = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { BundledFont(resId, it) }
)

/**
 * One weight of a bundled variable font. Unlike Compose's own resource fonts, the typeface also carries the weight
 * over to the system fonts used for characters it lacks, so Arabic headings stay bold.
 */
private data class BundledFont(@param:FontRes val resId: Int, override val weight: FontWeight) :
    AndroidFont(FontLoadingStrategy.Blocking, BundledFontLoader, FontVariation.Settings()) {
    override val style: FontStyle get() = FontStyle.Normal
}

private object BundledFontLoader : AndroidFont.TypefaceLoader {
    override fun loadBlocking(context: Context, font: AndroidFont): Typeface? {
        val bundled = font as? BundledFont ?: return null
        val weight = bundled.weight.weight
        val file = android.graphics.fonts.Font.Builder(context.resources, bundled.resId)
            .setWeight(weight)
            .setFontVariationSettings("'wght' $weight")
            .build()
        return Typeface.CustomFallbackBuilder(android.graphics.fonts.FontFamily.Builder(file).build())
            .setStyle(android.graphics.fonts.FontStyle(weight, android.graphics.fonts.FontStyle.FONT_SLANT_UPRIGHT))
            .setSystemFallback("sans-serif")
            .build()
    }

    override suspend fun awaitLoad(context: Context, font: AndroidFont): Typeface? = loadBlocking(context, font)
}

private fun TextStyle.asHeadline() = copy(fontFamily = HeadlineFontFamily)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal val WalletTypography = Typography(TextFontFamily).run {
    copy(
        displayLarge = displayLarge.asHeadline(),
        displayMedium = displayMedium.asHeadline(),
        displaySmall = displaySmall.asHeadline(),
        headlineLarge = headlineLarge.asHeadline(),
        headlineMedium = headlineMedium.asHeadline(),
        headlineSmall = headlineSmall.asHeadline(),
        displayLargeEmphasized = displayLargeEmphasized.asHeadline(),
        displayMediumEmphasized = displayMediumEmphasized.asHeadline(),
        displaySmallEmphasized = displaySmallEmphasized.asHeadline(),
        headlineLargeEmphasized = headlineLargeEmphasized.asHeadline(),
        headlineMediumEmphasized = headlineMediumEmphasized.asHeadline(),
        headlineSmallEmphasized = headlineSmallEmphasized.asHeadline()
    )
}
