package de.politican.sim

import org.junit.Assert.*
import org.junit.Test

/** Kennenlernen und Freundschaft: gleiche Regeln für alle Lager, echte Spielschritte statt gesetzter Werte. */
class NetzwerkTest {
    private fun spiel(ds: Int, partei: String, seed: Long, ort: String = "HH-hamburgaltona", modus: Modus = Modus.HISTORISCH, bekannte: List<String> = emptyList()) =
        Spiel(Start.neu(NeuesSpiel(Szenario(modus, Daten.lage(ds).stichtag, ds), seed, "Alex", "Muster", tag(1985, 5, 4), Geschlecht.W, ort, partei = partei, startweg = "mitarbeit", bekannte = bekannte)))
    private fun person(s: Spielstand, nach: String, vor: String = "") = s.personen.values.first { it.nach == nach && it.real && it.vor.startsWith(vor) }

    /** Spielt Tage, nutzt jede sinnvolle Kontaktmöglichkeit und nimmt Termine wahr. Gibt die Dauer bis zur Freundschaft zurück. */
    private fun freunde(g: Spiel, id: String, max: Int): Int? {
        val s = g.s; val von = s.tag
        repeat(max) {
            val p = s.personen[id] ?: return null
            if (Netzwerk.stufe(p) == Netzwerk.FREUND) return s.tag - von
            s.ich.krankBis = 0
            s.termine.filter { it.tag == s.tag && it.status == "offen" && id in it.personen }.forEach { g.fuehreAus(Befehl.TerminAntwort(it.id, true)) }
            s.entscheidungen.filter { it.art == "einladung" }.forEach { g.fuehreAus(Befehl.Entscheide(it.id, 0)) }
            for (a in Netzwerk.ARTEN.asReversed()) if (a.id != "widerspruch" && Netzwerk.hindernis(s, p, a) == null) { g.fuehreAus(Befehl.Kontakt(id, a.id)); break }
            if (s.tag % 9 == 0) g.fuehreAus(Befehl.Tun("empfang"))
            s.entscheidungen.filter { it.wichtig }.forEach { g.fuehreAus(Befehl.Entscheide(it.id, it.vorgabe)) }
            s.ich.stress = s.ich.stress.coerceAtMost(40); g.tagBeenden()
        }
        return if (Netzwerk.stufe(s.personen.getValue(id)) == Netzwerk.FREUND) s.tag - von else null
    }

    @Test fun `Freundschaft ist mit Figuren aller Lager erspielbar und braucht Zeit`() {
        val faelle = listOf(Triple("Siegmund", "spd", 202612), Triple("Weidel", "gru", 202612), Triple("Merz", "lin", 202612), Triple("Klingbeil", "cdu", 202612), Triple("Söder", "spd", 202612), Triple("Reichinnek", "fdp", 202612), Triple("Brantner", "afd", 202612), Triple("Kubicki", "gru", 202612), Triple("Wagenknecht", "cdu", 2025), Triple("Habeck", "afd", 2024), Triple("Lindner", "lin", 2024), Triple("Chrupalla", "spd", 2025))
        for ((n, pa, ds) in faelle) {
            val tage = (1L..3L).map { seed -> val g = spiel(ds, pa, seed); val t = freunde(g, person(g.s, n).id, 2600); assertEquals(emptyList<String>(), Pruefung.maengel(g.s)); t }
            println("NETZ $n ($pa, $ds): $tage")
            assertTrue("$n $tage", tage.count { it != null } >= 2); assertTrue("$n zu schnell $tage", tage.filterNotNull().all { it >= 210 })
        }
    }

