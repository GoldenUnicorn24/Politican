package de.politican.sim

import org.junit.Assert.*
import org.junit.Test

class RegelTest {
    // ---------------------------------------------------------------- Figur und Start
    @Test fun `Editor lehnt Minderjaehrige und leere Namen ab`() {
        fun n(vor: String = "A", geb: Tag = tag(1990, 1, 1), partner: PartnerEntwurf? = null) = NeuesSpiel(Szenario(), 1, vor, "B", geb, Geschlecht.D, "HH-hamburgaltona", startweg = "buerger", partner = partner)
        assertNull(n().pruefe()); assertNotNull(n(vor = " ").pruefe()); assertNotNull(n(geb = tag(2006, 1, 2)).pruefe()); assertNull(n(geb = tag(2006, 1, 1)).pruefe())
        val p = Neu.partner(); assertNotNull(n(partner = PartnerEntwurf("K", "L", tag(2006, 6, 1), Geschlecht.W, "", p.zuege, p.hobbys, p.werte, "beziehung")).pruefe())
    }
    @Test fun `Startdaten 2024 und 2025 sind datiert und vollstaendig`() {
        val a = Neu.spiel().s; val b = Neu.spiel(ds = 2025).s
        assertEquals("01.01.2024", a.tag.kurz()); assertFalse("BSW gründet sich erst am 08.01.2024", a.parteien.getValue("bsw").aktiv); assertTrue(b.parteien.getValue("bsw").aktiv)
        assertEquals("Christian Lindner", a.inhaber(AmtTyp.MINISTER, "finanzen")?.name); assertEquals("Jörg Kukies", b.inhaber(AmtTyp.MINISTER, "finanzen")?.name)
        assertEquals("Malu Dreyer", a.inhaber(AmtTyp.MP, "RP")?.name); assertEquals("Alexander Schweitzer", b.inhaber(AmtTyp.MP, "RP")?.name); assertEquals("Bodo Ramelow", a.inhaber(AmtTyp.MP, "TH")?.name); assertEquals("Mario Voigt", b.inhaber(AmtTyp.MP, "TH")?.name)
        assertEquals("736 Mandate, zwei davon laut Stammdaten am Neujahrstag unbesetzt", 734, a.parlamente.getValue("BT").gesamt); assertEquals(733, b.parlamente.getValue("BT").gesamt); assertEquals("23.02.2025", b.parlamente.getValue("BT").naechste.kurz())
        assertEquals("Rishi Sunak", a.welt.staaten.getValue("GBR").spitze); assertEquals("Keir Starmer", b.welt.staaten.getValue("GBR").spitze); assertFalse(a.welt.staaten.getValue("SWE").nato); assertTrue(b.welt.staaten.getValue("SWE").nato)
        assertEquals(16, a.regierungen.count { it.key != "BT" }); assertEquals(69, a.laender.values.sumOf { it.stimmen })
        assertTrue("Kein 2025er Ergebnis im Start 2024", a.wahlen.none { it.tag > a.tag }); assertTrue(a.personen.values.filter { it.real }.all { it.alter(a.tag) in 27..80 })
        assertEquals("BSW noch nicht Teil der Umfragen", 32.7, a.stand.getValue("BT").let { it.getValue("cdu") + it.getValue("csu") }, 0.4)
    }
    @Test fun `Freies Startjahr verschiebt Termine und Alter`() { val s = Neu.spiel(modus = Modus.SANDBOX, start = tag(2031, 1, 1)).s; assertEquals(2032, s.parlamente.getValue("BT").naechste.datum.year); assertEquals(6, s.parlamente.getValue("BT").naechste.wochentag); assertEquals(emptyList<String>(), Pruefung.maengel(s)) }
    @Test fun `Individueller Starttag laeuft die Welt vor`() { val s = Neu.spiel(modus = Modus.EIGENES, start = tag(2024, 7, 15)).s; assertEquals("15.07.2024", s.tag.kurz()); assertTrue(s.wahlen.any { it.parlament == "EP" && !it.real }); assertTrue(s.parteien.getValue("bsw").aktiv); assertEquals(emptyList<String>(), Pruefung.maengel(s)) }
    @Test fun `Fiktive Welt enthaelt keine realen Personen oder Parteien`() { val s = Neu.spiel(modus = Modus.FIKTIV, partei = "sda").s; assertTrue(s.personen.values.none { it.real }); assertTrue(s.parteien.keys.none { it in setOf("cdu", "spd", "gru", "afd", "fdp", "lin", "bsw") }); assertTrue(s.welt.staaten.values.all { it.spitze.isEmpty() }); val g = Spiel(s); repeat(500) { s.entscheidungen.clear(); g.tagBeenden() }; assertEquals(emptyList<String>(), Pruefung.maengel(s)) }

