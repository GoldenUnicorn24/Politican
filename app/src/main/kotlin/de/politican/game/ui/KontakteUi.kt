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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.politican.game.*
import de.politican.game.design.*
import de.politican.sim.*

@Composable
fun KontakteTab(ui: Ui) { val s = ui.s; var q by rememberSaveable { mutableStateOf("") }; var k by rememberSaveable { mutableStateOf("Nachrichten") }; var sort by rememberSaveable { mutableIntStateOf(0) }
    val th = s.threads.values.filter { (it.archiviert) == (k == "Archiv") && it.nachrichten.isNotEmpty() && s.personen[it.person] != null }.sortedWith(compareByDescending<Thread> { it.ungelesen > 0 }.thenByDescending { it.nachrichten.last().tag })
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp)) {
        item { Eingabe(q, { q = it }, "", hinweis = "Name, Amt oder Partei suchen"); ChipReihe(Modifier.padding(vertical = 10.dp)) { for (x in listOf("Nachrichten") + Kreis.entries.map { it.titel } + listOf("Bekannte Köpfe", "Archiv")) Chip(x, k == x && q.isBlank()) { k = x; q = "" } } }
        if (q.isBlank() && k in setOf("Nachrichten", "Archiv")) {
            if (th.isEmpty()) item { Leer(Sym.Kontakte, if (k == "Archiv") "Archiv ist leer" else "Noch keine Nachrichten", "Schreibe jemanden aus deinem Umfeld an.", "Freunde ansehen") { k = Kreis.PRIVAT.titel } }
            else item { Block { th.forEachIndexed { i, t -> if (i > 0) Linie(74.dp); val p = s.personen.getValue(t.person); val n = t.nachrichten.last(); PersonZeile(ui, p, (if (n.ich) "Du: " else "") + n.text.replace("\n", " ").let { if (it.length > 84) it.take(82).trimEnd() + " …" else it }, hinten = { Column(horizontalAlignment = Alignment.End) { T(if (n.tag == s.tag) "heute" else n.tag.kurz().dropLast(4), Schrift.marke, f.tinte2); if (t.ungelesen > 0) Box(Modifier.padding(top = 4.dp).clip(RoundedCornerShape(10.dp)).background(f.akzent).padding(horizontal = 7.dp, vertical = 1.dp)) { T("${t.ungelesen}", Schrift.marke, f.aufAkzent) } } }) { ui.zu(Ziel.Chat(p.id)) } } } }
        } else {
            val l = s.personen.values.filter { it.id != ICH && (it.aktiv || s.threads[it.id] != null) }.filter { p -> if (q.isNotBlank()) p.name.contains(q, true) || s.titel(p.id).contains(q, true) || s.parteien[p.partei]?.kurz?.contains(q, true) == true else if (k == "Bekannte Köpfe") (s.hauptamt(p.id)?.typ?.rang ?: 0) >= 70 else p.beziehung != null && p.kreis.titel == k && !p.real }.sortedWith(when (sort) { 1 -> compareBy { it.nach }; 2 -> compareByDescending { it.zuletzt }; 3 -> compareByDescending { s.hauptamt(it.id)?.typ?.rang ?: 0 }; else -> compareByDescending<Person> { it.beziehung?.gesamt ?: -1 }.thenByDescending { s.hauptamt(it.id)?.typ?.rang ?: 0 }.thenBy { it.nach } })
            item { Row(Modifier.fillMaxWidth().clip(RundKlein).clickable { sort = (sort + 1) % 4 }.padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Sym.Filter, f.akzent, 16.dp); Spacer(Modifier.width(8.dp)); T("Sortiert nach ${listOf("Verhältnis", "Name", "letztem Kontakt", "Amt")[sort]}", Schrift.klein, f.akzent) } }
            if (l.isEmpty()) item { Leer(Sym.PersonKreis, "Niemand gefunden", if (q.isBlank()) "Neue Kontakte entstehen bei Terminen, im Beruf und beim Ausgehen." else "Prüfe die Schreibweise.") }
            items(l.size.coerceAtMost(120), { l[it].id }) { i -> PersonZeile(ui, l[i], s.titel(l[i].id) + (l[i].beziehung?.let { " · Verhältnis ${it.gesamt}" } ?: "")); Linie(74.dp) }
        }
    }
}