    @Test fun `Siegmund und Weidel vollstaendiger Pfad mit Speichern, Parteiwechsel, Absage, Zeitsprung und Amtswechsel`() {
        for ((n, pa) in listOf("Siegmund" to "cdu", "Weidel" to "afd")) {
            val g = (1L..6L).firstNotNullOf { seed -> spiel(202612, pa, seed).takeIf { freunde(it, person(it.s, n).id, 2600) != null } }
            var s = g.s; val id = person(s, n).id; var p = s.personen.getValue(id); var b = p.beziehung!!
            assertTrue(b.gemeinsam.size >= 3 && b.persoenlich >= 4 && b.verlauf.isNotEmpty()); assertTrue(s.chronik.any { it.titel == "Freundschaft mit ${p.name}" })
            // Kein Vorteil: Ämter der Spielfigur sind durch die Freundschaft nicht entstanden.
            assertTrue(s.aemterVon(ICH).none { it.typ.rang >= 48 })
            val k = Speicher.lies(Speicher.schreibe(s)); assertEquals(Netzwerk.FREUND, Netzwerk.stufe(k.personen.getValue(id))); assertEquals(b.verlauf.map { it.text }, k.personen.getValue(id).beziehung!!.verlauf.map { it.text })
            val h = Spiel(k); s = k; p = s.personen.getValue(id); b = p.beziehung!!; val vorher = b.vertrauen
            assertTrue(h.fuehreAus(Befehl.Austreten).ok); assertTrue(h.fuehreAus(Befehl.Beitreten(if (pa == "cdu") "spd" else "gru")).ok); assertEquals(Netzwerk.FREUND, b.stufe); if (p.partei == pa) assertTrue(b.vertrauen < vorher)
            // Absage einer Einladung kostet kaum etwas.
            val absagen = b.absagen; s.termine.removeAll { id in it.personen }; val e = Entscheidung(s.neu("d"), "einladung", "x", "x", listOf(Option("Zusagen"), Option("Absagen")), s.tag + 5, false, ref = "$id|kaffee", person = id, vorgabe = 1, seit = s.tag); s.entscheidungen += e; assertTrue(h.fuehreAus(Befehl.Entscheide(e.id, 1)).ok); assertEquals(absagen + 1, b.absagen); assertEquals(Netzwerk.FREUND, b.stufe)
            // Amtsverlust: Person, Kontakt und Verlauf bleiben.
            Kontakte.zurueckziehen(s, p); assertFalse(p.aktiv); assertTrue(s.aemterVon(id).isEmpty())
            repeat(60) { h.vorlauf() }; assertNotNull(s.personen[id]); assertEquals("Nicht mehr im Amt, hat mehr Zeit", Netzwerk.verfuegbar(s, s.personen.getValue(id)).text)
            s.ich.energie = 90; s.ich.belegt = 0; s.ich.krankBis = 0; assertNull(Netzwerk.hindernis(s, p, Netzwerk.NACH_ID.getValue("spaziergang")))
            // Langer Zeitsprung ohne Pflege: Die Freundschaft kühlt ab, verschwindet aber nicht.
            repeat(365 * 8) { h.vorlauf() }; val q = s.personen.getValue(id); assertTrue(Netzwerk.stufe(q) in Netzwerk.BERUFLICH..Netzwerk.VERTRAUT); assertEquals(emptyList<String>(), Pruefung.maengel(s))
        }
    }

    @Test fun `Zugang haengt nicht davon ab, welche Partei es ist`() {
        val g = spiel(202612, "spd", 3); val s = g.s; s.spieler.partei = null
        val a = s.personen.values.filter { it.real && it.partei != null && it.land != s.spieler.land && s.aemter.any { x -> x.typ == AmtTyp.PARTEIVORSITZ && x.person == it.id } && s.hauptamt(it.id)!!.typ == AmtTyp.PARTEIVORSITZ && Netzwerk.verfuegbar(s, it).faktor > 0.8 }
        assertTrue(a.map { it.partei }.toSet().size >= 3); assertEquals(1, a.map { Netzwerk.chance(Netzwerk.zugang(s, it)) }.toSet().size)
        // Harmonie ist über alle Parteien gleich verteilt.
        val m = (1L..60L).flatMap { seed -> a.map { p -> p.partei!! to 45 + ((seed * 31 + p.id.hashCode()) * 0x9E3779B97F4A7C15uL.toLong() ushr 40).mod(46L).toInt() } }.groupBy({ it.first }, { it.second }).mapValues { it.value.average() }
        assertTrue("$m", m.values.max() - m.values.min() < 9)
    }

    @Test fun `Am ersten Tag antwortet nicht jeder und Absagen sind begruendet`() {
        val r = (1L..60L).map { seed -> val g = spiel(202612, "spd", seed); g.fuehreAus(Befehl.Kontakt(person(g.s, "Weidel").id, "anfrage")) }
        assertTrue(r.count { it.ok } in 1..25); assertTrue(r.filter { !it.ok }.all { it.text.length > 25 && it.faktoren.isNotEmpty() })
        val g = spiel(202612, "spd", 1); val id = person(g.s, "Weidel").id; g.fuehreAus(Befehl.Kontakt(id, "anfrage")); assertFalse(g.fuehreAus(Befehl.Kontakt(id, "anfrage")).ok); assertFalse(g.fuehreAus(Befehl.Kontakt(id, "essen")).ok)
    }