    // ---------------------------------------------------------------- Wahlmathematik
    @Test fun `Sainte-Lague verteilt exakt`() {
        val r = Wahlen.sainteLague(mapOf("a" to 5200L, "b" to 1700L, "c" to 3100L), 15); assertEquals(15, r.values.sum()); assertEquals(mapOf("a" to 8, "b" to 2, "c" to 5), r)
        assertEquals(1, Wahlen.sainteLague(mapOf("a" to 100L, "b" to 100L), 1).values.sum()); assertEquals(0, Wahlen.sainteLague(emptyMap(), 10).size); assertEquals(630, Wahlen.sainteLague((1..12).associate { "p$it" to (it * 1234567L) }, 630).values.sum())
    }
    @Test fun `Sperrklausel und Ausnahmen`() {
        val p = mapOf("a" to 5.0, "b" to 4.99, "c" to 4.2, "ssw" to 0.2, "son" to 7.0); val d = mapOf("c" to 3, "b" to 2)
        assertEquals(setOf("a", "c", "ssw"), Wahlen.zugelasseneParteien(Wahlrecht(grundmandatAktiv = true), p, d, Wahlen.MINDERHEIT)); assertEquals(setOf("a", "ssw"), Wahlen.zugelasseneParteien(Wahlrecht(grundmandatAktiv = false), p, d, Wahlen.MINDERHEIT))
    }
    @Test fun `Bundestagswahl erfuellt alle Summen`() {
        for (seed in 1L..6L) { val g = Neu.spiel(seed, ds = 2025); val s = g.s; while (s.tag < tag(2025, 2, 23)) { s.entscheidungen.clear(); g.weiter(1) }
            val e = s.wahlen.first { it.parlament == "BT" && !it.real }; assertEquals("23.02.2025", e.tag.kurz()); assertEquals(630, e.sitze.values.sum()); assertEquals(100.0, e.prozent.values.sum(), 0.1); assertEquals(299, e.wahlkreise.size); assertEquals(299, e.direkt.values.sum())
            for ((p, n) in e.sitze) { assertTrue("$p unter Hürde", e.prozent.getValue(p) >= 5.0 || (e.direkt[p] ?: 0) >= 3 || p == "ssw"); assertTrue(e.wahlkreise.count { it.mandat && it.sieger == p } <= n) }
            assertTrue(e.wahlkreise.filter { it.mandat }.all { it.sieger in e.sitze }); assertNull("Keine CDU in Bayern", e.laender.getValue("BY")["cdu"]); assertNull(e.laender.getValue("HH")["csu"]); assertEquals(4, e.stufen.size); assertEquals(e.sitze, s.parlamente.getValue("BT").sitze) }
    }
    @Test fun `Alle Landtagswahlen ergeben Regelgroesse`() { val g = Neu.spiel(3, null, "buerger"); repeat(365 * 5) { g.s.entscheidungen.clear(); g.weiter(1) }; val l = g.s.wahlen.filter { it.parlament.startsWith("LT-") && !it.real }; assertEquals(16, l.map { it.parlament }.distinct().size); l.forEach { e -> assertEquals(e.titel, g.s.parlamente.getValue(e.parlament).groesse, e.sitze.values.sum()); assertTrue(e.sitze.keys.all { (e.prozent[it] ?: 0.0) >= 5 || it == "ssw" }); assertEquals("Sonntag", WOCHENTAGE[e.tag.wochentag]) } }

