package de.politican.sim

import org.junit.Assert.*
import org.junit.Test

class ArbeitsplatzTest {
    private fun frisch(s: Spielstand) { s.ich.energie = 100; s.ich.belegt = 0; s.ich.krankBis = 0; s.ich.konto = 5000.0; s.ich.urlaubBis = 0 }

    @Test fun `Aufgaben entstehen nach Rolle, kosten Zeit und verfallen mit Folgen`() {
        val g = Neu.spiel(3, modus = Modus.SANDBOX, startamt = "MDB", ds = 202612); val s = g.s; val arten = HashSet<String>(); var erledigt = 0; var verpasst = false
        repeat(260) { frisch(s); s.entscheidungen.clear(); s.ich.buero.aufgaben.toList().forEach { a -> arten += a.art; assertTrue(a.frist >= s.tag); if (s.tag % 3 != 0) { val frei = Aktionen.frei(s); if (g.fuehreAus(Befehl.ErledigeAufgabe(a.id)).ok) { erledigt++; assertEquals(frei - 1, Aktionen.frei(s)) } } }; g.vorlauf() }
        assertTrue("$arten", arten.containsAll(setOf("anliegen", "fraktion", "wahlkreis"))); assertTrue(erledigt > 25); assertTrue(s.ich.buero.verankerung > 52)
        val b = s.ich.buero; b.aufgaben.clear(); b.aufgaben += Aufgabe("t", "anliegen", "Test", "Test", s.tag, s.tag, "WOHNEN"); val gl = s.ich.glaub; val v = b.verpasst; g.vorlauf(); g.vorlauf(); verpasst = b.verpasst > v; assertTrue(verpasst); assertTrue(s.ich.glaub < gl + 0.1)
        assertTrue("Aufgaben für Privatpersonen", Neu.spiel(4, null, "buerger").let { x -> repeat(60) { x.vorlauf() }; x.s.ich.buero.aufgaben.isEmpty() })
    }
    @Test fun `Delegieren braucht ein Team und bringt weniger, verschafft aber kein Amt`() {
        val g = Neu.spiel(3); val s = g.s; s.ich.buero.aufgaben += Aufgabe("t", "ortsarbeit", "Test", "Test", s.tag, s.tag + 9); assertFalse(g.fuehreAus(Befehl.DelegiereAufgabe("t")).ok)
        val h = Neu.spiel(3, modus = Modus.SANDBOX, startamt = "MDB"); Leben.stabEinstellen(h.s, 1); h.s.ich.buero.aufgaben.clear(); h.s.ich.buero.aufgaben += Aufgabe("t", "anliegen", "Test", "Test", h.s.tag, h.s.tag + 9, "WOHNEN"); h.s.ich.buero.aufgaben += Aufgabe("u", "wahlkreis", "Test", "Test", h.s.tag, h.s.tag + 9)
        val n = h.s.aemterVon(ICH).size; assertTrue(h.fuehreAus(Befehl.DelegiereAufgabe("t")).ok); assertFalse(h.fuehreAus(Befehl.DelegiereAufgabe("u")).ok); repeat(4) { h.vorlauf() }; assertEquals(1, h.s.ich.buero.delegiert); assertEquals(n, h.s.aemterVon(ICH).size)
    }
    @Test fun `Ausschuss und Aenderungsantrag folgen den Zustaendigkeiten`() {
        val g = Neu.spiel(6, modus = Modus.SANDBOX, startamt = "MDB", ds = 202612, attr = 48); val s = g.s; assertTrue(g.fuehreAus(Befehl.WaehleAusschuss("umwelt")).ok); assertFalse(g.fuehreAus(Befehl.WaehleAusschuss("inneres")).ok); assertFalse(Neu.spiel(6).fuehreAus(Befehl.WaehleAusschuss("umwelt")).ok)
        var ok = 0; var nein = 0; for (m in Inhalt.massnahmen.filter { Ebene.BUND in it.ebenen }.take(30)) { val v = Parlamente.einbringen(s, m.id, Ebene.BUND, "BT", 80, "", "", "cdu", regierung = true); frisch(s); assertFalse(g.fuehreAus(Befehl.Aenderungsantrag(v.id, true)).ok); v.stufe = VorlagenStufe.AUSSCHUSS; val r = g.fuehreAus(Befehl.Aenderungsantrag(v.id, false)); if (r.ok) { ok++; assertEquals(60, v.skala) } else { nein++; assertEquals(80, v.skala) }; frisch(s); assertFalse(g.fuehreAus(Befehl.Aenderungsantrag(v.id, false)).ok) }
        assertTrue("$ok/$nein", ok > 3 && nein > 1)
    }
    @Test fun `Parteitagsantrag wird geheim abgestimmt und veraendert nur bei Mehrheit das Programm`() {
        var an = 0; var ab = 0
        for (seed in 1L..14L) { val g = Neu.spiel(seed); val s = g.s; s.ich.ansehen = 20.0 + seed * 5; frisch(s); val p = s.meinePartei!!; p.naechsterParteitag = s.tag + 40; assertTrue(g.fuehreAus(Befehl.Parteitagsantrag(3, 1)).ok); frisch(s); assertFalse(g.fuehreAus(Befehl.Parteitagsantrag(4, 1)).ok); val vor = p.pos[3]; val ziel = p.naechsterParteitag; while (s.tag < ziel) g.vorlauf(); val c = s.chronik.first { it.titel.contains("Antrag zu") }; if (c.titel.startsWith("Beschlossen")) { an++; assertEquals(vor + 9, p.pos[3]) } else { ab++; assertTrue(kotlin.math.abs(p.pos[3] - vor) <= 3) }; assertNull(Arbeitsplatz.antragOffen(s)) }
        assertTrue("$an $ab", an > 0 && ab > 0)
    }
    @Test fun `Landeshaushalt haelt Kreditrahmen und braucht eine Mehrheit`() {
        val g = Neu.spiel(5, ds = 202612, ort = "NI-hannover"); val s = g.s; frisch(s); assertFalse(g.fuehreAus(Befehl.Landeshaushalt(mapOf("BILDUNG" to 1.05))).ok)
        s.aemter.removeAll { it.typ == AmtTyp.MP && it.ref == "NI" }; s.aemter += Amt(AmtTyp.MP, "NI", ICH, s.tag); val l = s.laender.getValue("NI")
        assertFalse(g.fuehreAus(Befehl.Landeshaushalt(Arbeitsplatz.LANDESETAT.keys.associateWith { 1.2 })).ok); assertFalse(g.fuehreAus(Befehl.Landeshaushalt(mapOf("BILDUNG" to 3.0))).ok); assertFalse(g.fuehreAus(Befehl.Landeshaushalt(mapOf("BILDUNG" to Double.NaN))).ok)
        val privat = s.ich.konto; val bund = s.wirtschaft.haushalt.summeAusgaben; val r = g.fuehreAus(Befehl.Landeshaushalt(mapOf("BILDUNG" to 1.15, "VERWALTUNG" to 0.85, "KLIMA" to 0.85))); assertTrue(r.text, r.ok); assertEquals(privat, s.ich.konto, 0.0); assertEquals(bund, s.wirtschaft.haushalt.summeAusgaben, 0.0); frisch(s); assertFalse(g.fuehreAus(Befehl.Landeshaushalt(mapOf("BILDUNG" to 1.0))).ok)
        val h = Neu.spiel(5, ds = 202612, ort = "NI-hannover"); repeat(700) { g.vorlauf(); h.vorlauf() }; val d = l.ind.getValue("BILDUNG") - s.wirtschaft.ind.getValue("BILDUNG") - (h.s.laender.getValue("NI").ind.getValue("BILDUNG") - h.s.wirtschaft.ind.getValue("BILDUNG")); assertTrue("Bildung wächst relativ: $d", d > 1)
    }
    @Test fun `Geltendes Recht laesst sich nicht wiederholt neu beschliessen`() {
        val g = Neu.spiel(8, modus = Modus.SANDBOX, startamt = "KANZLER"); val s = g.s; s.wirkungen += Gesetzeswirkung("infra_paket", 100, s.tag - 400, Ebene.BUND, s.parlamente.getValue("BT").land)
        val r = g.fuehreAus(Befehl.BringeEin("infra_paket", Ebene.BUND, 100)); assertFalse(r.ok); assertTrue(r.text, "gilt hier bereits" in r.text); assertTrue(g.fuehreAus(Befehl.BringeEin("infra_paket", Ebene.BUND, 60)).ok)
    }
    @Test fun `Kanzlerin mit Landesvorsitz wird nicht ungefragt Ministerpraesidentin`() {
        val s = Neu.spiel(9, "spd", ort = "HE-kassel", modus = Modus.SANDBOX, startamt = "KANZLER").s; s.aemter.removeAll { it.typ == AmtTyp.LANDESVORSITZ && it.ref == "spd:HE" || it.typ == AmtTyp.MP && it.ref == "HE" }; s.aemter += Amt(AmtTyp.LANDESVORSITZ, "spd:HE", ICH, s.tag)
        val b = Regierungsbildung("LT-HE", s.tag, "wahl", "spd", mutableListOf()); assertNotEquals(ICH, Regieren.kandidat(s, b)); s.aemter.removeAll { it.typ == AmtTyp.KANZLER }; assertEquals(ICH, Regieren.kandidat(s, b))
    }
    @Test fun `Freier Modus verteilt Punkte ohne Grenze und bleibt sonst gesperrt`() {
        val g = Neu.spiel(3); val s = g.s; assertFalse(g.fuehreAus(Befehl.SetzeFaehigkeiten(mapOf(0 to 100))).ok); assertTrue(g.fuehreAus(Befehl.FreierModus(true)).ok)
        assertTrue(g.fuehreAus(Befehl.SetzeFaehigkeiten(Attr.entries.associate { it.ordinal to 100 }, (0 until FELDER).associateWith { 100 })).ok); assertTrue(s.spieler.attr.all { it == 100 }); assertEquals(FELDER, s.ich.fachgebiete.count { it.value == 100 })
        assertFalse(g.fuehreAus(Befehl.SetzeFaehigkeiten(mapOf(0 to 101))).ok); repeat(60) { g.vorlauf() }; assertTrue(s.spieler.attr.all { it == 100 }); assertEquals(emptyList<String>(), Pruefung.maengel(s))
        val r = Speicher.lies(Speicher.schreibe(s)); assertTrue(r.freierModus); assertArrayEquals(s.spieler.attr, r.spieler.attr); g.fuehreAus(Befehl.FreierModus(false)); assertFalse(g.fuehreAus(Befehl.SetzeFaehigkeiten(mapOf(0 to 10))).ok); assertEquals(100, s.spieler.attr[0])
        fun neu(frei: Boolean) = NeuesSpiel(Szenario(), 1, "Mara", "Lindholm", tag(1990, 5, 4), Geschlecht.W, "HH-hamburgaltona", attr = IntArray(10) { 100 }, partei = "afd", frei = frei, wissen = IntArray(FELDER) { 80 })
        assertNotNull(neu(false).pruefe()); assertNull(neu(true).pruefe()); val n = Start.neu(neu(true)); assertTrue(n.freierModus && n.spieler.attr.all { it == 100 } && n.ich.fachgebiete[3] == 80)
    }
    /** Gleicher Spielstand, einmal mit und einmal ohne Wahlkampf. Derselbe Einsatz gibt jeder Partei denselben Schub. */
    @Test fun `Wahlkampf hebt die eigene Partei und fuer alle Parteien gleich`() {
        val schub = HashMap<String, Double>(); val bund = HashMap<String, Double>()
        for (partei in listOf("afd", "spd", "lin", "cdu", "gru")) { for (vorsitz in listOf(false, true)) { val n = if (vorsitz) 18 else 6; // Bundesweit ist der Schub kleiner, deshalb mehr Läufe gegen das Rauschen einzelner Wahlen.
             var mit = 0.0; var ohne = 0.0; var dyn = 0.0
            for (seed in 1L..n) { val g = if (vorsitz) Neu.spiel(seed, partei, "erfahren", ort = "NW-köln", ds = 2025, modus = Modus.SANDBOX, startamt = "PARTEIVORSITZ") else Neu.spiel(seed, partei, "erfahren", ort = "NW-köln", ds = 202612); val w = g.s.wahltermine.filter { !it.erledigt && (if (vorsitz) it.art == "BT" else it.ref == "LT-NW") }.minBy { it.tag }
                assertTrue(g.fuehreAus(Befehl.Kandidiere(w.id)).ok); while (g.s.kampagne == null) { g.s.entscheidungen.clear(); g.vorlauf() }; val roh = Speicher.schreibe(g.s)
                for (aktiv in listOf(true, false)) { val h = Spiel(Speicher.lies(roh)); if (aktiv) { h.fuehreAus(Befehl.KampagnenBudget(20000.0)); h.fuehreAus(Befehl.KampagnenThemen(listOf(0, 1, 2))) }; while (h.s.tag < w.tag) { h.s.entscheidungen.clear(); if (aktiv) for (a in listOf("debatte", "haustuer", "plakate", "kundgebung")) h.fuehreAus(Befehl.Tun(a)); if (h.s.tag == w.tag - 1) dyn += (if (aktiv) 1 else -1) * h.s.parteien.getValue(partei).let { if (vorsitz) it.dyn else it.dynLand["NW"] ?: 0.0 } / n; h.vorlauf() }; while (h.s.wahlen.none { it.tag == w.tag && it.parlament == w.ref.ifBlank { "BT" } }) { h.s.entscheidungen.clear(); h.vorlauf() }
                    val x = h.s.wahlen.first { it.tag == w.tag && it.parlament == w.ref.ifBlank { "BT" } }.prozent.getValue(partei) / n; if (aktiv) mit += x else ohne += x } }
            println("WAHLKAMPF $partei ${if (vorsitz) "Bund, Parteivorsitz" else "Landtag NRW, einfache Kandidatur"}: ${ohne.r1()} -> ${mit.r1()} %"); assertTrue("$partei $ohne $mit", mit > ohne * 1.04); (if (vorsitz) bund else schub)[partei] = dyn } }
        for (m in listOf(schub, bund)) assertTrue("$m", m.values.max() - m.values.min() < 0.12)
    }
    @Test fun `Bezirke in Hamburg und Berlin waehlen ihre Leitung nicht direkt`() {
        for ((ort, land) in listOf("HH-hamburgaltona" to "HH", "BE-berlinpankow" to "BE")) {
            val g = Neu.spiel(2, weg = "kommunal", ort = ort, ds = 202612); val s = g.s; assertTrue(s.wahltermine.none { it.art == "BM" }); assertTrue(s.wahltermine.any { it.art == "KO" }); assertNotNull(s.inhaber(AmtTyp.BUERGERMEISTER, ort))
            val pl = s.parlamente.getValue("KO-$ort"); val m = Wahlen.bezirksmehrheit(s, pl); assertTrue(m.isNotEmpty()); m.forEach { a -> m.forEach { b -> if (a != b) assertTrue(b !in s.parteien.getValue(a).ausschluss || a != m[0]) } }
            assertTrue(land, s.titel(s.inhaber(AmtTyp.BUERGERMEISTER, ort)!!.id).startsWith("Bezirks"))
        }
        val s = Neu.spiel(2, weg = "kommunal", ort = "NW-köln", ds = 202612).s; assertTrue(s.wahltermine.any { it.art == "BM" }); assertEquals("Torsten Burmester", s.inhaber(AmtTyp.BUERGERMEISTER, "NW-köln")!!.name)
        // Weg ins Bezirksamt über die Versammlung
        var geschafft = 0; for (seed in 1L..8L) { val g = Neu.spiel(seed, weg = "kommunal", ds = 202612); val t = g.s; t.ich.ansehen = 62.0; t.ich.netzwerk = 45.0; t.story.marken["bezirksamt:HH-hamburgaltona"] = t.tag; Wahlen.bezirkstag(t); val d = t.entscheidungen.firstOrNull { it.art == "bezirksamt" } ?: continue; g.fuehreAus(Befehl.Entscheide(d.id, 0)); if (t.hat(AmtTyp.BUERGERMEISTER)) geschafft++; assertEquals(1, t.aemter.count { it.typ == AmtTyp.BUERGERMEISTER && it.ref == "HH-hamburgaltona" }) }; assertTrue("$geschafft", geschafft >= 2)
    }
    @Test fun `Alte Direktwahltermine fuer Bezirke werden sauber ersetzt`() { val g = Neu.spiel(2, weg = "kommunal"); val s = g.s; val w = Wahltermin("w_alt", "BM", "HH-hamburgaltona", s.tag + 60, "Bezirksamtsleitung", s.tag + 20); s.wahltermine += w; assertNotNull(Wahlen.kannKandidieren(s, w)); repeat(95) { g.vorlauf() }; assertTrue(w.erledigt); assertEquals(1, s.aemter.count { it.typ == AmtTyp.BUERGERMEISTER && it.ref == "HH-hamburgaltona" }); assertTrue(s.wahlen.none { it.parlament.startsWith("BM-HH") }); assertEquals(emptyList<String>(), Pruefung.maengel(s)) }
}