    @Test fun `Reale Personen sprechen nie in direkter Rede und werden nie Partner`() {
        val g = spiel(202612, "cdu", 2); val s = g.s; val p = person(s, "Merz"); freunde(g, p.id, 900)
        for (t in listOf("Hallo", "Was denkst du über Steuern?", "Ich liebe dich", "Du bist unfähig", "Danke!", "Treffen wir uns?")) g.fuehreAus(Befehl.Schreibe(p.id, t))
        s.threads.getValue(p.id).nachrichten.filter { !it.ich }.forEach { assertTrue(it.text, it.hinweis); assertFalse(it.text, it.text.contains(Regex("\\b(ich|mein|mir|mich)\\b", RegexOption.IGNORE_CASE))); assertFalse(it.text.contains("„${p.name}")) }
        assertTrue(s.ich.partnerschaft?.person != p.id)
    }

    @Test fun `Suche findet Personen nach Name, Partei, Land und Funktion auch im Katalog`() {
        val g = spiel(202612, "spd", 4); val s = g.s
        assertEquals("Siegmund", Netzwerk.suche(s, "siegmund").first().person!!.nach); assertTrue(Netzwerk.suche(s, "bundeskanzler").any { it.name == "Friedrich Merz" })
        assertEquals(16, Netzwerk.suche(s, gruppe = "land", max = 400).filter { s.aemterVon(it.id).any { a -> a.typ == AmtTyp.MP } }.size)
        val alle = Netzwerk.suche(s, "Bundestag", gruppe = "bt", max = 900); assertTrue("${alle.size}", alle.size >= 600)
        val k = alle.first { it.person == null }; val n = s.personen.size; assertTrue(g.fuehreAus(Befehl.Favorit(k.id, true)).ok); assertEquals(n + 1, s.personen.size); assertTrue(s.hat(AmtTyp.MDB, "BT", k.id)); assertTrue(Netzwerk.wichtigste(s).any { it.id == k.id })
        assertTrue(Netzwerk.suche(s, land = "HH", partei = "gru").all { it.land == "HH" && it.partei == "gru" }); assertTrue(Katalog.laufbahn(s, person(s, "Klingbeil").id).size >= 3)
        // Laufbahnen verraten in einem früheren Szenario nichts Späteres.
        val f = spiel(2024, "spd", 4).s; assertTrue(Katalog.laufbahn(f, person(f, "Klingbeil").id).none { it.von > tag(2024, 1, 1) || it.bis > tag(2024, 1, 1) })
    }

    @Test fun `Startbekanntschaften nur in der Sandbox`() {
        val a = spiel(202612, "spd", 4, modus = Modus.SANDBOX, bekannte = listOf("r_siegmund", "r_weidel")).s; assertEquals(2, a.personen.values.count { it.beziehung?.startbekannt == true })
        assertEquals(0, spiel(202612, "spd", 4, bekannte = listOf("r_siegmund")).s.personen.values.count { it.beziehung?.startbekannt == true })
    }

    @Test fun `Termine mit Kontakten belegen keinen Zeitraum doppelt`() {
        val g = spiel(202612, "spd", 5, modus = Modus.SANDBOX, bekannte = listOf("r_siegmund", "r_weidel", "r_merz", "r_klingbeil")); val s = g.s
        repeat(200) { s.ich.energie = 90; s.ich.konto = 5000.0; for (p in Netzwerk.wichtigste(s)) for (a in Netzwerk.ARTEN) if (a.treffen) g.fuehreAus(Befehl.Kontakt(p.id, a.id)); s.termine.firstOrNull { it.status == "offen" && it.art == "kontakt" && it.wieOft == 0 }?.let { g.fuehreAus(Befehl.TerminVerschieben(it.id)) }
            val d = s.termine.filter { it.status == "offen" && it.art == "kontakt" }.groupBy { it.tag to it.zeit }.filter { it.value.size > 1 }; assertTrue("$d", d.isEmpty()); g.vorlauf() }
    }
}
