package de.politican.sim

import kotlinx.serialization.Serializable

@Serializable class Aufgabe(val id: String, val art: String, val titel: String, val text: String, val seit: Tag, val frist: Tag, val ref: String = "", var delegiertBis: Tag = 0)
/** Büro der Spielfigur: Aufgaben mit Fristen, Ausschuss und Verankerung vor Ort. */
@Serializable class Buero(val aufgaben: MutableList<Aufgabe> = mutableListOf(), var ausschuss: String = "", var ausschussSeit: Tag = 0, var erledigt: Int = 0, var delegiert: Int = 0, var verpasst: Int = 0, var verankerung: Double = 50.0)

/**
 * Politischer Alltag nach Rolle. Aufgaben entstehen montags aus Amt, Kalender und Lage, nicht aus reinem Zufall.
 * Selbst erledigen kostet Zeit und wirkt voll, Delegieren nutzt das Team und wirkt schwächer, Liegenlassen kostet Glaubwürdigkeit.
 */
object Arbeitsplatz {
    class Art(val id: String, val titel: String, val energie: Int, val wirkung: String, val tun: (Spielstand, Aufgabe, Double) -> String)
    private fun ans(s: Spielstand, x: Double) { val g = Karriere.grenzeAnsehen(s); s.ich.ansehen = (s.ich.ansehen + x * (1.1 - s.ich.ansehen / g).coerceIn(0.04, 1.0)).coerceIn(0.0, 100.0) }
    private fun glaub(s: Spielstand, x: Double) { s.ich.glaub = (s.ich.glaub + x).coerceIn(0.0, 100.0) }
    private fun ort(s: Spielstand, x: Double) { s.ich.buero.verankerung = (s.ich.buero.verankerung + x).coerceIn(0.0, 100.0) }
    private fun lerne(s: Spielstand, a: Attr, x: Double) = Leben.lerne(s, a, x.toInt().coerceAtLeast(1))
    private fun landInd(s: Spielstand, i: String, x: Double) { val l = s.laender.getValue(s.spieler.land); l.ind[i] = (l.ind.getValue(i) + x).coerceIn(3.0, 97.0) }