    // ---------------------------------------------------------------- Partei und Karriere
    @Test fun `Beitritt ist ein Verfahren und kein sofortiger Aufstieg`() {
        val g = Neu.spiel(partei = null, weg = "buerger"); val s = g.s; assertTrue(g.fuehreAus(Befehl.Beitreten("gru")).ok); assertNull(s.spieler.partei); assertFalse(g.fuehreAus(Befehl.BewerbeAmt(AmtTyp.PARTEIVORSITZ)).ok); s.spieler.pos.indices.forEach { s.spieler.pos[it] = s.parteien.getValue("gru").pos[it] }
        repeat(20) { s.entscheidungen.clear(); g.tagBeenden() }; assertEquals("gru", s.spieler.partei); for (t in listOf(AmtTyp.KREISVORSITZ, AmtTyp.LANDESVORSTAND, AmtTyp.LANDESVORSITZ, AmtTyp.BUNDESVORSTAND, AmtTyp.PARTEIVORSITZ, AmtTyp.KANZLER)) assertFalse("$t", g.fuehreAus(Befehl.BewerbeAmt(t)).ok)
        assertTrue(g.fuehreAus(Befehl.Austreten).ok); assertNull(s.spieler.partei); assertTrue(g.fuehreAus(Befehl.Beitreten("spd")).ok)
    }
    @Test fun `CSU und CDU sind regional getrennt`() { val s = Neu.spiel(partei = "cdu", ort = "BY-münchen").s; assertEquals("csu", s.spieler.partei); val g = Neu.spiel(partei = null, weg = "buerger"); assertFalse(g.fuehreAus(Befehl.Beitreten("csu")).ok) }
    @Test fun `Eigene Partei braucht Gruendung Unterlagen und Unterschriften`() {
        val g = Neu.spiel(5, null, "gruendung", eigene = Neu.entwurf()); val s = g.s; val p = s.meinePartei!!; assertFalse(p.aktiv); assertFalse(g.fuehreAus(Befehl.Tun("werben")).ok); val lt = s.wahltermine.first { it.ref == "LT-HH" }; assertFalse(g.fuehreAus(Befehl.Kandidiere(lt.id)).ok)
        repeat(8) { s.entscheidungen.clear(); g.tagBeenden() }; assertTrue(p.aktiv); assertTrue(s.aemter.any { it.typ == AmtTyp.PARTEIVORSITZ && it.ref == p.id }); assertFalse("zu wenige Mitglieder", g.fuehreAus(Befehl.Tun("unterlagen")).ok); assertFalse(g.fuehreAus(Befehl.Tun("unterschriften", "HH")).ok)
        p.mitglieder = 40; g.tagBeenden(); assertTrue(g.fuehreAus(Befehl.Tun("unterlagen")).text, s.story.marken["partei_anerkannt"] != null); assertFalse(g.fuehreAus(Befehl.Kandidiere(lt.id)).ok)
    }
    @Test fun `Parteiwechsel erhaelt Mandat Kontakte und Privatleben`() { val g = Neu.spiel(7, weg = "kommunal", partner = Neu.partner()); val s = g.s; val k = s.personen.values.count { it.beziehung != null }; assertTrue(s.hat(AmtTyp.GEMEINDERAT)); g.fuehreAus(Befehl.Gruenden(Neu.entwurf())); assertTrue(s.hat(AmtTyp.GEMEINDERAT)); assertNotNull(s.ich.partnerschaft); assertTrue(s.personen.values.count { it.beziehung != null } >= k); assertEquals("p_bnw", s.spieler.partei) }
    @Test fun `Vollstaendige Karriere bis ins Bundeskanzleramt ueber regulaere Befehle`() {
        // Der Weg gelingt nicht immer. Geprüft wird, dass er über reguläre Befehle möglich ist, nicht dass ein bestimmter Seed gewinnt.
        var j = 0; val g = (1L..10L).firstNotNullOfOrNull { seed -> val x = Neu.spiel(seed); val b = Bot(x); j = 0; while (j < 26 && !x.s.hat(AmtTyp.KANZLER)) { b.jahre(1); j++ }; x.takeIf { it.s.hat(AmtTyp.KANZLER) }?.also { println("KANZLERAMT Seed $seed nach $j Jahren") } }!!
        val s = g.s; assertTrue("Kanzleramt nach $j Jahren", s.hat(AmtTyp.KANZLER)); assertTrue("frühestens nach vier Jahren", j >= 5); assertTrue(s.ich.werdegang.any { it.titel.startsWith("Mitglied des Bundestages") }); assertTrue(s.ich.werdegang.any { it.titel.startsWith("Gewählt: Bundestagswahl") }); assertEquals(ICH, s.kanzler()?.id); assertTrue(s.regierungen.getValue("BT").parteien.contains(s.spieler.partei))
        // Machtverlust: Vertrauensfrage ohne Mehrheit führt zur Neuwahl, private Daten bleiben.
        s.regierungen.getValue("BT").vertrauen.keys.toList().forEach { s.regierungen.getValue("BT").vertrauen[it] = 0 }; s.regierungen.getValue("BT").parteien.retainAll(listOf(s.spieler.partei!!)); val konto = s.ich.konto; val freunde = s.personen.values.count { it.kreis == Kreis.PRIVAT }
        assertFalse(g.fuehreAus(Befehl.Vertrauensfrage).ok); assertTrue(s.parlamente.getValue("BT").aufgeloest); assertTrue(s.parlamente.getValue("BT").naechste - s.tag <= 60); assertTrue(g.fuehreAus(Befehl.TrittZurueck(AmtTyp.KANZLER, "")).ok); assertFalse(s.darf(Recht.MINISTER_BERUFEN)); assertFalse(g.fuehreAus(Befehl.Ernenne("finanzen", s.personen.keys.last())).ok); assertTrue(s.ich.konto >= konto); assertEquals(freunde, s.personen.values.count { it.kreis == Kreis.PRIVAT }); Bot(g).jahre(2); assertEquals(emptyList<String>(), Pruefung.maengel(s))
    }