@Composable
fun ChatSeite(ui: Ui, id: String) { val s = ui.s; val p = s.personen[id]; if (p == null) { Seite(ui.m, "Chat") { item { Leer(Sym.Kontakte, "Kontakt nicht mehr vorhanden", "Diese Person ist aus deinem Umfeld verschwunden.") } }; return }
    val t = s.threads[id]; val n = t?.nachrichten.orEmpty(); var text by rememberSaveable { mutableStateOf("") }; val ls = rememberLazyListState(); LaunchedEffect(n.size) { if ((t?.ungelesen ?: 0) > 0) ui.tu(Befehl.Gelesen(id), still = true); if (n.isNotEmpty()) ls.scrollToItem(0) }
    fun senden(x: String, absicht: String? = null, ton: String = "sachlich") { if (x.isBlank()) return; ui.tu(Befehl.Schreibe(id, x.trim(), absicht, ton)); text = "" }
    Column(Modifier.fillMaxSize().background(f.papier)) {
        Row(Modifier.fillMaxWidth().background(f.flaeche).statusBarsPadding().padding(4.dp), verticalAlignment = Alignment.CenterVertically) { SymbolKnopf(Sym.PfeilLinks, "Zurück") { ui.m.zurueck() }; Row(Modifier.weight(1f).clip(RundKlein).clickable { ui.zu(Ziel.PersonZ(id)) }.padding(4.dp), verticalAlignment = Alignment.CenterVertically) { Portraet(p, 42.dp, s.tag, farbe = s.parteien[p.partei]?.farbe); Spacer(Modifier.width(11.dp)); Column { T(if (p.real) "Büro ${p.name}" else p.name, Schrift.zeile, zeilen = 1); T(s.titel(id), Schrift.marke, f.tinte2, zeilen = 1) } }; SymbolKnopf(Sym.Archiv, if (t?.archiviert == true) "Aus dem Archiv holen" else "Archivieren") { ui.tu(Befehl.Archiviere(id, t?.archiviert != true)) } }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), ls, PaddingValues(14.dp), reverseLayout = true) {
            items(n.size) { r -> val x = n[n.size - 1 - r]; val vor = n.getOrNull(n.size - 2 - r); Column(Modifier.fillMaxWidth()) { if (vor == null || vor.tag != x.tag) T(if (x.tag == s.tag) "Heute" else x.tag.mitWochentag(), Schrift.marke, f.tinte2, Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 6.dp), mitte = true); if (x.hinweis) T(x.text, Schrift.klein, f.tinte2, Modifier.fillMaxWidth().padding(6.dp), mitte = true) else Box(Modifier.fillMaxWidth().padding(vertical = 3.dp), if (x.ich) Alignment.CenterEnd else Alignment.CenterStart) { Box(Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(16.dp, 16.dp, if (x.ich) 4.dp else 16.dp, if (x.ich) 16.dp else 4.dp)).background(if (x.ich) f.akzent else f.flaeche).padding(horizontal = 13.dp, vertical = 9.dp).semantics(mergeDescendants = true) {}) { T(x.text, farbe = if (x.ich) f.aufAkzent else f.tinte) } } } }
            if (p.real) item { Hinweis("Hier antwortet ein fiktives Büro. ${p.name} hat nichts davon gesagt oder gebilligt.", modifier = Modifier.padding(bottom = 8.dp)) } else if (n.isEmpty()) item { T("Schreib einfach los oder wähle eine Antwort. Freie Texte wertet das Spiel offline nach Stichworten aus.", Schrift.klein, f.tinte2, Modifier.fillMaxWidth().padding(20.dp), mitte = true) }
        }
        Column(Modifier.fillMaxWidth().background(f.flaeche).navigationBarsPadding().imePadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
            val op = t?.optionen?.ifEmpty { null } ?: Kontakte.standardoptionen(s, p); Chips(Modifier.padding(bottom = 8.dp)) { for (o in op.take(4)) Chip(o.text, false) { senden(o.text, o.absicht, o.ton) } }
            Row(verticalAlignment = Alignment.CenterVertically) { Eingabe(text, { text = it }, "", Modifier.weight(1f), "Nachricht schreiben", max = 400, onFertig = { senden(text) }); SymbolKnopf(Sym.Senden, "Senden", farbe = if (text.isBlank()) f.tinte2 else f.akzent) { senden(text) } }
        }
    }
}