    val ARTEN = listOf(
        Art("ortsarbeit", "Ortsverband", 8, "Ansehen im Verband") { s, _, q -> ans(s, 0.9 * q); lerne(s, Attr.ORGANISATION, 5 * q); s.personen.values.filter { it.partei == s.spieler.partei && it.gemeinde == s.ich.gemeinde && it.id != ICH }.maxByOrNull { s.tag - it.zuletzt }?.let { Netzwerk.begegnung(s, it, "parteiarbeit") }; "Erledigt. Im Ortsverband spricht sich herum, dass auf dich Verlass ist." },
        Art("anliegen", "Bürgeranliegen", 8, "Verankerung vor Ort, Glaubwürdigkeit") { s, a, q -> ort(s, 3.2 * q); glaub(s, 0.8 * q); lerne(s, Attr.EMPATHIE, 5 * q); if (s.hat(AmtTyp.GEMEINDERAT) || s.hat(AmtTyp.BUERGERMEISTER)) s.gemeinden[s.ich.gemeinde]?.ind?.let { it[a.ref] = ((it[a.ref] ?: 50.0) + 0.5 * q).coerceAtMost(97.0) }; if (q > 0.8) "Du findest eine Lösung mit der zuständigen Stelle und gibst persönlich Rückmeldung." else "Dein Team klärt den Fall und antwortet." },
        Art("ratsvorlage", "Ratsvorlage", 9, "Fachwissen, Ansehen") { s, _, q -> ans(s, 0.8 * q); lerne(s, Attr.FACHWISSEN, 6 * q); "Du gehst vorbereitet in die nächste Sitzung." },
        Art("fraktion", "Fraktionssitzung", 9, "Rückhalt in der Fraktion") { s, _, q -> s.ich.fraktionstreue = (s.ich.fraktionstreue + (4 * q).toInt()).coerceAtMost(100); ans(s, 0.9 * q); lerne(s, Attr.VERHANDLUNG, 5 * q); val k = Netzwerk.treffeAuf(s, "sitzung", 1) { it.partei == s.spieler.partei && s.aemterVon(it.id).any { a -> a.typ.art in setOf("mandat", "fraktion") } }; "Deine Fraktion stimmt die Linie ab" + (k.firstOrNull()?.let { ", du berätst dich mit ${it.name}." } ?: ".") },
        Art("bericht", "Berichterstattung", 12, "Einfluss auf eine Vorlage, Fachwissen") { s, a, q -> lerne(s, Attr.FACHWISSEN, 8 * q); val v = s.vorlagen.firstOrNull { it.id == a.ref && !it.stufe.beendet }; if (v != null) { val x = (2 + 5 * q * s.spieler.attr[Attr.VERHANDLUNG.ordinal] / 55.0).toInt(); if (Parlamente.linie(s, v) == "nein") { v.werbung -= x; "Dein Bericht benennt Schwächen von „${v.titel}“ (Zustimmung −$x)." } else { v.werbung += x; "Dein Bericht überzeugt den Ausschuss von „${v.titel}“ (Zustimmung +$x)." } } else "Die Vorlage ist bereits entschieden, deine Einarbeitung bleibt nützlich." },
        Art("wahlkreis", "Wahlkreistermin", 10, "Verankerung vor Ort, Bekanntheit") { s, _, q -> ort(s, 4.0 * q); s.ich.bekannt = (s.ich.bekannt + 0.4 * q).coerceAtMost(100.0); lerne(s, Attr.RHETORIK, 4 * q); "Ein Betrieb, eine Schule, ein langes Gespräch auf dem Parkplatz." },
        Art("vermerk", "Entscheidungsvermerk", 11, "Fortschritt im Ressort") { s, a, q -> lerne(s, Attr.FUEHRUNG, 7 * q); val x = 0.5 * q * s.spieler.attr[Attr.FUEHRUNG.ordinal] / 50.0; val i = Ind.valueOf(a.ref); if (s.aemterVon(ICH).any { it.typ in setOf(AmtTyp.MINISTER, AmtTyp.KANZLER, AmtTyp.STAATSSEKRETAER) }) s.wirtschaft.ind[i.name] = (s.wirtschaft.ind.getValue(i.name) + x * 0.6).coerceAtMost(97.0) else landInd(s, i.name, x); "Entschieden. Das Haus arbeitet an ${i.titel} weiter." },
        Art("etat", "Etatverhandlung", 13, "Spielraum im nächsten Haushalt") { s, _, q -> lerne(s, Attr.STRATEGIE, 7 * q); ans(s, 1.0 * q); s.ich.statistik.merge("etatgespraeche", 1, Int::plus); "Du verteidigst die Mittel deines Hauses mit guten Zahlen." },
        Art("koalition", "Koalitionsgespräch", 13, "Vertrauen der Partner") { s, a, q -> val r = s.regierungen[a.ref]; val x = (2 + 4 * q).toInt(); r?.parteien?.forEach { r.vertrauen[it] = ((r.vertrauen[it] ?: 55) + x).coerceAtMost(100) }; lerne(s, Attr.VERHANDLUNG, 8 * q); "Der Streitpunkt ist entschärft (Vertrauen +$x)." },
        Art("praesidium", "Parteipräsidium", 11, "Geschlossenheit der Partei") { s, _, q -> s.meinePartei?.let { it.geschlossen = (it.geschlossen + (3 * q).toInt()).coerceAtMost(95) }; lerne(s, Attr.FUEHRUNG, 6 * q); "Die Parteiführung einigt sich auf eine gemeinsame Linie." },
    )
    val NACH_ID = ARTEN.associateBy { it.id }

    private val ORTSARBEIT = listOf("Einladung zur nächsten Versammlung verschicken" to "Der Termin steht, die Tagesordnung fehlt noch.", "Protokoll der letzten Sitzung fertigstellen" to "Der Vorstand wartet auf eine saubere Fassung.", "Neue Mitglieder begrüßen" to "Zwei Neue suchen Anschluss im Ortsverband.", "Raum für einen Themenabend finden" to "Das Bürgerhaus ist ausgebucht, es braucht eine Alternative.", "Antrag für den Kreisverband ausarbeiten" to "Der Ortsverband will ein eigenes Thema einbringen.")
    private val ANLIEGEN = mapOf("WOHNEN" to ("Anfrage zu einer Mieterhöhung" to "Eine Hausgemeinschaft bittet um Unterstützung."), "BILDUNG" to ("Beschwerde über Unterrichtsausfall" to "Eltern schildern Wochen ohne Fachunterricht."), "GESUNDHEIT" to ("Suche nach einem Hausarztplatz" to "Eine Familie findet keine Praxis, die neue Patienten nimmt."), "INFRASTRUKTUR" to ("Gesperrte Brücke im Ort" to "Pendler verlangen Auskunft über die Bauzeit."), "SICHERHEIT" to ("Unsicherer Schulweg" to "Anwohner wünschen Beleuchtung und Kontrollen."), "DIGITAL" to ("Kein schnelles Netz im Gewerbegebiet" to "Betriebe fragen nach dem Ausbauplan."), "VERWALTUNG" to ("Monate Wartezeit im Amt" to "Ein Antrag liegt seit Frühjahr unbearbeitet."), "SOZIALES" to ("Hilfe bei einem Pflegeantrag" to "Ein Angehöriger kommt mit den Formularen nicht weiter."), "KLIMA" to ("Hochwasserschutz am Bach" to "Eine Straße fürchtet den nächsten Starkregen."), "FAMILIE" to ("Fehlender Kitaplatz" to "Beide Eltern könnten sonst nicht arbeiten."), "ENERGIE" to ("Fragen zur Wärmeplanung" to "Eigentümer wollen wissen, was auf sie zukommt."), "INTEGRATION" to ("Sprachkurs ohne freie Plätze" to "Ein Verein bittet um Vermittlung."))