    // ---------------------------------------------------------------- Befugnisse
    @Test fun `Unberechtigte Befehle werden abgewiesen und veraendern nichts`() {
        val g = Neu.spiel(9); val s = g.s; val vor = String(Speicher.kopie(s).let { Inhalt.json.encodeToString(Spielstand.serializer(), it) }.toByteArray())
        val b = listOf(Befehl.BringeEin("infra_paket", Ebene.BUND, 100), Befehl.BringeEin("schul_sanierung", Ebene.LAND, 100), Befehl.BringeEin("radwege", Ebene.KOMMUNE, 100), Befehl.HaushaltEinbringen(mapOf("arbeit" to 1.0)), Befehl.Ernenne("finanzen", "r_merz"), Befehl.Kabinettssitzung, Befehl.Vertrauensfrage, Befehl.Misstrauensvotum("r_merz"), Befehl.Diplomatie("FRA", "besuch"), Befehl.Diplomatie("BRA", "handel"), Befehl.Beschaffe("panzer"), Befehl.BeantrageEinsatz("MLI", "Hilfe"), Befehl.BeendeEinsatz("e1"), Befehl.Kommunalprojekt("schule"), Befehl.ParteiPosition(0, 90), Befehl.ParteiStellen(5), Befehl.ParteiBeitrag(50), Befehl.KoalitionVorlegen("BT"), Befehl.KoalitionPartner("BT", listOf("gru")), Befehl.Fusioniere("gru"), Befehl.TrittZurueck(AmtTyp.KANZLER, ""), Befehl.Tun("ressort"), Befehl.Tun("rede", "1"), Befehl.Tun("koalitionsrunde"), Befehl.StabErweitern)
        for (x in b) { val r = g.fuehreAus(x); assertFalse("$x", r.ok); assertTrue("$x ohne Begründung", r.text.length > 8) }
        assertEquals(vor, Inhalt.json.encodeToString(Spielstand.serializer(), s))
    }
    @Test fun `Parteivorsitz gibt keinen Zugriff auf Staatsmittel`() { val g = Neu.spiel(modus = Modus.SANDBOX, startamt = "PARTEIVORSITZ"); assertTrue(g.s.darf(Recht.PARTEI_FUEHREN)); assertFalse(g.fuehreAus(Befehl.HaushaltEinbringen(emptyMap())).ok); assertFalse(g.fuehreAus(Befehl.Beschaffe("jets")).ok); assertFalse(g.s.hat(AmtTyp.KANZLER)) }
    @Test fun `Beschaffung braucht den Bundestag und wirkt verzoegert`() {
        val g = Neu.spiel(4, modus = Modus.SANDBOX, startamt = "KANZLER"); val s = g.s; assertTrue(g.fuehreAus(Befehl.Beschaffe("cyber")).ok); assertTrue("Noch nichts bestellt", s.wehr.beschaffungen.isEmpty()); val b = Bot(g, "ruhig"); repeat(80) { b.entscheidungen(); g.weiter(1) }
        val v = s.vorlagen.first { it.massnahme == "beschaffung:cyber" }; assertTrue(v.abstimmungen.isNotEmpty()); if (v.stufe == VorlagenStufe.IN_KRAFT) { val p = s.wehr.beschaffungen.single(); assertFalse(p.fertig); assertTrue(p.liefer > s.tag + 300) }
        assertTrue(g.fuehreAus(Befehl.BeantrageEinsatz("MLI", "Hilfe")).ok); assertFalse("Kein Einsatz ohne Mandat", s.wehr.einsaetze.first { it.iso == "MLI" }.aktiv)
    }

