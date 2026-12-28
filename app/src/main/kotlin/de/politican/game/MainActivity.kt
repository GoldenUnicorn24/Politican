package de.politican.game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.politican.game.design.*
import de.politican.game.ui.*
import de.politican.sim.kurz
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    val modell: Modell by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); enableEdgeToEdge()
        setContent { val o = modell.optionen; PoliticanThema(o.modus, o.text, o.ruhig) {
            val d = f.dunkel; LaunchedEffect(d) { val st = if (d) SystemBarStyle.dark(Color.Transparent.toArgb()) else SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb()); enableEdgeToEdge(st, st) }
            BackHandler(modell.stapel.size > 1 || modell.stapel.lastOrNull() is Ziel.Haupt || modell.fortschritt != null) { modell.zurueck() }
            Wurzel(modell) } }
    }
    override fun onStop() { super.onStop(); modell.speichern(); modell.ki.pause() }
    override fun onStart() { super.onStart(); modell.ki.zurueck() }
}

@Composable
fun Wurzel(m: Modell) {
    val halter = rememberSaveableStateHolder(); val z = m.stapel.lastOrNull() ?: Ziel.Start; val rev = m.rev; val fo = m.fortschritt
    Box(Modifier.fillMaxSize().background(f.papier)) {
        if (fo != null) Zeitraffer(m, fo) else Box(Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.TopCenter)) {
            val ruhig = LocalRuhig.current
            AnimatedContent(z, transitionSpec = { if (ruhig) EnterTransition.None togetherWith ExitTransition.None else fadeIn(tween(160)) togetherWith fadeOut(tween(90)) }, label = "", contentKey = { it.key }) { ziel -> halter.SaveableStateProvider(ziel.key) { val g = m.spiel; if (g == null || ziel is Ziel.Start || ziel is Ziel.Neu || ziel is Ziel.Staende || ziel is Ziel.Optionen || ziel is Ziel.Ki || ziel is Ziel.Quellen || ziel is Ziel.Glossar || ziel is Ziel.Datenstand) Vorspann(m, ziel) else key(ziel.key) { Bildschirm(Ui(m, g.s, rev), ziel) } } }
        }
        m.laedt?.let { Box(Modifier.fillMaxSize().background(f.papier.copy(alpha = 0.94f)).clickable(enabled = false) {}, Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { T(it, Schrift.titel); Spacer(Modifier.height(16.dp)); LinearProgressIndicator(Modifier.width(180.dp), color = f.akzent, trackColor = f.flaeche2) } } }
        m.meldung?.let { Rueckmeldung(m, it, Modifier.align(Alignment.BottomCenter)) }
        m.bericht?.let { b -> val g = m.spiel; if (g != null) Berichtsblatt(Ui(m, g.s, rev), b) }
    }
}

@Composable
private fun Zeitraffer(m: Modell, p: Fortschritt) = Column(Modifier.fillMaxSize().safeDrawingPadding().padding(28.dp), Arrangement.Center, Alignment.CenterHorizontally) {
    T(p.datum, Schrift.gross, mitte = true); Spacer(Modifier.height(18.dp)); LinearProgressIndicator({ p.getan / p.gesamt.toFloat() }, Modifier.fillMaxWidth().height(6.dp).clip(CircleShape), color = f.akzent, trackColor = f.flaeche2, drawStopIndicator = {}); Spacer(Modifier.height(18.dp))
    Box(Modifier.heightIn(min = 60.dp)) { T(p.schlagzeile, Schrift.lesen, f.tinte2, mitte = true) }; Spacer(Modifier.height(24.dp)); Knopf("Anhalten", art = "ruhig", symbol = Sym.Pause) { m.anhalten() }
}

@Composable
private fun Rueckmeldung(m: Modell, n: Meldung, mod: Modifier) {
    var warum by remember(n.nr) { mutableStateOf(false) }
    LaunchedEffect(n.nr, warum) { if (!warum) { delay(if (n.text.length > 90) 6500 else 4200); m.meldungWeg() } }
    Row(mod.navigationBarsPadding().imePadding().padding(horizontal = 14.dp).padding(bottom = 84.dp).widthIn(max = 560.dp).fillMaxWidth().clip(Rund).background(f.marine).clickable { if (n.faktoren.isEmpty()) m.meldungWeg() else warum = true }.padding(14.dp).semantics { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) {
        Icon(if (n.ok) Sym.KreisHaken else Sym.Hand, if (n.ok) Color(0xFF7FD6B8) else Color(0xFFF2C06B), 22.dp); Spacer(Modifier.width(11.dp)); T(n.text, Schrift.zeile, f.aufMarine, Modifier.weight(1f)); if (n.faktoren.isNotEmpty()) T("Warum?", Schrift.zeile, Color(0xFF7FD6B8))
    }
    if (warum) Blatt({ warum = false; m.meldungWeg() }, "So kam es dazu") { T(n.text, farbe = f.tinte2); Spacer(Modifier.height(8.dp)); Faktorenliste(n.faktoren) }
}

@Composable
private fun Berichtsblatt(ui: Ui, b: de.politican.sim.Vorlauf) = Blatt({ ui.m.bericht = null }, "${ui.s.tag.kurz()}") {
    T((if (b.tage == 1) "Ein Tag ist vergangen." else "${b.tage} Tage sind vergangen.") + if (b.grund.isNotEmpty()) " ${b.grund}" else "", farbe = f.tinte2); Spacer(Modifier.height(10.dp))
    if (b.ereignisse.isNotEmpty()) Block { b.ereignisse.takeLast(14).asReversed().forEachIndexed { i, c -> if (i > 0) Linie(); Zeile(c.titel, listOf(c.tag.kurz(), c.text).filter { it.isNotBlank() }.joinToString(" · "), zeilen = 3) } }
    Spacer(Modifier.height(14.dp)); if (ui.s.entscheidungen.any { it.wichtig }) Knopf("Zu den offenen Entscheidungen", Modifier.fillMaxWidth()) { ui.m.bericht = null; ui.zu(Ziel.Entscheidungen) } else Knopf("Weiter", Modifier.fillMaxWidth()) { ui.m.bericht = null }
}