    fun kapazitaet(s: Spielstand) = s.ich.stab.count { s.personen[it]?.aktiv != false }
    private fun amt(s: Spielstand) = s.aemterVon(ICH).filter { it.typ.art in setOf("mandat", "regierung") || it.typ in setOf(AmtTyp.PARTEIVORSITZ) }.maxByOrNull { it.typ.rang }

    fun woche(s: Spielstand) {
        val b = s.ich.buero; if (s.beendet || s.ich.urlaubBis > s.tag) return
        val max = when (s.rangstufe()) { 0 -> 0; 1 -> 1; 2, 3 -> 2; else -> 3 }; val offen = b.aufgaben.map { it.art }.toSet(); if (b.aufgaben.size >= max) return
        fun neu(art: String, titel: String, text: String, tage: Int, ref: String = "") { if (b.aufgaben.size < max && art !in offen && b.aufgaben.none { it.art == art }) b.aufgaben += Aufgabe(s.neu("a"), art, titel, text, s.tag, s.tag + tage, ref) }
        val a = amt(s); val woche = Netzwerk.sitzungswoche(s.tag); val hat = s.aemterVon(ICH).map { it.typ }.toSet()
        val not = (if (s.rangstufe() <= 2) s.gemeinden[s.ich.gemeinde]?.ind else s.laender[s.spieler.land]?.ind)?.entries?.filter { it.key in ANLIEGEN }?.sortedBy { it.value }?.take(5)?.map { it.key } ?: listOf("WOHNEN")
        fun anliegen() { val i = s.waehle(not); val (t, x) = ANLIEGEN.getValue(i); neu("anliegen", t, x, 12, i) }
        when {
            a == null -> if (s.ich.parteistatus == "mitglied" && s.meinePartei?.aktiv == true && s.chance(0.6)) { val (t, x) = s.waehle(ORTSARBEIT); neu("ortsarbeit", t, x, 13) }
            a.typ == AmtTyp.GEMEINDERAT -> { if (s.chance(0.5)) neu("ratsvorlage", "Unterlagen für die Sitzung lesen", "${s.parlamente["KO-${s.ich.gemeinde}"]?.name ?: "Der Rat"} berät bald, die Mappe ist dick.", 10); if (s.chance(0.45)) anliegen() }
            a.typ.art == "regierung" -> {
                val bund = a.typ in setOf(AmtTyp.MINISTER, AmtTyp.KANZLER, AmtTyp.STAATSSEKRETAER); val quelle = if (bund) s.wirtschaft.ind else if (a.typ == AmtTyp.BUERGERMEISTER) s.gemeinden.getValue(s.ich.gemeinde).ind else s.laender.getValue(s.spieler.land).ind
                val eigene = Ind.entries.filter { a.typ in setOf(AmtTyp.KANZLER, AmtTyp.MP, AmtTyp.BUERGERMEISTER) || it.ressort == a.ref.substringAfter(":") || it == Ind.DIGITAL && a.ref == "digital" }.ifEmpty { listOf(Ind.VERWALTUNG) }; val i = eigene.minBy { quelle.getValue(it.name) + s.zufall(12) }
                if (s.chance(0.75)) neu("vermerk", "Vermerk: ${i.titel}", "Das Haus legt Varianten vor und braucht eine Richtung.", 9, i.name)
                val rid = if (bund) "BT" else "LT-${s.spieler.land}"; val r = s.regierungen[rid]; if (r != null && r.parteien.size > 1 && s.spieler.partei in r.parteien && (a.typ == AmtTyp.KANZLER || a.typ == AmtTyp.MP) && r.parteien.minOf { r.vertrauen[it] ?: 60 } < 52) neu("koalition", "Streit im Bündnis klären", "${s.parteien[r.parteien.minBy { r.vertrauen[it] ?: 60 }]?.kurz} fühlt sich übergangen.", 8, rid)
                if (s.tag.datum.monthValue in 5..8 && a.typ != AmtTyp.KANZLER && s.chance(0.3)) neu("etat", "Etat für das nächste Jahr verhandeln", "Das Finanzressort verlangt Kürzungen.", 14)
                if (s.chance(0.3)) anliegen()
            }
            a.typ in setOf(AmtTyp.MDB, AmtTyp.MDL, AmtTyp.MDEP) -> {
                val parl = when (a.typ) { AmtTyp.MDB -> "BT"; AmtTyp.MDL -> "LT-${s.spieler.land}"; else -> "EP" }
                if (woche) { s.vorlagen.firstOrNull { it.parlament == parl && it.stufe == VorlagenStufe.AUSSCHUSS && it.haushalt == null && it.einsatz == null && (b.ausschuss.isBlank() || Parlamente.module(it).any { m -> m.ressort == b.ausschuss } || s.chance(0.3)) }?.let { neu("bericht", "Bericht zu „${it.titel.take(44)}“", "Der Ausschuss erwartet deine Einschätzung vor der Beschlussempfehlung.", (it.naechste - s.tag).coerceIn(4, 14), it.id) }; if (s.chance(0.6)) neu("fraktion", "Fraktionssitzung vorbereiten", "Am Dienstag werden Linie und Redezeiten festgelegt.", 6) }
                else if (s.chance(0.6)) neu("wahlkreis", "Termine im Wahlkreis", "Ohne Plenum bleibt Zeit für Besuche vor Ort.", 7)
                if (s.chance(0.5)) anliegen()
            }
        }
        if (AmtTyp.PARTEIVORSITZ in hat && s.meinePartei?.eigene != true && s.chance(0.3)) neu("praesidium", "Präsidium leiten", "Die Landesverbände erwarten Orientierung.", 10)
    }