    // ---------------------------------------------------------------- Koalition, Gesetz, Haushalt
    @Test fun `Koalitionen haben Mehrheit und achten Ausschluesse`() { val s = Neu.spiel(2).s; for (p in s.parlamente.values.filter { it.id == "BT" || it.id.startsWith("LT") }) for ((k, _) in Regieren.koalitionen(s, p)) { assertTrue(k.sumOf { p.sitze.getValue(it) } >= p.mehrheit); assertTrue(Regieren.vereinbar(s, k)); if (p.id == "BT") assertEquals("cdu" in k, "csu" in k) } }
    @Test fun `Koalitionsverhandlung kann scheitern und gelingen`() {
        val g = Neu.spiel(6, "cdu", modus = Modus.SANDBOX, startamt = "PARTEIVORSITZ", ds = 2025); val s = g.s; while (s.bildungen.none { it.parlament == "BT" }) { Bot(g, "ruhig").entscheidungen(); g.weiter(1) }
        val b = s.bildungen.first { it.parlament == "BT" }; if (b.fuehrung != "cdu") return; assertTrue(b.ich); val k = Regieren.koalitionen(s, s.parlamente.getValue("BT")).first { "cdu" in it.first }.first; assertTrue(g.fuehreAus(Befehl.KoalitionPartner("BT", k)).ok)
        b.punkte.forEach { g.fuehreAus(Befehl.KoalitionPunkt("BT", it.feld, 2)) }; b.ressorts.keys.filter { it != "kanzleramt" }.forEach { g.fuehreAus(Befehl.KoalitionRessort("BT", it, "cdu")) }; assertFalse("Ohne Zugeständnisse kein Vertrag", g.fuehreAus(Befehl.KoalitionVorlegen("BT")).ok); assertNotEquals("wahl", b.phase)
        assertFalse(g.fuehreAus(Befehl.KoalitionPartner("BT", listOf("afd"))).let { g.fuehreAus(Befehl.KoalitionVorlegen("BT")) }.ok)
    }
    @Test fun `Gesetz durchlaeuft alle Stufen und wirkt zeitversetzt`() {
        val g = Neu.spiel(8, modus = Modus.SANDBOX, startamt = "KANZLER"); val s = g.s; val best = Inhalt.massnahmen.filter { Ebene.BUND in it.ebenen && it.wirkungen.any { w -> w.groesse == "BILDUNG" && w.wert > 0 } }.maxBy { m -> s.regierungen.getValue("BT").parteien.minOf { m.naehe(s.parteien.getValue(it).pos) } }; assertTrue(g.fuehreAus(Befehl.BringeEin(best.id, Ebene.BUND, 100)).ok); val v = s.vorlagen.first { it.ich }; val gesehen = linkedSetOf(v.stufe); val b = Bot(g, "ruhig"); repeat(260) { b.entscheidungen(); g.weiter(1); gesehen += v.stufe }
        assertTrue(gesehen.toString(), gesehen.containsAll(listOf(VorlagenStufe.KABINETT, VorlagenStufe.ERSTE_LESUNG, VorlagenStufe.AUSSCHUSS, VorlagenStufe.SCHLUSS))); if (v.stufe == VorlagenStufe.IN_KRAFT) { val frueh = Parlamente.wirkung(s, "BILDUNG"); repeat(400) { b.entscheidungen(); g.weiter(1) }; assertTrue(Parlamente.wirkung(s, "BILDUNG") > frueh) }
        for (a in v.abstimmungen.filter { it.gremium.startsWith("Deutscher") }) assertEquals(734, a.ja.values.sum() + a.nein.values.sum() + a.enth.values.sum() + a.abw.values.sum())
    }
    @Test fun `Koalitionspartner koennen auch die Regierungschefin stoppen`() { val g = Neu.spiel(8, modus = Modus.SANDBOX, startamt = "KANZLER"); assertTrue(g.fuehreAus(Befehl.BringeEin("vermoegen", Ebene.BUND, 100)).ok); val b = Bot(g, "ruhig"); repeat(30) { b.entscheidungen(); g.weiter(1) }; val v = g.s.vorlagen.first { it.ich }; assertEquals(VorlagenStufe.GESCHEITERT, v.stufe); assertTrue(v.verlauf.last().contains("Kabinett lehnt ab")) }
    @Test fun `Haushalt beachtet Schuldenregel`() { val s = Neu.spiel(modus = Modus.SANDBOX, startamt = "KANZLER").let { g -> val s = g.s; val e = Oekonomie.entwurf(s, 2025); assertTrue(-e.saldo <= Oekonomie.kreditrahmen(s) + 0.6); assertFalse(g.fuehreAus(Befehl.HaushaltEinbringen(e.ausgaben.mapValues { it.value * 1.5 })).ok); assertTrue(g.fuehreAus(Befehl.HaushaltEinbringen(e.ausgaben)).ok); s }; assertEquals(e2(s), 1) }
    private fun e2(s: Spielstand) = s.vorlagen.count { it.haushalt != null }
    @Test fun `Schwankungen bleiben bei Extremstart begrenzt`() { val sz = Szenario(Modus.EIGENES, tag(2024, 1, 1), 2024, wachstum = -6.0, inflation = 12.0, arbeitslosigkeit = 14.0, schulden = 6000.0, krisen = 2.0); val s = Start.neu(NeuesSpiel(sz, 77, "A", "B", tag(1980, 1, 1), Geschlecht.D, "SN-leipzig", startweg = "buerger")); val g = Spiel(s); repeat(365 * 8) { s.entscheidungen.clear(); g.weiter(1) }; assertEquals(emptyList<String>(), Pruefung.maengel(s)); assertTrue(s.wirtschaft.inflation < 6) }

