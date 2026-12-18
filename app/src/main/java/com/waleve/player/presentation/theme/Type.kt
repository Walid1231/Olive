package com.waleve.player.presentation.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp
import com.waleve.player.R

val fontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

val fraunces = GoogleFont("Fraunces")
val manrope = GoogleFont("Manrope")

val FrauncesFamily = FontFamily(
    Font(googleFont = fraunces, fontProvider = fontProvider, weight = FontWeight.Normal),
    Font(googleFont = fraunces, fontProvider = fontProvider, weight = FontWeight.Medium),
    Font(googleFont = fraunces, fontProvider = fontProvider, weight = FontWeight.SemiBold),
    Font(googleFont = fraunces, fontProvider = fontProvider, weight = FontWeight.Bold),
)

/** Outfit — the app's font (downloaded once through Google Play services, then cached). */
val outfit = GoogleFont("Outfit")

/**
 * The app's font: Outfit, with Anek Bangla for Bangla letters (both bundled), on Android 10+.
 * Older phones use the downloaded Outfit and the phone's own Bangla font.
 */
val OutfitFamily: FontFamily get() = OliveFonts.family

/**
 * Builds one Typeface per weight: Latin letters come from Outfit, Bangla ones from Anek Bangla at the
 * same weight, anything else from the system. Call [init] once at app start.
 */
object OliveFonts {
    @Volatile private var bundled: FontFamily? = null

    val family: FontFamily get() = bundled ?: DownloadedOutfitFamily

    fun init(context: android.content.Context) {
        if (android.os.Build.VERSION.SDK_INT < 29 || bundled != null) return
        bundled = runCatching { build(context.applicationContext) }
            .onFailure { android.util.Log.w("OliveFonts", "bundled fonts unavailable", it) }
            .getOrNull()
    }

    @androidx.annotation.RequiresApi(29)
    @OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
    private fun build(context: android.content.Context): FontFamily {
        fun buffer(resId: Int): java.nio.ByteBuffer {
            val bytes = context.resources.openRawResource(resId).use { it.readBytes() }
            return java.nio.ByteBuffer.allocateDirect(bytes.size).order(java.nio.ByteOrder.nativeOrder()).apply { put(bytes); flip() }
        }
        // One font file, many weights (both fonts are variable fonts)
        fun family(buf: java.nio.ByteBuffer, weights: List<Int>, extraAxes: String): android.graphics.fonts.FontFamily {
            fun font(w: Int) = android.graphics.fonts.Font.Builder(buf)
                .setWeight(w).setSlant(android.graphics.fonts.FontStyle.FONT_SLANT_UPRIGHT)
                .setFontVariationSettings("'wght' $w$extraAxes").build()
            val b = android.graphics.fonts.FontFamily.Builder(font(weights.first()))
            weights.drop(1).forEach { b.addFont(font(it)) }
            return b.build()
        }
        val outfitBuf = buffer(R.font.outfit)
        val banglaBuf = buffer(R.font.anek_bangla)
        val weights = listOf(300, 400, 500, 600, 700, 800, 900)
        val latin = family(outfitBuf, weights, "")
        val bangla = family(banglaBuf, weights.filter { it <= 800 }, ", 'wdth' 100")
        val fonts = weights.map { w ->
            val tf = android.graphics.Typeface.CustomFallbackBuilder(latin)
                .addCustomFallback(bangla)
                .setStyle(android.graphics.fonts.FontStyle(w, android.graphics.fonts.FontStyle.FONT_SLANT_UPRIGHT))
                .setSystemFallback("sans-serif")
                .build()
            PreloadedFont(FontWeight(w), tf)
        }
        return FontFamily(fonts)
    }
}

/** A ready-made platform Typeface (with its own fallback chain) for one weight. */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private class PreloadedFont(
    override val weight: FontWeight,
    val typeface: android.graphics.Typeface,
) : androidx.compose.ui.text.font.AndroidFont(
    androidx.compose.ui.text.font.FontLoadingStrategy.Blocking,
    Loader,
    androidx.compose.ui.text.font.FontVariation.Settings(),
) {
    override val style: androidx.compose.ui.text.font.FontStyle = androidx.compose.ui.text.font.FontStyle.Normal

    private object Loader : androidx.compose.ui.text.font.AndroidFont.TypefaceLoader {
        override fun loadBlocking(context: android.content.Context, font: androidx.compose.ui.text.font.AndroidFont) =
            (font as PreloadedFont).typeface
        override suspend fun awaitLoad(context: android.content.Context, font: androidx.compose.ui.text.font.AndroidFont) =
            (font as PreloadedFont).typeface
    }
}

private val DownloadedOutfitFamily = FontFamily(
    Font(googleFont = outfit, fontProvider = fontProvider, weight = FontWeight.Light),
    Font(googleFont = outfit, fontProvider = fontProvider, weight = FontWeight.Normal),
    Font(googleFont = outfit, fontProvider = fontProvider, weight = FontWeight.Medium),
    Font(googleFont = outfit, fontProvider = fontProvider, weight = FontWeight.SemiBold),
    Font(googleFont = outfit, fontProvider = fontProvider, weight = FontWeight.Bold),
    Font(googleFont = outfit, fontProvider = fontProvider, weight = FontWeight.ExtraBold),
    Font(googleFont = outfit, fontProvider = fontProvider, weight = FontWeight.Black),
)

/** Kept for old references — now Outfit everywhere. */
val ManropeFamily: FontFamily get() = OutfitFamily

val WaLeveTypography = Typography(
    // Display — Fraunces serif for big hero text
    displayLarge = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        color = Cream,
    ),
    displayMedium = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        color = Cream,
    ),
    displaySmall = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        color = Cream,
    ),
    // Headlines — Fraunces for song titles / section headers
    headlineLarge = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        color = Cream,
    ),
    headlineMedium = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        color = Cream,
    ),
    headlineSmall = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        color = Cream,
    ),
    // Titles — Manrope for screen titles
    titleLarge = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        color = Cream,
    ),
    titleMedium = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        color = Cream,
    ),
    titleSmall = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = Cream,
    ),
    // Body — Manrope for all body/UI text
    bodyLarge = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        color = Cream,
    ),
    bodyMedium = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = Sage,
    ),
    bodySmall = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = SageMuted,
    ),
    // Labels — Manrope
    labelLarge = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = Cream,
    ),
    labelMedium = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = Sage,
    ),
    labelSmall = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.SemiBold,   // small text over glass: never thin
        fontSize = 11.sp,
        lineHeight = 15.sp,
        color = SageMuted,
    ),
)