    /** Fristen und delegierte Aufgaben. Wer Aufgaben dauerhaft delegiert, lässt sie vom Team selbstständig bearbeiten. */
    fun tag(s: Spielstand) {
        val b = s.ich.buero; if (b.aufgaben.isEmpty()) return
        if ("aufgaben" in s.ich.delegation) for (a in b.aufgaben) if (a.delegiertBis == 0 && b.aufgaben.count { it.delegiertBis > 0 } < kapazitaet(s)) a.delegiertBis = s.tag + 3
        for (a in b.aufgaben.toList()) {
            if (a.delegiertBis in 1..s.tag) { b.aufgaben.remove(a); b.delegiert++; val t = NACH_ID.getValue(a.art).tun(s, a, 0.5); s.chronik.add(0, Chronik(s.tag, "Büro", a.titel, "Vom Team erledigt. $t")) }
            else if (a.delegiertBis == 0 && s.tag > a.frist) { b.aufgaben.remove(a); if (s.ich.krankBis > s.tag || s.ich.urlaubBis > s.tag) continue; b.verpasst++; glaub(s, -0.6); if (a.art in setOf("anliegen", "wahlkreis")) ort(s, -2.5) else s.ich.ansehen = (s.ich.ansehen - 0.5).coerceAtLeast(0.0); s.chronik.add(0, Chronik(s.tag, "Büro", "Liegen geblieben: ${a.titel}", "Die Frist ist verstrichen.")) }
        }
        if (s.tag.datum.dayOfMonth == 1) b.verankerung += (45 - b.verankerung) * 0.03
    }

    fun erledige(s: Spielstand, id: String): Ergebnis {
        val b = s.ich.buero; val a = b.aufgaben.firstOrNull { it.id == id } ?: return Ergebnis(false, "Schon erledigt."); val art = NACH_ID.getValue(a.art)
        if (a.delegiertBis > 0) return Ergebnis(false, "Daran arbeitet bereits dein Team.")
        if (s.ich.krankBis > s.tag) return Ergebnis(false, "Du bist krank und solltest dich ausruhen.")
        if (Aktionen.frei(s) < 1) return Ergebnis(false, "Heute ist nicht genug Zeit frei."); if (s.ich.energie < art.energie) return Ergebnis(false, "Dir fehlt heute die Energie dafür.")
        Aktionen.belege(s, 1); s.ich.energie -= art.energie; b.aufgaben.remove(a); b.erledigt++; return Ergebnis(true, art.tun(s, a, 1.0))
    }
    fun delegiere(s: Spielstand, id: String): Ergebnis {
        val b = s.ich.buero; val a = b.aufgaben.firstOrNull { it.id == id } ?: return Ergebnis(false, "Schon erledigt."); val k = kapazitaet(s)
        if (k == 0) return Ergebnis(false, "Zum Delegieren fehlt dir ein Team. Mitarbeitende bekommst du mit einem Landtags- oder Bundestagsmandat."); if (a.delegiertBis > 0) return Ergebnis(false, "Daran arbeitet bereits dein Team.")
        if (b.aufgaben.count { it.delegiertBis > 0 } >= k) return Ergebnis(false, "Dein Team ist ausgelastet ($k ${if (k == 1) "Stelle" else "Stellen"}).")
        a.delegiertBis = s.tag + 3; return Ergebnis(true, "Dein Team übernimmt „${a.titel}“, fertig am ${a.delegiertBis.kurz()}.")
    }