    // ---------------------------------------------------------------- Privatleben, Kontakte
    @Test fun `Kassen sind getrennt`() { val g = Neu.spiel(5, null, "gruendung", eigene = Neu.entwurf()); val s = g.s; val k = s.meinePartei!!.kasse; val st = s.wirtschaft.schuldenBund; g.fuehreAus(Befehl.Spare(500.0)); g.fuehreAus(Befehl.Kredit(2000.0)); g.fuehreAus(Befehl.Kaufe("Fahrrad")); assertEquals(k, s.meinePartei!!.kasse, 0.0); assertEquals(st, s.wirtschaft.schuldenBund, 0.0); assertFalse(g.fuehreAus(Befehl.Kaufe("Elektroauto")).ok); assertFalse(g.fuehreAus(Befehl.Spare(1e9)).ok) }
    @Test fun `Partnerin oder Partner entscheidet mit`() {
        val e = Neu.partner(); val g = Neu.spiel(12, partner = PartnerEntwurf(e.vor, e.nach, e.geb, e.geschlecht, e.beruf, e.zuege, e.hobbys, e.werte, "bekannt")); val s = g.s; val r = g.fuehreAus(Befehl.Beziehungsschritt("beziehung")); assertEquals("bekannt", s.ich.partnerschaft!!.stufe); assertTrue(r.text.contains("Freundschaft")); assertTrue(g.fuehreAus(Befehl.Beziehungsschritt("verheiratet")).text.contains("passt"))
        repeat(200) { s.entscheidungen.clear(); g.tagBeenden(); g.fuehreAus(Befehl.MitPartner(listOf("spaziergang", "essen", "kochen")[it % 3])); g.fuehreAus(Befehl.Beziehungsschritt("beziehung")) }; assertTrue(s.ich.partnerschaft?.stufe in Leben.PAARSTUFEN); assertTrue("Eigene Nachrichten", s.threads.getValue(s.ich.partnerschaft!!.person).nachrichten.any { !it.ich }); assertTrue(s.ich.partnerschaft!!.meilensteine.size > 1)
    }
    @Test fun `Partnerzeit nutzt gemeinsame Slots ohne Kosten bei Konflikt`() {
        val g = Neu.spiel(13, partner = Neu.partner()); val s = g.s
        s.termine.clear(); s.tag = tag(2024, 1, 1); s.ich.belegt = 4
        val geld = s.ich.konto; val energie = s.ich.energie
        assertEquals(listOf("Arbeit", "Arbeit"), Leben.partnerPlan(s).take(2))
        assertFalse(g.fuehreAus(Befehl.MitPartner("essen")).ok)
        assertEquals(geld, s.ich.konto, 0.0); assertEquals(energie, s.ich.energie); assertEquals(4, s.ich.belegt)
        s.tag = tag(2024, 1, 7); s.ich.belegt = 0
        assertEquals(Leben.partnerPlan(s), Leben.partnerPlan(s))
        assertTrue(g.fuehreAus(Befehl.MitPartner("spaziergang")).ok)
        assertEquals(1, Integer.bitCount(s.ich.belegt))
        assertEquals(energie - 3, s.ich.energie)
    }
    @Test fun `Romantik ist abschaltbar`() { val g = Neu.spiel(13); g.fuehreAus(Befehl.Romantik(false)); assertNull(Leben.begegnung(g.s)); assertFalse(g.fuehreAus(Befehl.PartnerErstellen(Neu.partner())).ok) }
    @Test fun `Terminkonflikt zwingt zur Wahl`() { val g = Neu.spiel(14, partner = Neu.partner()); val s = g.s; s.termine.clear(); g.fuehreAus(Befehl.TerminAnlegen("Sitzung", s.tag, 2, false)); s.termine += Termin("x1", s.tag, 2, "Abend zu zweit", "", "partner", listOf(s.ich.partnerschaft!!.person), privat = true); s.ich.belegt = 3; val z = s.ich.partnerschaft!!.zufrieden; assertTrue(g.fuehreAus(Befehl.TerminAntwort(s.termine[0].id, true)).ok); assertFalse(g.fuehreAus(Befehl.TerminAntwort("x1", true)).ok); g.tagBeenden(); assertTrue(s.ich.partnerschaft!!.zufrieden < z) }
    @Test fun `Freitext wird lokal gedeutet`() { val a = { t: String -> Kontakte.deute(t) }; assertEquals("treffen", a("Wollen wir uns morgen auf einen Kaffee treffen?").art); assertEquals("angriff", a("Du bist ein Idiot").art); assertEquals(Feld.ENERGIE.ordinal, a("Was denkst du über Windräder und Strom?").feld); assertEquals("entschuldigung", a("Es tut mir leid wegen gestern").art); assertEquals("herzlich", a("Danke dir, das war lieb").ton); assertTrue(a("Xyzzy blorp").sicherheit < 50) }
    @Test fun `Reale Amtstraeger antworten nur ueber ein gekennzeichnetes Buero`() { val g = Neu.spiel(15); for (id in listOf("r_scholz", "r_merz", "r_habeck")) for (t in listOf("Wie geht es dir?", "Was halten Sie von Rente?", "Du Versager", "Termin?")) g.fuehreAus(Befehl.Schreibe(id, t)); for (id in listOf("r_scholz", "r_merz", "r_habeck")) assertTrue(g.s.threads.getValue(id).nachrichten.filter { !it.ich }.all { it.text.contains("Büro") || it.text.contains("Termin") }) }
    @Test fun `NPCs erinnern sich und melden sich selbst`() { val g = Neu.spiel(16); repeat(120) { g.s.entscheidungen.clear(); g.tagBeenden() }; assertTrue(g.s.threads.values.count { t -> t.nachrichten.any { !it.ich } } >= 4); val p = g.s.personen.values.first { it.kreis == Kreis.PRIVAT && it.beziehung != null }; val v = p.beziehung!!.vertrauen; g.fuehreAus(Befehl.Schreibe(p.id, "Du bist so dumm")); assertTrue(p.gedaechtnis.any { it.wert < 0 }); assertTrue(p.beziehung!!.vertrauen < v) }

