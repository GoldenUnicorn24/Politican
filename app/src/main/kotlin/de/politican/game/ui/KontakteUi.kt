package de.politican.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.politican.game.*
import de.politican.game.design.*
import de.politican.sim.*

@Composable
fun ChatSeite(ui: Ui, id: String) { val s = ui.s; val p = s.personen[id]; if (p == null) { Seite(ui.m, "Chat") { item { Leer(Sym.Kontakte, "Kontakt nicht mehr vorhanden", "Diese Person ist aus deinem Umfeld verschwunden.") } }; return }
    val t = s.threads[id]; var text by rememberSaveable { mutableStateOf("") }; val ls = rememberLazyListState(); LaunchedEffect(t?.nachrichten?.size, ui.m.tippt) { if ((t?.ungelesen ?: 0) > 0) ui.tu(Befehl.Gelesen(id), still = true); if (!t?.nachrichten.isNullOrEmpty()) ls.scrollToItem(0) }
    val tippt = ui.m.tippt?.takeIf { it.person == id }; val alle = t?.nachrichten.orEmpty(); val n = if (tippt != null && tippt.nr > 0) alle.filter { it.nr != tippt.nr } else alle; var mehr by remember { mutableStateOf(false) }; var wahl by remember { mutableStateOf<Netzwerk.Kontaktart?>(null) }
    LaunchedEffect(id) { if (!p.real) ui.m.ki.waermeVor(ui.m.optionen) }
    fun senden(x: String, absicht: String? = null, ton: String = "sachlich") { if (x.isBlank() || ui.m.tippt != null) return; ui.m.schreibe(id, x.trim(), absicht, ton); text = "" }
    Column(Modifier.fillMaxSize().background(f.papier)) {
        Row(Modifier.fillMaxWidth().background(f.flaeche).statusBarsPadding().padding(4.dp), verticalAlignment = Alignment.CenterVertically) { SymbolKnopf(Sym.PfeilLinks, "Zurück") { ui.m.zurueck() }; Row(Modifier.weight(1f).clip(RundKlein).clickable { ui.zu(Ziel.PersonZ(id)) }.padding(4.dp), verticalAlignment = Alignment.CenterVertically) { Portraet(p, 42.dp, s.tag, farbe = s.parteien[p.partei]?.farbe); Spacer(Modifier.width(11.dp)); Column { T(if (p.real && Netzwerk.stufe(p) == 0) "Büro ${p.name}" else p.name, Schrift.zeile, zeilen = 1); T("${Netzwerk.stand(s, p)} · ${if (tippt != null) "schreibt …" else Netzwerk.verfuegbar(s, p).text}", Schrift.marke, f.tinte2, zeilen = 1) } }; SymbolKnopf(Sym.Archiv, if (t?.archiviert == true) "Aus dem Archiv holen" else "Archivieren") { ui.tu(Befehl.Archiviere(id, t?.archiviert != true)) } }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), ls, PaddingValues(14.dp), reverseLayout = true) {
            if (tippt != null) item("tippt") { Box(Modifier.padding(vertical = 3.dp).clip(RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp)).background(f.flaeche).padding(horizontal = 13.dp, vertical = 9.dp).semantics { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite }) { T("${p.vor} schreibt …", farbe = f.tinte2) } }
            if (tippt != null && tippt.gesagt.isNotEmpty()) item("gesagt") { Box(Modifier.fillMaxWidth().padding(vertical = 3.dp), Alignment.CenterEnd) { Box(Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)).background(f.akzent).padding(horizontal = 13.dp, vertical = 9.dp)) { T(tippt.gesagt, farbe = f.aufAkzent) } } }
            items(n.size) { r -> val x = n[n.size - 1 - r]; val vor = n.getOrNull(n.size - 2 - r); Column(Modifier.fillMaxWidth()) { if (vor == null || vor.tag != x.tag) T(if (x.tag == s.tag) "Heute" else x.tag.mitWochentag(), Schrift.marke, f.tinte2, Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 6.dp), mitte = true); if (x.hinweis) T(x.text, Schrift.klein, f.tinte2, Modifier.fillMaxWidth().padding(6.dp), mitte = true) else Box(Modifier.fillMaxWidth().padding(vertical = 3.dp), if (x.ich) Alignment.CenterEnd else Alignment.CenterStart) { Box(Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(16.dp, 16.dp, if (x.ich) 4.dp else 16.dp, if (x.ich) 16.dp else 4.dp)).background(if (x.ich) f.akzent else f.flaeche).padding(horizontal = 13.dp, vertical = 9.dp).semantics(mergeDescendants = true) {}) { T(x.text, farbe = if (x.ich) f.aufAkzent else f.tinte) } } } }
            if (p.real) item { Hinweis("Simulierter Austausch. ${p.name} hat nichts davon gesagt, geschrieben oder gebilligt.", modifier = Modifier.padding(bottom = 8.dp)) } else if (n.isEmpty()) item { T("Schreib einfach los oder wähle eine Antwort. Alles bleibt auf deinem Gerät.", Schrift.klein, f.tinte2, Modifier.fillMaxWidth().padding(20.dp), mitte = true) }
        }
        Column(Modifier.fillMaxWidth().background(f.flaeche).navigationBarsPadding().imePadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
            val op = t?.optionen?.ifEmpty { null } ?: Kontakte.standardoptionen(s, p); Chips(Modifier.padding(bottom = 8.dp)) { for (o in op.take(5)) Chip(o.text, false) { senden(o.text, o.absicht, o.ton) } }
            Row(verticalAlignment = Alignment.CenterVertically) { SymbolKnopf(Sym.Privat, "Gemeinsam etwas tun", farbe = f.akzent) { mehr = true }; Eingabe(text, { text = it }, "", Modifier.weight(1f), "Nachricht schreiben", max = 400, onFertig = { senden(text) }); SymbolKnopf(Sym.Senden, "Senden", farbe = if (text.isBlank() || ui.m.tippt != null) f.tinte2 else f.akzent) { senden(text) } }
        }
    }
    if (mehr) { val ps = s.ich.partnerschaft?.takeIf { it.person == id }; Blatt({ mehr = false }, "Mit ${Netzwerk.wer(p)}") {
        val l = Netzwerk.ARTEN.filter { it.id != "anfrage" && (p.kreis == Kreis.POLITIK || it.persoenlich || it.wer.isNotEmpty() || it.id in setOf("rat", "aussprache")) && Netzwerk.hindernis(s, p, it) == null }
        if (l.isEmpty() && ps == null) T(if (p.beziehung?.streit != null) "Klärt zuerst euren Streit." else "Heute ist nichts mehr möglich. Morgen sieht es anders aus.", farbe = f.tinte2)
        if (ps != null && Leben.partnerZeit(s, 1) != null) { Block { Leben.PARTNERAKTIONEN.filter { (!it.nurPaar || ps.stufe in Leben.PAARSTUFEN) && ps.naehe >= it.abNaehe && it.kosten <= s.ich.konto && Leben.partnerZeit(s, it.slots) != null }.take(7).forEachIndexed { i, a -> if (i > 0) Linie(); Zeile(a.titel, wert = if (a.kosten > 0) "${a.kosten.toInt()} €" else null, pfeil = true) { mehr = false; ui.tu(Befehl.MitPartner(a.id)) } } }; Spacer(Modifier.height(10.dp)) }
        if (l.isNotEmpty()) Block { l.forEachIndexed { i, a -> if (i > 0) Linie(50.dp); Zeile(a.titel, a.text, vorn = { Icon(kontaktSymbol(a), f.akzent) }, pfeil = true) { mehr = false; wahl = a } } }
        Spacer(Modifier.height(10.dp)); Knopf("Profil öffnen", Modifier.fillMaxWidth(), "ruhig") { mehr = false; ui.zu(Ziel.PersonZ(id)) } } }
    wahl?.let { a -> KontaktBlatt(ui, p, a) { wahl = null } }
}