    // ------------------------------------------------------------------ Ausschuss und Änderungsanträge
    val AUSSCHUSS_FELD = mapOf("haushalt" to 2, "finanzen" to 2, "arbeit" to 1, "inneres" to 6, "wirtschaft" to 0, "verteidigung" to 9, "aussen" to 8, "bildung" to 4, "gesundheit" to 1, "verkehr" to 13, "umwelt" to 10, "europa" to 8, "recht" to 11, "digital" to 7, "landwirtschaft" to 10, "bauen" to 12, "forschung" to 4)
    fun waehleAusschuss(s: Spielstand, id: String): Ergebnis {
        val b = s.ich.buero
        return when { !s.hat(AmtTyp.MDB) -> Ergebnis(false, "Dafür brauchst du ein Bundestagsmandat."); s.aemterVon(ICH).any { it.typ in setOf(AmtTyp.MINISTER, AmtTyp.KANZLER) } -> Ergebnis(false, "Mitglieder der Bundesregierung gehören keinem Fachausschuss an."); id !in AUSSCHUSS_FELD -> Ergebnis(false, "Diesen Ausschuss gibt es nicht."); b.ausschuss == id -> Ergebnis(false, "Dort bist du bereits Mitglied."); b.ausschuss.isNotBlank() && s.tag - b.ausschussSeit < 180 -> Ergebnis(false, "Ein Wechsel ist erst wieder ab ${(b.ausschussSeit + 180).kurz()} möglich.")
            else -> { b.ausschuss = id; b.ausschussSeit = s.tag; s.ich.fachgebiete.merge(AUSSCHUSS_FELD.getValue(id), 6, Int::plus); s.ich.werdegang += Chronik(s.tag, "Amt", "Mitglied im Ausschuss ${Parlamente.AUSSCHUESSE[id]}"); Ergebnis(true, "Deine Fraktion entsendet dich in den Ausschuss ${Parlamente.AUSSCHUESSE[id]}.") } }
    }
    /** Änderungsantrag im Ausschuss: verändert den Umfang einer Vorlage, wenn eine Mehrheit mitgeht. */
    fun aendere(s: Spielstand, id: String, mehr: Boolean): Ergebnis {
        val v = s.vorlagen.firstOrNull { it.id == id } ?: return Ergebnis(false, "Unbekannte Vorlage.")
        val mitglied = v.parlament == "BT" && s.hat(AmtTyp.MDB) || v.parlament == "LT-${s.spieler.land}" && s.hat(AmtTyp.MDL) || v.parlament == "KO-${s.ich.gemeinde}" && s.hat(AmtTyp.GEMEINDERAT)
        if (!mitglied) return Ergebnis(false, "Änderungsanträge stellen Mitglieder des zuständigen Parlaments."); if (v.stufe != VorlagenStufe.AUSSCHUSS) return Ergebnis(false, "Änderungsanträge sind nur während der Ausschussberatung möglich."); if (v.haushalt != null || v.einsatz != null) return Ergebnis(false, "Für diese Vorlage gilt ein eigenes Verfahren."); val m = "aenderung:${v.id}"; if (m in s.story.marken) return Ergebnis(false, "Du hast hier bereits einen Änderungsantrag gestellt.")
        if (Aktionen.frei(s) < 1 || s.ich.energie < 12) return Ergebnis(false, "Dafür fehlt dir heute Zeit oder Energie."); Aktionen.belege(s, 1); s.ich.energie -= 12; s.story.marken[m] = s.tag
        val pl = s.parlamente.getValue(v.parlament); val reg = s.regierungen[v.parlament]?.parteien.orEmpty(); val f = mutableListOf(Faktor("Sachkunde", (s.spieler.attr[Attr.FACHWISSEN.ordinal] - 40) / 2), Faktor("Verhandlungsgeschick", (s.spieler.attr[Attr.VERHANDLUNG.ordinal] - 40) / 2), Faktor("Stärke deiner Partei", (pl.sitze[s.spieler.partei] ?: 0) * 40 / pl.gesamt.coerceAtLeast(1)))
        if (s.spieler.partei in reg) f += Faktor("Teil der Regierungsmehrheit", 14) else if (v.partei in reg) f += Faktor("Antrag aus der Opposition", -12); if (s.ich.buero.ausschuss.isNotBlank() && Parlamente.module(v).any { it.ressort == s.ich.buero.ausschuss }) f += Faktor("Mitglied im zuständigen Ausschuss", 12)
        Leben.lerne(s, Attr.VERHANDLUNG, 6); val ok = s.chance((0.3 + f.sumOf { it.wert } / 110.0).coerceIn(0.05, 0.9)); if (!ok) { v.verlauf += "${s.tag.kurz()}: Änderungsantrag von ${s.spieler.name} abgelehnt."; return Ergebnis(false, "Der Ausschuss lehnt den Änderungsantrag ab.", f) }
        v.skala = (v.skala * (if (mehr) 1.25 else 0.75)).toInt().coerceIn(10, 150); v.geaendert = true; v.verlauf += "${s.tag.kurz()}: Änderungsantrag von ${s.spieler.name} angenommen, Umfang jetzt ${v.skala} %."; s.ich.ansehen = (s.ich.ansehen + 1.2).coerceAtMost(100.0); return Ergebnis(true, "Angenommen. „${v.titel}“ wird ${if (mehr) "ausgeweitet" else "begrenzt"} (Umfang ${v.skala} %).", f)
    }