    // ---------------------------------------------------------------- Determinismus und Speicher
    private fun json(s: Spielstand) = Inhalt.json.encodeToString(Spielstand.serializer(), s)
    @Test fun `Tag fuer Tag und Zeitsprung liefern denselben Zustand`() { val a = Neu.spiel(42); val b = Neu.spiel(42); assertEquals(json(a.s), json(b.s)); repeat(400) { a.weiter(1, halten = false); a.s.entscheidungen.filter { it.wichtig }.forEach { d -> a.fuehreAus(Befehl.Entscheide(d.id, 0)) } }
        var n = 0; while (n < 400) { val r = b.weiter(400 - n, halten = true); n += r.tage; b.s.entscheidungen.filter { it.wichtig }.forEach { d -> b.fuehreAus(Befehl.Entscheide(d.id, 0)) } }; assertEquals(a.s.tag, b.s.tag); assertEquals(json(a.s), json(b.s)) }
    @Test fun `Speichern und Laden mitten im Lauf aendert nichts`() { val a = Neu.spiel(43, partner = Neu.partner()); val ba = Bot(a); ba.jahre(1); val b = Spiel(Speicher.lies(Speicher.schreibe(a.s))); assertEquals(json(a.s), json(b.s)); ba.jahre(1); Bot(b).jahre(1); assertEquals(json(a.s), json(b.s)) }
    @Test fun `Beschaedigte und fremde Dateien werden erklaert`() {
        fun f(b: ByteArray): String = try { Speicher.lies(b); "ok" } catch (e: Speicher.Fehler) { e.message!! }
        val g = Speicher.schreibe(Neu.spiel(1).s); assertEquals("ok", f(g)); assertTrue(f(ByteArray(0)).contains("beschädigt")); assertTrue(f("Hallo".toByteArray()).contains("beschädigt")); assertTrue(f(g.copyOf(g.size / 2)).contains("beschädigt")); assertTrue(f(Speicher.schreibeSzenario(Szenario())).contains("etwas anderes"))
        val s = Neu.spiel(1).s; s.wirtschaft.bipNominal = -5.0; assertTrue(f(Speicher.schreibe(s)).contains("ungültige"))
    }
    @Test fun `Aeltere Schemaversion wird migriert`() { val s = Neu.spiel(1).s; val o = kotlinx.serialization.json.JsonObject((Inhalt.json.encodeToJsonElement(Spielstand.serializer(), s) as kotlinx.serialization.json.JsonObject).toMutableMap().apply { remove("regionalbonus"); put("altlast", kotlinx.serialization.json.JsonPrimitive(3)) }); val m = Speicher.migriere(o, 0); assertFalse("altlast" in m); assertEquals(s.tag, Inhalt.json.decodeFromJsonElement(Spielstand.serializer(), m).tag) }
    @Test fun `Szenario und Parteivorlage lassen sich austauschen`() { val z = Speicher.liesSzenario(Speicher.schreibeSzenario(Szenario(krisen = 1.7, hinweis = "Test"))); assertEquals(1.7, z.krisen, 0.0); val p = Speicher.liesPartei(Speicher.schreibePartei(ParteiVorlage("Neu", "N", "", 1, IntArray(14), listOf(1), 5, 0, ""))); assertEquals("Neu", p.name) }
    @Test fun `Ruhestand und neuer Lebenslauf`() { val g = Neu.spiel(2); assertTrue(g.fuehreAus(Befehl.Ruhestand).ok); assertTrue(g.s.beendet); assertEquals(0, g.weiter(5).tage); assertFalse(g.fuehreAus(Befehl.NeuerLebenslauf("X", "Y", g.s.tag - 1000, Geschlecht.D, 1)).ok); assertTrue(g.fuehreAus(Befehl.NeuerLebenslauf("Kim", "Neu", tag(1995, 1, 1), Geschlecht.D, 1)).ok); assertEquals("Kim Neu", g.s.spieler.name); assertTrue(g.weiter(5).tage > 0); assertEquals(emptyList<String>(), Pruefung.maengel(g.s)) }
}
