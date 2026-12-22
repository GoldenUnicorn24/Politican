package de.politican.game.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import de.politican.game.*
import de.politican.game.design.*
import de.politican.sim.*

@Composable fun ArtikelZeile(ui: Ui, a: Artikel) = Zeile(a.titel, "${a.rubrik} · ${a.medium} · ${a.tag.kurz()}", vorn = { AssetBild("img/${a.bild.ifBlank { "zeitung" }}.webp", Modifier.size(64.dp, 50.dp).clip(RundKlein)) }, zeilen = 3) { ui.zu(Ziel.ArtikelZ(a.id)) }

@Composable
fun MedienSeite(ui: Ui) { val s = ui.s; var r by rememberSaveable { mutableStateOf("Wichtig") }; var tab by rememberSaveable { mutableIntStateOf(0) }
    Seite(ui.m, "Nachrichten") {
        item { Segmente(listOf("Berichte", "Stimmen"), tab) { tab = it } }
        if (tab == 0) { item { ChipReihe(Modifier.padding(vertical = 10.dp)) { for (x in listOf("Wichtig", "Bund", landname(s.spieler.land), "Kommune", "Wirtschaft", "Welt", "Partei", "Alle")) Chip(x, r == x) { r = x } } }
            val l = s.news.filter { a -> when (r) { "Alle" -> true; "Wichtig" -> a.prio >= 3; "Welt" -> a.rubrik in setOf("Welt", "Europa", "Sicherheit"); else -> a.rubrik == r } }.take(80)
            if (l.isEmpty()) item { Leer(Sym.Zeitung, "Hier ist es gerade ruhig", "Wähle eine andere Rubrik oder lass Zeit vergehen.") }
            l.firstOrNull()?.let { a -> item(a.id) { Kopfbild(a.bild.ifBlank { "zeitung" }, a.titel, "${a.rubrik} · ${a.medium} · ${a.tag.kurz()}", Modifier.clickable { ui.zu(Ziel.ArtikelZ(a.id)) }, 200.dp); Spacer(Modifier.height(10.dp)) } }
            items((l.size - 1).coerceAtLeast(0), { l[it + 1].id }) { i -> ArtikelZeile(ui, l[i + 1]); Linie(0.dp) } }
        else { item { T("Fiktive Reaktionen aus dem Netz. Reichweite und Beiträge sind simuliert.", Schrift.klein, f.tinte2, Modifier.padding(vertical = 10.dp)) }; val st = stimmen(s); items(st.size) { i -> val (n, t, g) = st[i]; Block(Modifier.padding(bottom = 8.dp), 14.dp) { T(n, Schrift.zeile); T(t, modifier = Modifier.padding(top = 4.dp)); T(g, Schrift.marke, f.tinte2, Modifier.padding(top = 6.dp)) } } }
    }
}

/** Kommentare entstehen aus aktuellen Meldungen und Personen, die die Spielfigur kennt. */
private fun stimmen(s: Spielstand): List<Triple<String, String, String>> { val ps = s.personen.values.filter { !it.real && it.beziehung != null && it.id != ICH }.ifEmpty { return emptyList() }; val a = s.news.filter { it.prio >= 2 }.take(24); return a.mapIndexed { i, x -> val p = ps[(x.id.hashCode() + i).mod(ps.size)]; val v = when ((x.titel.hashCode() + p.id.hashCode()).mod(8)) { 0 -> "„${x.titel}“ – und was heißt das jetzt für uns in ${s.gemeinden[s.ich.gemeinde]?.name}?"; 1 -> "Endlich passiert mal was. Mal sehen, ob es hält."; 2 -> "Wer soll das eigentlich bezahlen?"; 3 -> "Ich hätte gern mehr Hintergründe und weniger Aufregung."; 4 -> "Darüber diskutieren wir seit Jahren am Küchentisch."; 5 -> "Ehrliche Frage: Hat das jemand zu Ende gedacht?"; 6 -> "Gute Nachricht. Davon dürfte es mehr geben."; else -> "Zu „${x.rubrik}“ habe ich eine Meinung, aber die passt in keinen Beitrag." }; Triple(p.name, v, "zu: ${x.titel} · ${((x.prio * 37 + p.bekannt * 9 + i * 3) % 900 + 12).punkt()} Reaktionen") } }

@Composable
fun ArtikelSeite(ui: Ui, id: String) { val a = ui.s.news.firstOrNull { it.id == id }; if (a == null) { Seite(ui.m, "Artikel") { item { Leer(Sym.Zeitung, "Archiviert", "Dieser Artikel ist nicht mehr verfügbar.") } }; return }; LaunchedEffect(id) { if (!a.gelesen) ui.tu(Befehl.ArtikelGelesen(id), still = true) }
    val red = Medien.REDAKTIONEN.firstOrNull { it.name == a.medium }
    Seite(ui.m, a.medium, a.tag.text()) { item { AssetBild("img/${a.bild.ifBlank { "zeitung" }}.webp", Modifier.fillMaxWidth().height(208.dp).clip(Rund)); T("Symbolbild · Bildnachweis unter „Quellen und Lizenzen“", Schrift.marke, f.tinte2, Modifier.padding(top = 5.dp)); Spacer(Modifier.height(14.dp)); T(a.rubrik, Schrift.zeile, f.akzent); T(a.titel, Schrift.gross); Spacer(Modifier.height(12.dp)); T(a.text, Schrift.lesen) }
        if (a.meinungen.isNotEmpty()) item { Abschnitt("So kommentieren andere"); Block { a.meinungen.forEachIndexed { i, (m, t) -> if (i > 0) Linie(); Zeile(m, t, zeilen = 4) } } }
        if (red != null) item { Spacer(Modifier.height(18.dp)); Hinweis("${red.name}: ${red.profil}. Glaubwürdigkeit ${red.glaub} von 100. Fiktive Redaktion, fiktiver Bericht.") } }
}