    // ------------------------------------------------------------------ Parteitag
    fun antragOffen(s: Spielstand): Pair<Int, Int>? = s.story.marken.entries.firstOrNull { it.key.startsWith("antrag:") }?.let { it.key.drop(7).toInt() to it.value }
    fun stelleAntrag(s: Spielstand, feld: Int, richtung: Int): Ergebnis {
        val p = s.meinePartei ?: return Ergebnis(false, "Dafür musst du Parteimitglied sein."); if (s.ich.parteistatus != "mitglied" || !p.aktiv) return Ergebnis(false, "Deine Mitgliedschaft ist noch nicht bestätigt."); if (feld !in 0 until FELDER || richtung !in setOf(-1, 1)) return Ergebnis(false, "Ungültiger Antrag.")
        if (antragOffen(s) != null) return Ergebnis(false, "Dein Antrag für den nächsten Parteitag ist bereits eingereicht."); val tage = p.naechsterParteitag - s.tag; if (tage < 14) return Ergebnis(false, "Die Antragsfrist ist abgelaufen. Der nächste Parteitag folgt in rund einem Jahr.")
        if (s.ich.ansehen < 12) return Ergebnis(false, "Dein Ortsverband unterstützt den Antrag noch nicht. Werde zuerst vor Ort aktiv."); if (Aktionen.frei(s) < 1 || s.ich.energie < 12) return Ergebnis(false, "Dafür fehlt dir heute Zeit oder Energie.")
        Aktionen.belege(s, 1); s.ich.energie -= 12; s.story.marken["antrag:$feld"] = richtung; Leben.lerne(s, Attr.STRATEGIE, 6); return Ergebnis(true, "Antrag eingereicht. Am ${p.naechsterParteitag.kurz()} entscheidet der Parteitag in geheimer Abstimmung.")
    }
    /** Geheime Abstimmung der Delegierten über den eigenen Programmantrag. */
    fun entscheideAntrag(s: Spielstand, p: Partei) {
        if (p.id != s.spieler.partei) return; val (feld, r) = antragOffen(s) ?: return; s.story.marken.remove("antrag:$feld"); val fe = Feld.entries[feld]; val ziel = p.pos[feld] + r * 25
        val f = listOf(Faktor("Dein Rückhalt in der Partei", ((s.ich.ansehen - 40) * 0.35).toInt()), Faktor("Netzwerk unter Delegierten", (s.ich.netzwerk * 0.12).toInt()), Faktor("Abstand zur bisherigen Linie", -(kotlin.math.abs(ziel) - 55).coerceAtLeast(0) / 3), Faktor("Übereinstimmung mit der Parteiführung", s.inhaber(AmtTyp.PARTEIVORSITZ, p.id)?.let { (30 - kotlin.math.abs(it.pos[feld] - ziel)) / 6 } ?: 0), Faktor("Anwesenheit auf dem Parteitag", if (s.termine.any { it.art == "parteitag" && it.tag in s.tag - 1..s.tag && it.status == "erledigt" }) 7 else -5)).filter { it.wert != 0 }
        val ja = (48 + f.sumOf { it.wert } + s.normal() * 6).coerceIn(4.0, 96.0); val ok = ja > 50
        if (ok) { p.pos[feld] = (p.pos[feld] + r * 9).coerceIn(-100, 100); s.ich.ansehen = (s.ich.ansehen + 4).coerceAtMost(100.0); s.ich.fachgebiete.merge(feld, 5, Int::plus); s.ich.statistik.merge("antraege", 1, Int::plus); s.ich.werdegang += Chronik(s.tag, "Partei", "Parteitag beschließt deinen Antrag zu ${fe.titel}") } else s.ich.ansehen = (s.ich.ansehen - 1).coerceAtLeast(0.0)
        s.chronik.add(0, Chronik(s.tag, "Partei", "${if (ok) "Beschlossen" else "Abgelehnt"}: Antrag zu ${fe.titel}", "Geheime Abstimmung: ${ja.zahl()} % Ja. ${if (ok) "Das Programm rückt in Richtung „${if (r < 0) fe.links else fe.rechts}“." else "Die Delegierten bleiben bei der bisherigen Linie."}", f)); Medien.partei(s, "${p.kurz}: Parteitag ${if (ok) "ändert Linie bei" else "bestätigt Kurs bei"} ${fe.titel}", "Ein Antrag von ${s.spieler.name} erhielt ${ja.zahl()} % der Stimmen.")
    }