@Composable
fun PersonSeite(ui: Ui, id: String) { val s = ui.s; val p = s.personen[id]; if (p == null) { Seite(ui.m, "Person") { item { Leer(Sym.Person, "Nicht gefunden", "Diese Person ist nicht mehr Teil deiner Welt.") } }; return }; if (id == ICH) { LebenslaufSeite(ui); return }
    val foto = rememberBildwahl(ui.m) { ui.tu(Befehl.Foto(id, it), still = true) }; val b = p.beziehung; val pa = s.parteien[p.partei]
    Seite(ui.m, p.name, s.titel(id)) {
        item { Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) { Portraet(p, 128.dp, s.tag, farbe = pa?.farbe); Spacer(Modifier.height(10.dp)); T("${p.alter(s.tag)} Jahre · ${p.berufText}" + (if (pa != null) " · ${pa.kurz}" else ""), farbe = f.tinte2, mitte = true); if (p.woche.isNotBlank() && !p.real) T(p.woche, Schrift.klein, f.tinte2, Modifier.padding(top = 4.dp), mitte = true) }; Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { Knopf(if (p.real) "Anschreiben" else "Schreiben", Modifier.weight(1f), symbol = Sym.Kontakte) { ui.zu(Ziel.Chat(id)) }; Knopf(if (p.foto == null) "Bild wählen" else "Bild entfernen", Modifier.weight(1f), "ruhig", Sym.Bild) { if (p.foto == null) foto() else ui.tu(Befehl.Foto(id, null), still = true) } } }
        if (p.real) item { Spacer(Modifier.height(12.dp)); Hinweis("Reale Person mit ihrem öffentlichen Amt zum Startdatum. Alles Weitere in dieser Zeitlinie ist erfunden. Das Spiel zeigt statt eines Fotos ein neutrales Zeichen; ein eigenes Bild bleibt nur auf deinem Gerät.") }
        val am = s.aemterVon(id); if (am.isNotEmpty()) item { Abschnitt("Ämter"); Block { am.sortedByDescending { it.typ.rang }.forEachIndexed { i, a -> if (i > 0) Linie(); Zeile(s.amtstitel(a), if (p.real && a.seit <= s.szenario.start) "zum Spielstart im Amt" else "seit ${a.seit.text()}") } } }
        if (b != null) item { Abschnitt(if (p.real) "Arbeitsverhältnis" else "Verhältnis"); Block(innen = 14.dp) { if (!p.real) Messbalken("Sympathie", b.sympathie.toDouble()); Messbalken("Vertrauen", b.vertrauen.toDouble()); Messbalken("Respekt", b.respekt.toDouble()); if (!p.real) Messbalken("Loyalität", b.loyalitaet.toDouble()); if (b.rivalitaet > 12) Messbalken("Rivalität", b.rivalitaet.toDouble(), umgekehrt = true); Messbalken("Erreichbarkeit", Kontakte.erreichbarkeit(s, p).toDouble(), farbe = f.akzent) } }
        if (!p.real && (p.ziel.isNotBlank() || p.kreis == Kreis.POLITIK)) item { Abschnitt("Politische Einschätzung"); Block(innen = 14.dp) { if (p.ziel.isNotBlank()) T("Ziel: ${p.ziel}"); Messbalken("Übereinstimmung mit dir", Kontakte.uebereinstimmung(s, p).toDouble()); if (pa != null && pa.fluegel.isNotEmpty()) T("Strömung: ${pa.fluegel[p.fluegel.mod(pa.fluegel.size)]}", Schrift.klein, f.tinte2); val st = Attr.entries.sortedByDescending { p.attr[it.ordinal] }.take(3); T("Stärken: ${st.joinToString { it.titel }}", Schrift.klein, f.tinte2) } }
        if (p.gedaechtnis.isNotEmpty()) item { Abschnitt(if (p.real) "Bisherige Vorgänge" else "Woran sich ${p.vor} erinnert"); Block { p.gedaechtnis.take(10).forEachIndexed { i, e -> if (i > 0) Linie(50.dp); Zeile(e.text, e.tag.kurz(), zeilen = 3, vorn = { Icon(if (e.wert > 0) Sym.Hoch else if (e.wert < 0) Sym.Runter else Sym.Kreis, if (e.wert > 0) f.gut else if (e.wert < 0) f.schlecht else f.tinte2, 18.dp) }) } } }
        val netz = p.netz.mapNotNull { (k, v) -> s.personen[k]?.let { it to v } }.filter { !it.first.real }; if (netz.isNotEmpty() && !p.real) item { Abschnitt("Netzwerk"); Block { netz.sortedByDescending { it.second }.take(6).forEachIndexed { i, (x, v) -> if (i > 0) Linie(74.dp); PersonZeile(ui, x, if (v >= 60) "gutes Verhältnis" else if (v >= 35) "arbeiten zusammen" else "angespannt") } } }
    }
}
