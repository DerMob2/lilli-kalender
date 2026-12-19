package de.lilli.kalender.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import de.lilli.kalender.R

object Lilli {
    val Cream = Color(0xFFFFF9F4)
    val Card = Color(0xFFFFFFFF)
    val Ink = Color(0xFF4A4458)
    val Muted = Color(0xFF6E6680)
    val Line = Color(0xFFF2E9E2)
    val Border = Color(0xFFEADFD6)
    val Paper = Color(0xFFFFFDF2)
    val PaperLine = Color(0xFFEFE3C8)
    val Accent = Color(0xFF6F5BA8)
    val AccentTint = Color(0xFFEEE8FA)

    /** Markierungsfarben: Fläche + kräftiger Punkt. */
    data class Tone(val name: String, val fill: Color, val dot: Color)

    val tones = listOf(
        Tone("Rosa", Color(0xFFF9CFDD), Color(0xFFC4587A)),
        Tone("Pfirsich", Color(0xFFFFDCC4), Color(0xFFC9822B)),
        Tone("Butter", Color(0xFFFFF0B8), Color(0xFFB08A12)),
        Tone("Mint", Color(0xFFCBEFDC), Color(0xFF3E8A66)),
        Tone("Himmel", Color(0xFFCDE6F9), Color(0xFF3E79B0)),
        Tone("Lavendel", Color(0xFFE0D5F7), Color(0xFF7A66B8)),
        Tone("Salbei", Color(0xFFDDEBCB), Color(0xFF66803F)),
        Tone("Koralle", Color(0xFFFBCBC0), Color(0xFFC0604A)),
    )

    fun tone(i: Int) = tones[((i % tones.size) + tones.size) % tones.size]

    /** Stiftfarben. */
    val pens = listOf(
        Color(0xFF6F5BA8), Color(0xFFB4527A), Color(0xFF2F7D6B),
        Color(0xFF3B6FA0), Color(0xFFC9822B), Color(0xFF4A4458),
    )
}

@OptIn(ExperimentalTextApi::class)
private fun nunito(w: Int) = Font(R.font.nunito, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))

@OptIn(ExperimentalTextApi::class)
val Nunito = FontFamily(nunito(400), nunito(600), nunito(700), nunito(800))

@Composable
fun LilliTheme(content: @Composable () -> Unit) {
    val base = TextStyle(fontFamily = Nunito, color = Lilli.Ink)
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Lilli.Accent,
            onPrimary = Color.White,
            secondaryContainer = Lilli.AccentTint,
            background = Lilli.Cream,
            surface = Lilli.Card,
            onSurface = Lilli.Ink,
            onBackground = Lilli.Ink,
            outline = Lilli.Border,
        ),
        typography = Typography(
            headlineLarge = base.copy(fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 36.sp),
            titleLarge = base.copy(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold),
            titleMedium = base.copy(fontSize = 17.sp, fontWeight = FontWeight.ExtraBold),
            bodyLarge = base.copy(fontSize = 16.sp),
            bodyMedium = base.copy(fontSize = 14.sp),
            bodySmall = base.copy(fontSize = 12.sp, color = Lilli.Muted),
            labelLarge = base.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
            labelMedium = base.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
        ),
        content = content,
    )
}

val Stickers = listOf(
    "Gefühle" to listOf("😊", "🥰", "🤗", "😴", "🥳", "😅", "😌", "🥺"),
    "Alltag" to listOf("🛒", "🧺", "🧹", "🚌", "☕", "📞", "🚗", "📋"),
    "Essen" to listOf("🍎", "🥨", "🍰", "🍲", "🥕", "🍓", "🍪", "🥐"),
    "Natur" to listOf("🌸", "🌷", "🌈", "☀️", "🍀", "🌙", "⭐", "❄️"),
    "Tiere" to listOf("🐱", "🐶", "🐰", "🐥", "🦔", "🐝", "🦋", "🐞"),
    "Herz" to listOf("💗", "💜", "💛", "💚", "💙", "🧡", "✨", "🎀"),
    "Gesundheit" to listOf("💊", "🩺", "🩹", "🌡️", "🧴", "🦷", "👓", "🏥"),
)