    // ------------------------------------------------------------------ Landeshaushalt
    val LANDESETAT = linkedMapOf("BILDUNG" to 0.36, "SICHERHEIT" to 0.13, "INFRASTRUKTUR" to 0.11, "SOZIALES" to 0.19, "VERWALTUNG" to 0.14, "KLIMA" to 0.07)
    fun etatVolumen(l: LandStand) = l.ew * 6150 / 1e9
    fun etatRahmen(l: LandStand) = l.bip * 0.0035
    /** Neue Verteilung eines Landeshaushalts als Faktoren je Bereich. Der Landtag stimmt ab; Mehrausgaben sind auf 0,35 % des Landes-BIP begrenzt. */
    fun landeshaushalt(s: Spielstand, faktoren: Map<String, Double>): Ergebnis {
        val land = s.spieler.land; val l = s.laender.getValue(land); val j = s.tag.datum.year
        if (!s.darf(Recht.HAUSHALT_LAND)) return Ergebnis(false, Recht.HAUSHALT_LAND.begruendung); if (l.etatJahr == j) return Ergebnis(false, "Der Haushalt $j ist bereits beschlossen."); if (faktoren.keys.any { it !in LANDESETAT } || faktoren.values.any { !it.isFinite() || it !in 0.8..1.2 }) return Ergebnis(false, "Ungültige Ansätze.")
        val mehr = LANDESETAT.entries.sumOf { (k, a) -> a * ((faktoren[k] ?: 1.0) - 1) } * etatVolumen(l); if (mehr > etatRahmen(l) + 1e-6) return Ergebnis(false, "Die Mehrausgaben von ${mehr.zahl(2)} Mrd. € überschreiten den Kreditrahmen von ${etatRahmen(l).zahl(2)} Mrd. €.")
        if (Aktionen.frei(s) < 1 || s.ich.energie < 14) return Ergebnis(false, "Dafür fehlt dir heute Zeit oder Energie."); Aktionen.belege(s, 1); s.ich.energie -= 14
        val pl = s.parlamente.getValue("LT-$land"); val r = s.regierungen.getValue("LT-$land"); val koal = r.parteien.sumOf { p -> ((pl.sitze[p] ?: 0) * (if ((r.vertrauen[p] ?: 60) < 25) 0.6 else 0.98)).toInt() }; val tolerierung = if (koal >= pl.mehrheit) 0 else pl.sitze.entries.filter { it.key !in r.parteien && it.key != "son" }.sumOf { (p, n) -> val nah = r.parteien.minOf { Regieren.abstand(s, p, it) }; if (nah < 34 && r.parteien.none { it in s.parteien.getValue(p).ausschluss }) (n * 0.8).toInt() else 0 }
        val ja = koal + tolerierung; if (ja < pl.mehrheit) { r.zustimmung -= 1.5; return Ergebnis(false, "Der Landtag lehnt den Haushalt ab: $ja von ${pl.mehrheit} nötigen Stimmen.") }
        l.etat.clear(); LANDESETAT.keys.forEach { l.etat[it] = faktoren[it] ?: 1.0 }; l.etatJahr = j; l.schulden += mehr.coerceAtLeast(0.0); r.zustimmung += 0.8; Leben.lerne(s, Attr.STRATEGIE, 8); s.ich.werdegang += Chronik(s.tag, "Gesetz", "Landeshaushalt $j für ${landname(land)}"); s.chronik.add(0, Chronik(s.tag, "Land", "Landeshaushalt $j beschlossen", "$ja von ${pl.gesamt} Stimmen. Mehrausgaben: ${mehr.zahl(2)} Mrd. €.")); return Ergebnis(true, "Der Landtag beschließt den Haushalt mit $ja von ${pl.gesamt} Stimmen.")
    }
    /** Alle übrigen Landesregierungen setzen im Dezember eigene Schwerpunkte nach ihrem Programm. */
    fun landesetats(s: Spielstand) { for ((id, r) in s.regierungen) { if (id == "BT" || r.parteien.isEmpty()) continue; val l = s.laender.getValue(id.drop(3)); if (l.id == s.spieler.land && s.darf(Recht.HAUSHALT_LAND)) continue; val pos = (0 until FELDER).map { f -> r.parteien.map { s.parteien.getValue(it).pos[f] }.average() }; val wunsch = mapOf("BILDUNG" to -pos[4], "SICHERHEIT" to pos[6], "INFRASTRUKTUR" to -pos[13], "SOZIALES" to -pos[1], "VERWALTUNG" to 0.0, "KLIMA" to -pos[10]); val m = LANDESETAT.entries.sumOf { (k, a) -> a * wunsch.getValue(k) }; for (k in LANDESETAT.keys) l.etat[k] = (1 + ((wunsch.getValue(k) - m) / 100 * 0.07).coerceIn(-0.1, 0.1) + s.normal() * 0.008).coerceIn(0.85, 1.15) } }
    fun etatWirkung(l: LandStand, ind: String) = ((l.etat[ind] ?: 1.0) - 1) * 26

