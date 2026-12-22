package de.politican.game.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import de.politican.game.R

/** Eigene Farbwelt: Aktentinte (Navy), kühles Papier und die Patina der Kupferdächer als einziger Akzent. */
class Farben(
    val papier: Color, val flaeche: Color, val flaeche2: Color, val tinte: Color, val tinte2: Color, val linie: Color, val akzent: Color, val akzentFlaeche: Color, val aufAkzent: Color,
    val gut: Color, val schlecht: Color, val warn: Color, val marine: Color, val aufMarine: Color, val dunkel: Boolean,
)
val Hell = Farben(Color(0xFFEEF1F5), Color(0xFFFFFFFF), Color(0xFFE3E8EF), Color(0xFF12203A), Color(0xFF505D75), Color(0xFFD2D9E3), Color(0xFF1A6B5A), Color(0xFFD9EAE5), Color.White, Color(0xFF1D7549), Color(0xFFB0332A), Color(0xFF8F5A06), Color(0xFF12203A), Color(0xFFF2F5FA), false)
val Dunkel = Farben(Color(0xFF0B1322), Color(0xFF131E33), Color(0xFF1D2B45), Color(0xFFE8EDF6), Color(0xFFA3B0C7), Color(0xFF2A3956), Color(0xFF63C6AC), Color(0xFF17382F), Color(0xFF06231C), Color(0xFF6CCB95), Color(0xFFF08A7F), Color(0xFFE2B15B), Color(0xFF1A2844), Color(0xFFE8EDF6), true)
val LocalFarben = staticCompositionLocalOf { Hell }
val LocalRuhig = staticCompositionLocalOf { false }
val f: Farben @Composable @ReadOnlyComposable get() = LocalFarben.current

val Serif = FontFamily(Font(R.font.newsreader_500, FontWeight.Medium), Font(R.font.newsreader_700, FontWeight.Bold))
val Sans = FontFamily(Font(R.font.schibsted_400, FontWeight.Normal), Font(R.font.schibsted_500, FontWeight.Medium), Font(R.font.schibsted_600, FontWeight.SemiBold), Font(R.font.schibsted_700, FontWeight.Bold))

object Schrift {
    val gross = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Medium, fontSize = 30.sp, lineHeight = 34.sp, letterSpacing = (-0.3).sp)
    val titel = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Medium, fontSize = 23.sp, lineHeight = 27.sp, letterSpacing = (-0.1).sp)
    val kopf = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp)
    val zeile = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp)
    val text = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp)
    val klein = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp)
    val marke = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 15.sp)
    val zahl = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 24.sp)
    val zahlKlein = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp)
    val lesen = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 26.sp)
}

@Composable
fun PoliticanThema(modus: String, textgroesse: Float, ruhig: Boolean, inhalt: @Composable () -> Unit) {
    val dunkel = when (modus) { "hell" -> false; "dunkel" -> true; else -> isSystemInDarkTheme() }
    val c = if (dunkel) Dunkel else Hell
    val schema = if (dunkel) darkColorScheme(primary = c.akzent, onPrimary = c.aufAkzent, background = c.papier, surface = c.flaeche, onSurface = c.tinte, onBackground = c.tinte, surfaceVariant = c.flaeche2, onSurfaceVariant = c.tinte2, outline = c.linie, error = c.schlecht)
    else lightColorScheme(primary = c.akzent, onPrimary = c.aufAkzent, background = c.papier, surface = c.flaeche, onSurface = c.tinte, onBackground = c.tinte, surfaceVariant = c.flaeche2, onSurfaceVariant = c.tinte2, outline = c.linie, error = c.schlecht)
    val d = LocalDensity.current
    CompositionLocalProvider(LocalFarben provides c, LocalRuhig provides ruhig, LocalDensity provides Density(d.density, (d.fontScale * textgroesse).coerceAtMost(1.9f))) { MaterialTheme(colorScheme = schema, content = inhalt) }
}
