package de.politican.game.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import de.politican.game.*
import de.politican.game.design.*

/** Einrichtung des Sprachmodells: laden im Browser, Datei auswählen, prüfen, testen. Die App selbst geht nie ins Netz. */
@Composable
fun KiSeite(m: Modell) { val o = m.optionen; val ki = m.ki; val c = LocalContext.current; val stand = ki.stand; val aktiv = remember(stand, o) { ki.sorte(o) }; var weg by remember { mutableStateOf<KiSorte?>(null) }
    val datei = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) ki.uebernimm(u) { k, t -> if (k != null) m.setze(m.optionen.copy(ki = true, kiModell = k.id)); m.melde(t, k != null) } }
    Seite(m, "Sprachmodell", "Freiere Antworten, ganz auf deinem Gerät") {
        if (!ki.passt()) { item { Hinweis("Das Sprachmodell braucht ein Gerät mit 64-Bit-ARM-Prozessor. Die Gespräche des Spiels funktionieren auch ohne.") }; return@Seite }
        item { Block { if (aktiv != null) { Schalter("Antworten vom Sprachmodell", o.ki, if (ki.laeuftMit.isBlank()) aktiv.titel else "${aktiv.titel}, läuft auf dem ${ki.laeuftMit}") { m.setze(o.copy(ki = it)) }; Linie(); Schalter("Grafikchip benutzen", o.kiGpu, "Meist deutlich schneller. Bei Problemen ausschalten.") { m.setze(o.copy(kiGpu = it)); ki.neuStarten() } } else Zeile("Noch nicht eingerichtet", "Das Spiel antwortet mit seinen eigenen Texten. Das bleibt auch so, wenn du nichts tust.", vorn = { Icon(Sym.Kontakte, f.tinte2) }, zeilen = 4) }; if (ki.fehler.isNotBlank()) { Spacer(Modifier.height(8.dp)); Hinweis("Zuletzt nicht möglich: ${ki.fehler}. Solange springt der Text des Spiels ein."); Spacer(Modifier.height(8.dp)); Knopf("Neu starten", Modifier.fillMaxWidth(), "ruhig") { ki.neuStarten() } } }
        item { val k = ki.kopie; if (k != null) { Abschnitt("Datei wird übernommen und geprüft"); Block(innen = 16.dp) { LinearProgressIndicator({ k }, Modifier.fillMaxWidth(), color = f.akzent, trackColor = f.linie); T("${(k * 100).toInt()} %. Bitte die App geöffnet lassen.", Schrift.klein, f.tinte2, Modifier.padding(top = 8.dp)); Spacer(Modifier.height(10.dp)); Knopf("Abbrechen", Modifier.fillMaxWidth(), "ruhig") { ki.abbrechen() } } } }
        if (ki.kopie == null) item { Abschnitt("In zwei Schritten einrichten"); Block(innen = 16.dp) {
            T("1. Modell laden", Schrift.zeile); T("Der Knopf öffnet deinen Browser. Dort lädst du die Datei einmal herunter, am besten im WLAN. Politican selbst hat keinen Internetzugang.", Schrift.klein, f.tinte2, Modifier.padding(top = 3.dp))
            for (k in KI_SORTEN) { Spacer(Modifier.height(12.dp)); T("${k.titel} · ${k.gb}", Schrift.zeile); T(k.text + if (ki.ram() < k.ram) " Dein Gerät hat dafür wahrscheinlich zu wenig Speicher." else "", Schrift.klein, f.tinte2); Spacer(Modifier.height(6.dp)); if (ki.da(k)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { Knopf(if (aktiv?.id == k.id) "Wird benutzt" else "Benutzen", Modifier.weight(1f), "ruhig", aktiv = aktiv?.id != k.id) { m.setze(o.copy(ki = true, kiModell = k.id)); ki.neuStarten() }; Knopf("Löschen", Modifier.weight(1f), "gefahr") { weg = k } } else Knopf("Im Browser laden", Modifier.fillMaxWidth(), if (k.id == "gross") "voll" else "ruhig") { m.systemauswahl { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(k.url))) } } }
            Spacer(Modifier.height(18.dp)); T("2. Datei auswählen", Schrift.zeile); T("Sie liegt meist unter „Downloads“ und endet auf .litertlm. Die App prüft Größe und Prüfsumme und legt eine eigene Kopie an.", Schrift.klein, f.tinte2, Modifier.padding(top = 3.dp)); Spacer(Modifier.height(8.dp)); Knopf("Heruntergeladene Datei wählen", Modifier.fillMaxWidth()) { m.systemauswahl { datei.launch(arrayOf("*/*")) } } } }
        if (aktiv != null) item { Abschnitt("Selbsttest"); Block(innen = 16.dp) { val t = ki.test; T("Zehn feste Nachrichten. Du siehst, was das Modell schreibt und wie oft die Prüfung eingreift.", Schrift.klein, f.tinte2)
            if (t != null) { Spacer(Modifier.height(8.dp)); T("${t.bestanden} von ${if (t.fertig) t.gesamt else t.proben.size} bestanden" + (if (t.zweiter > 0) ", davon ${t.zweiter} im zweiten Anlauf" else "") + ", im Schnitt ${"%.1f".format(java.util.Locale.GERMAN, t.sekunden)} Sekunden.", Schrift.zeile); for ((x, y, ok) in t.proben) { T("„$x“", Schrift.klein, f.tinte2, Modifier.padding(top = 10.dp)); T(y, Schrift.klein); if (!ok) T("Nicht bestanden, hier steht der Text des Spiels.", Schrift.marke, f.warn) } }
            Spacer(Modifier.height(12.dp)); Knopf(if (t != null && !t.fertig) "Läuft …" else "Testen", Modifier.fillMaxWidth(), "ruhig", aktiv = t == null || t.fertig) { ki.teste(o.copy(ki = true)) } } }
        item { Abschnitt("Gut zu wissen"); Block(innen = 16.dp) { for (x in listOf("Das Spiel entscheidet, was passiert. Zusagen, Termine und Folgen stehen fest, bevor das Modell schreibt.", "Jede Antwort wird geprüft. Was nicht passt, wird verworfen, und der Text des Spiels erscheint.", "Nichts verlässt dein Gerät, und es gibt kein Tageslimit.", "Reale Personen spricht das Modell nie.", "Sprachmodelle machen Fehler. Nimm Aussagen der Figuren nicht als Rat für dein echtes Leben.")) T(x, Schrift.klein, f.tinte2, Modifier.padding(vertical = 4.dp)) } }
    }
    weg?.let { k -> Bestaetigung("${k.titel} löschen", "Die Datei wird aus der App entfernt und gibt ${k.gb} frei. Zum Wiederverwenden musst du sie neu laden.", "Löschen", { weg = null }) { ki.loesche(k); weg = null } }
}