    // ------------------------------------------------------------------ Jahresbilanz und Länderrunde
    fun jahr(s: Spielstand) {
        val w = s.wirtschaft; val j = s.tag.datum.year - 1; val alt = w.verlauf.lastOrNull { s.tag - it.tag in 350..400 }?.werte; val st = s.ich.statistik
        if (alt != null) { val r = s.regierungen.getValue("BT"); s.chronik.add(0, Chronik(s.tag, "Bilanz", "Jahresbilanz der Bundesregierung $j", "Wirtschaft ${w.wachstum.vz()} %, Preise ${w.inflation.vz()} %, Arbeitslosigkeit ${w.arbeitslosigkeit.zahl()} % (Vorjahr ${(alt["alq"] ?: w.arbeitslosigkeit).zahl()} %), Schuldenquote ${(w.schuldenGesamt / w.bipNominal * 100).zahl()} % (Vorjahr ${(alt["quote"] ?: 0.0).zahl()} %). ${s.vorlagen.count { it.ebene == Ebene.BUND && it.stufe == VorlagenStufe.IN_KRAFT && it.wirksamAb.takeIf { t -> t > 0 }?.datum?.year == j }} neue Bundesgesetze in Kraft${if (r.ziele.isEmpty()) "" else ", ${r.ziele.count { it.erfuellt }} von ${r.ziele.size} Koalitionszielen erfüllt"}.")) }
        val b = s.ich.buero; val fr = s.personen.values.count { it.kreis == Kreis.POLITIK && Netzwerk.stufe(it) >= Netzwerk.VERTRAUT }
        s.chronik.add(0, Chronik(s.tag, "Bilanz", "Dein Jahr $j", "${s.titel(ICH)}. ${b.erledigt - (st["b:erl"] ?: 0)} Aufgaben erledigt, ${b.verpasst - (st["b:ver"] ?: 0)} liegen geblieben. ${st["gesetze"] ?: 0} durchgesetzte Vorhaben insgesamt, $fr vertraute politische Kontakte.", privat = true)); st["b:erl"] = b.erledigt; st["b:ver"] = b.verpasst
    }
    fun laenderrunde(s: Spielstand) {
        if (!s.hat(AmtTyp.MP) || s.entscheidungen.any { it.art == "laenderrunde" }) return; val i = Ind.entries.filter { it.name in LANDESETAT }.minBy { s.laender.values.map { l -> l.ind.getValue(it.name) }.average() }
        s.entscheidungen += Entscheidung(s.neu("d"), "laenderrunde", "Konferenz der Regierungschefs der Länder", "Die Länder beraten mit dem Bund über ${i.titel}. Bundesweit ist das der schwächste Bereich in Landeshand.", listOf(Option("Gemeinsame Linie aushandeln", hinweis = "Wirkt in allen Ländern, kostet Kraft"), Option("Eigene Interessen durchsetzen", hinweis = "Vorteil für dein Land"), Option("Mehr Geld vom Bund fordern", hinweis = "Entlastet Länder, belastet den Bund")), s.tag + 9, true, ref = i.name, vorgabe = 0, seit = s.tag)
    }
    fun laenderrundeEntscheiden(s: Spielstand, ind: String, opt: Int): String {
        val k = s.spieler.attr[Attr.VERHANDLUNG.ordinal]; Leben.lerne(s, Attr.VERHANDLUNG, 8); Netzwerk.treffeAuf(s, "sitzung", 2) { s.hat(AmtTyp.MP, null, it.id) }
        return when (opt) { 0 -> { s.ich.energie = (s.ich.energie - 10).coerceAtLeast(5); if (s.chance(0.35 + k / 160.0)) { s.laender.values.forEach { it.ind[ind] = (it.ind.getValue(ind) + 1.4).coerceAtMost(97.0) }; s.ich.bekannt = (s.ich.bekannt + 1.2).coerceAtMost(100.0); "Alle sechzehn Länder einigen sich auf gemeinsame Schritte." } else "Es bleibt bei einer Absichtserklärung." }
            1 -> { landInd(s, ind, 2.2); s.regierungen["LT-${s.spieler.land}"]?.let { it.zustimmung += 0.6 }; "Für dein Land springt etwas heraus, andere sind verstimmt." }
            else -> if (s.chance(0.25 + k / 220.0)) { s.wirtschaft.schuldenBund += 1.5; s.laender.values.forEach { it.schulden = (it.schulden - 1.5 * it.ew / 83e6).coerceAtLeast(0.0) }; "Der Bund übernimmt 1,5 Mrd. €." } else "Das Bundesfinanzministerium lehnt ab." }
    }
}
