package de.politican.sim

/**
 * Politisches Netzwerk: Kennenlernen, Zusammenarbeit und Freundschaft.
 *
 * Für alle Personen gelten dieselben Regeln, unabhängig von Partei, Amt und davon, ob ein realer Name dahintersteht.
 * Bei realen Personen des öffentlichen Lebens beschreibt das Spiel Begegnungen nur in neutraler dritter Person und als Simulation.
 * Freundschaft verschafft weder Ämter noch Stimmen noch staatliche Vorteile.
 */
object Netzwerk {
    const val UNBEKANNT = 0; const val BEKANNT = 1; const val BERUFLICH = 2; const val VERTRAUT = 3; const val FREUND = 4
    val STUFEN = listOf("Unbekannt", "Bekannt", "Beruflicher Kontakt", "Vertrauter politischer Kontakt", "Freundschaft")

    /** `persoenlich`: zählt als private Zeit und damit für eine Freundschaft. `treffen`: legt einen Termin an, sonst wirkt der Kontakt sofort.
     * `wer`: "" alle, "nah" Privatleben und vertraute politische Kontakte, "fiktiv" nur erfundene Personen aus dem eigenen Leben. */
    class Kontaktart(val id: String, val titel: String, val text: String, val ab: Int, val slots: Int, val energie: Int, val treffen: Boolean, val persoenlich: Boolean, val sympathie: Int, val vertrauen: Int, val respekt: Int, val arbeit: Int, val kosten: Double = 0.0, val wer: String = "")
    val ARTEN = listOf(
        Kontaktart("anfrage", "Kontakt aufnehmen", "Kurze Vorstellung und Bitte um einen Austausch", UNBEKANNT, 1, 5, false, false, 2, 2, 3, 2),
        Kontaktart("gratulation", "Gratulieren", "Zum neuen Amt oder Mandat", UNBEKANNT, 0, 2, false, false, 4, 1, 2, 0),
        Kontaktart("fachaustausch", "Fachlicher Austausch", "Ein Thema gemeinsam durchgehen", BEKANNT, 1, 8, false, false, 2, 3, 5, 8),
        Kontaktart("arbeitstermin", "Arbeitsgespräch", "Termin im Büro mit Vorlage", BEKANNT, 0, 2, true, false, 3, 4, 5, 9),
        Kontaktart("kaffee", "Auf einen Kaffee einladen", "Ungezwungen, eine Stunde", BEKANNT, 0, 2, true, true, 7, 4, 1, 1, 12.0),
        Kontaktart("projekt", "Gemeinsames Vorhaben", "Zusammen an einer Initiative arbeiten", BERUFLICH, 0, 3, true, false, 4, 6, 6, 14),
        Kontaktart("essen", "Zum Abendessen einladen", "Zeit abseits der Tagesordnung", BERUFLICH, 0, 2, true, true, 8, 6, 1, 0, 65.0),
        Kontaktart("spaziergang", "Spaziergang", "Reden ohne Protokoll", VERTRAUT, 0, 2, true, true, 7, 7, 2, 0),
        Kontaktart("feier", "Zu einer Feier einladen", "Im Kreis deiner Freunde", VERTRAUT, 0, 2, true, true, 9, 6, 1, 0, 40.0),
        Kontaktart("anruf", "Anrufen", "Einfach mal hören, wie es geht", BEKANNT, 0, 2, false, false, 3, 3, 0, 0, wer = "nah"),
        Kontaktart("sport", "Zusammen Sport machen", "Laufen, Rad fahren oder ein Spiel", BEKANNT, 0, 2, true, true, 7, 4, 3, 0, wer = "nah"),
        Kontaktart("kino", "Ins Kino oder Konzert gehen", "Karten besorgst du", BEKANNT, 0, 2, true, true, 8, 3, 0, 0, 34.0, "nah"),
        Kontaktart("kochen", "Zusammen kochen", "Ein Abend in deiner Küche", BERUFLICH, 0, 2, true, true, 8, 5, 0, 0, 22.0, "nah"),
        Kontaktart("spieleabend", "Spieleabend", "Brettspiele und Knabberzeug", BERUFLICH, 0, 2, true, true, 8, 5, 0, 0, 12.0, "nah"),
        Kontaktart("runde", "Freundeskreis einladen", "Mehrere Freunde an einem Tisch", BERUFLICH, 0, 2, true, true, 8, 5, 2, 0, 60.0, "fiktiv"),
        Kontaktart("geschenk", "Eine kleine Freude machen", "Eine Aufmerksamkeit ohne Anlass", BEKANNT, 0, 1, false, false, 6, 3, 0, 0, 25.0, "fiktiv"),
        Kontaktart("tagesausflug", "Tagesausflug", "Ein ganzer Tag unterwegs", VERTRAUT, 0, 4, true, true, 11, 8, 1, 0, 65.0, "nah"),
        Kontaktart("wochenende", "Zusammen wegfahren", "Zwei Tage ohne Termine", FREUND, 0, 4, true, true, 14, 11, 2, 0, 240.0, "fiktiv"),
        Kontaktart("helfen", "Hilfe anbieten", "Bei dem, was gerade ansteht", BEKANNT, 1, 8, false, false, 0, 0, 0, 0, wer = "fiktiv"),
        Kontaktart("anvertrauen", "Etwas anvertrauen", "Was dich gerade beschäftigt", VERTRAUT, 1, 4, false, false, 0, 0, 0, 0, wer = "fiktiv"),
        Kontaktart("vorstellen", "Um eine Vorstellung bitten", "Freunde von Freunden kennenlernen", VERTRAUT, 1, 5, false, false, 0, 0, 0, 0, wer = "fiktiv"),
        Kontaktart("rat", "Um Rat fragen", "Einschätzung zu deiner Laufbahn", BERUFLICH, 1, 4, false, false, 2, 4, 1, 2),
        Kontaktart("widerspruch", "Sachlich widersprechen", "Eine andere Position offen vertreten", BEKANNT, 0, 4, false, false, -2, 1, 5, 2),
        Kontaktart("aussprache", "Aussprache anbieten", "Einen Konflikt klären", BEKANNT, 1, 9, false, false, 6, 7, 3, 0),
    )
    val NACH_ID = ARTEN.associateBy { it.id }
    /** Nur Protokollname, keine eigene Aktion: Begegnungen, die aus Veranstaltungen und gemeinsamer Arbeit entstehen. */
    private val ANLASS = mapOf("empfang" to "Begegnung bei einem Empfang", "parteitag" to "Begegnung am Rand des Parteitags", "sitzung" to "Zusammenarbeit in Sitzung und Ausschuss", "parteiarbeit" to "Gemeinsame Parteiarbeit", "treffen" to "Treffen", "arbeitsgespraech" to "Arbeitsgespräch", "start" to "Startbekanntschaft (Sandbox)", "vorgestellt" to "Vorstellung durch gemeinsame Bekannte", "besuch" to "Einladung angenommen", "geburtstag" to "Geburtstag gefeiert", "ueberraschung" to "Kleine Überraschung", "urlaub" to "Gemeinsamer Urlaub", "infostand" to "Gemeinsam am Infostand")
    private val KURZ = mapOf("kaffee" to "Kaffee getrunken", "essen" to "Zusammen gegessen", "feier" to "Bei dir gefeiert", "sport" to "Zusammen Sport gemacht", "kino" to "Kino oder Konzert", "kochen" to "Zusammen gekocht", "runde" to "Abend in großer Runde", "wochenende" to "Zusammen weggefahren", "anruf" to "Telefoniert", "geschenk" to "Eine kleine Freude gemacht", "rat" to "Rat geholt")
    fun titel(art: String) = KURZ[art] ?: NACH_ID[art]?.titel ?: ANLASS[art] ?: "Begegnung"

    fun stufe(p: Person): Int = p.beziehung?.stufe ?: UNBEKANNT
    fun stufenname(p: Person): String {
        val b = p.beziehung ?: return STUFEN[0]
        return when { b.distanz -> if (b.rivalitaet > 50) "Rivalität" else "Distanz"; b.streit != null -> "Streit"; Bindung.eng(p) && p.kreis != Kreis.FAMILIE -> "Enge Freundschaft"; p.kreis == Kreis.FAMILIE -> "Familie"; p.kreis == Kreis.STAB -> "Dein Team"; p.kreis == Kreis.MEDIEN && b.stufe < VERTRAUT -> "Medienkontakt"; p.kreis != Kreis.POLITIK && b.stufe == VERTRAUT -> "Vertrauter Kontakt"; p.kreis != Kreis.POLITIK && b.stufe == BERUFLICH -> "Guter Kontakt"; else -> STUFEN[b.stufe] }
    }
    /** Wie [stufenname], aber für die Partnerfigur mit dem Stand der Beziehung. */
    fun stand(s: Spielstand, p: Person): String { val ps = s.ich.partnerschaft?.takeIf { it.person == p.id } ?: return stufenname(p); return if (p.beziehung?.streit != null) "Streit" else Leben.standtitel(ps.stufe) }
    /** Politische Übereinstimmung 0..100. Bei realen Personen ist das die modellierte Nähe zum Parteiprogramm. */
    fun einigkeit(s: Spielstand, p: Person) = Kontakte.uebereinstimmung(s, p)

    /** Wie gut zwei Menschen in diesem Spielstand harmonieren. Fester Zufallswert je Spielstand und Person, ohne Bezug zur Partei. */
    fun harmonie(s: Spielstand, p: Person): Int = 45 + ((s.seed * 31 + p.id.hashCode()) * 0x9E3779B97F4A7C15uL.toLong() ushr 40).mod(46L).toInt()

    // ------------------------------------------------------------------ Verfügbarkeit und Zugang
    class Lage(val faktor: Double, val text: String)
    /** Verfügbarkeit folgt aus dem Kalender der Welt, nicht aus einem Würfelwurf. */
    fun verfuegbar(s: Spielstand, p: Person): Lage {
        val d = s.tag.datum; val aemter = s.aemterVon(p.id)
        if (!p.aktiv) return Lage(1.15, "Nicht mehr im Amt, hat mehr Zeit")
        if (p.kreis != Kreis.POLITIK) return Lage(1.0, if (p.woche.isBlank()) "Erreichbar" else "Diese Woche: ${p.woche}")
        val wahl = s.wahltermine.firstOrNull { w -> !w.erledigt && w.tag - s.tag in 0..45 && (w.art == "BT" || w.art == "EP" && aemter.any { it.typ == AmtTyp.MDEP } || w.art == "LT" && w.ref == "LT-${p.land}") }
        if (wahl != null) return Lage(0.55, "Im Wahlkampf bis ${wahl.tag.kurz()}")
        s.bildungen.firstOrNull { b -> (p.partei == b.fuehrung || p.partei in b.partner) && (b.parlament == "BT" && aemter.any { it.typ.rang >= 70 } || b.parlament == "LT-${p.land}" && aemter.any { it.typ in setOf(AmtTyp.MP, AmtTyp.LANDESVORSITZ) }) }?.let { return Lage(0.6, "In Koalitionsverhandlungen") }
        if (aemter.any { it.typ == AmtTyp.KANZLER || it.typ == AmtTyp.MINISTER || it.typ == AmtTyp.VIZEKANZLER }) return Lage(0.7, if (sitzungswoche(s.tag)) "Kabinett und Plenum in dieser Woche" else "Enger Terminplan im Ministerium")
        if (aemter.any { it.typ == AmtTyp.MP }) return Lage(0.75, "Termine der Landesregierung")
        if (d.monthValue == 8 || d.monthValue == 7 && d.dayOfMonth > 12) return Lage(1.15, "Sommerpause, mehr Spielraum")
        if (aemter.any { it.typ == AmtTyp.MDB }) return if (sitzungswoche(s.tag)) Lage(0.85, "Sitzungswoche in Berlin") else Lage(1.05, "Wahlkreiswoche")
        return Lage(1.0, "Gewöhnliche Arbeitswoche")
    }
    /** Modellierter Sitzungskalender: zwei von vier Wochen, ohne Sommerpause und Jahreswechsel. */
    fun sitzungswoche(t: Tag): Boolean { val d = t.datum; return !(d.monthValue == 8 || d.monthValue == 7 && d.dayOfMonth > 12 || d.monthValue == 12 && d.dayOfMonth > 19 || d.monthValue == 1 && d.dayOfMonth < 10) && (t / 7) % 4 < 2 }

    /** Gemeinsame Bekannte, die eine Vorstellung erleichtern. */
    fun empfehler(s: Spielstand, p: Person): List<Person> = s.personen.values.filter { it.id != ICH && it.id != p.id && it.kreis == Kreis.POLITIK && stufe(it) >= BERUFLICH && it.beziehung?.distanz == false && (it.partei != null && it.partei == p.partei || it.land == p.land && s.aemterVon(it.id).any { a -> a.typ.rang >= 42 }) }.sortedByDescending { it.beziehung!!.stufe * 100 + it.beziehung!!.vertrauen }.take(3)

    /** Chance auf eine positive Antwort, aufgeschlüsselt. Dieselben Faktoren gelten für alle Parteien. */
    fun zugang(s: Spielstand, p: Person, art: Kontaktart? = null): List<Faktor> {
        val b = p.beziehung; val rang = s.hauptamt(p.id)?.typ?.rang ?: 12; val ich = s.hauptamt(ICH)?.typ?.rang ?: 0; val f = mutableListOf(Faktor("Grundbereitschaft", 62))
        if (p.kreis == Kreis.POLITIK) {
            f += Faktor("Unterschied der Ämter", -((rang - ich).coerceAtLeast(0) * (if ((b?.stufe ?: 0) >= VERTRAUT) 0.25 else if ((b?.stufe ?: 0) >= BEKANNT) 0.55 else 0.85)).toInt())
            f += Faktor("Dein Netzwerk", (s.ich.netzwerk * 0.3).toInt().coerceAtMost(18)); f += Faktor("Deine Bekanntheit", (s.ich.bekannt * 0.2).toInt().coerceAtMost(14))
            if (p.partei != null && p.partei == s.spieler.partei) f += Faktor("Gleiche Partei", 10)
            if (p.land == s.spieler.land) f += Faktor("Gleiches Land", 7)
            val e = empfehler(s, p); if (e.isNotEmpty() && (b?.stufe ?: 0) < BERUFLICH) f += Faktor("Empfehlung: ${e[0].name}", 6 + e.size * 4)
        }
        b?.let { f += Faktor("Verhältnis: ${stufenname(p)}", it.stufe * 11 + (it.sympathie - 45) / 4); if (it.distanz) f += Faktor("Angespanntes Verhältnis", -30) }
        if (art?.persoenlich == true && (b?.stufe ?: 0) < VERTRAUT) f += Faktor("Persönliche Einladung", if ((b?.sympathie ?: 0) >= 55) -4 else -14)
        val v = verfuegbar(s, p); val sum = f.sumOf { it.wert }.coerceAtLeast(4); f += Faktor(v.text, (sum * (v.faktor - 1)).toInt())
        return f.filter { it.wert != 0 }
    }
    fun chance(f: List<Faktor>): Int = f.sumOf { it.wert }.coerceIn(3, 96)

    fun pause(art: String) = when (art) { "anfrage" -> 21; "gratulation" -> 300; "fachaustausch" -> 9; "rat" -> 30; "widerspruch" -> 25; "aussprache" -> 30; "projekt" -> 45; "feier" -> 90; "essen" -> 24; "spaziergang" -> 14; "anruf" -> 3; "sport", "kino", "kochen" -> 10; "spieleabend" -> 14; "runde" -> 45; "geschenk" -> 60; "tagesausflug" -> 40; "wochenende" -> 150; "helfen" -> 6; "anvertrauen" -> 45; "vorstellen" -> 120; else -> 12 }
    val PRIVATSTUFEN = listOf("Unbekannt", "Bekannt", "Guter Kontakt", "Vertrauter Kontakt", "Freundschaft")
    /** Was auch mit der Partnerfigur über das Profil geht; alles Übrige sind Unternehmungen zu zweit. */
    val PARTNERARTEN = setOf("aussprache", "helfen", "anvertrauen", "anruf", "rat")

    fun hindernis(s: Spielstand, p: Person, a: Kontaktart): String? {
        val b = p.beziehung; val st = b?.stufe ?: 0
        return when {
            p.id == ICH -> "Das bist du selbst."
            p.id == s.ich.partnerschaft?.person && a.id !in PARTNERARTEN -> "Das plant ihr als Paar unter „Zeit zu zweit“."
            a.wer == "nah" && p.kreis == Kreis.POLITIK && st < VERTRAUT -> "Dafür braucht es mindestens die Stufe „${STUFEN[VERTRAUT]}“."
            a.wer == "fiktiv" && !Bindung.nah(s, p) -> "Das passt nur im privaten Umfeld."
            b?.streit != null && a.id != "aussprache" -> "Zwischen euch steht noch ein Streit. Sprecht euch zuerst aus."
            a.id == "helfen" && b?.faden == null -> "Gerade steht nichts an, wobei du helfen könntest."
            a.id == "helfen" && b!!.faden!!.hilfe >= 3 -> "Du hast hier schon alles getan, was du konntest."
            a.id == "runde" && Bindung.runde(s, p).size < 3 -> "Dafür brauchst du mindestens zwei weitere gute Kontakte."
            a.id == "anfrage" && st >= BEKANNT -> "Ihr kennt euch bereits."
            a.id == "gratulation" && s.aemterVon(p.id).none { s.tag - it.seit in 0..75 && it.seit > s.szenario.start } -> "Derzeit gibt es keinen Anlass."
            a.id == "aussprache" && b?.distanz != true && b?.streit == null && (b?.rivalitaet ?: 0) < 30 -> "Zwischen euch gibt es keinen offenen Konflikt."
            a.id != "aussprache" && b?.distanz == true && a.persoenlich -> "Euer Verhältnis ist angespannt. Biete zuerst eine Aussprache an."
            st < a.ab -> "Dafür braucht es mindestens die Stufe „${if (p.kreis == Kreis.POLITIK) STUFEN[a.ab] else PRIVATSTUFEN[a.ab]}“."
            s.termine.any { it.status == "offen" && p.id in it.personen && a.treffen } -> "Ihr habt bereits einen Termin."
            else -> { val l = b?.zuletztJe?.get(a.id); if (l != null && s.tag - l < pause(a.id)) "Lass etwas Zeit vergehen, möglich wieder ab ${(l + pause(a.id)).kurz()}." else if (Aktionen.frei(s) < a.slots) "Heute ist nicht genug Zeit frei." else if (s.ich.energie < a.energie) "Dir fehlt heute die Energie dafür." else if (a.kosten > s.ich.konto) "Dein Konto reicht nicht (${a.kosten.euro()})." else null }
        }
    }

    // ------------------------------------------------------------------ Kontakt durch die Spielfigur
    fun kontakt(s: Spielstand, p: Person, a: Kontaktart): Ergebnis {
        hindernis(s, p, a)?.let { return Ergebnis(false, it) }
        val f = zugang(s, p, a); val b = p.beziehung ?: neu(s, p); b.zuletztJe[a.id] = s.tag
        if (a.slots > 0) Aktionen.belege(s, a.slots); s.ich.energie = (s.ich.energie - a.energie).coerceAtLeast(0)
        val ja = a.id in setOf("widerspruch", "helfen", "anvertrauen", "geschenk", "anruf", "vorstellen") || b.streit != null || s.chance(chance(f) / 100.0)
        if (!ja) {
            val grund = ablehnung(s, p, f); notiz(s, p, "$grund ${if (b.stufe == 0) "Ein neuer Versuch ist in drei Wochen sinnvoll." else ""}".trim(), a.titel); b.absagen++
            if (b.stufe == 0) b.verlauf.add(0, Erinnerung(s.tag, "${a.titel}: keine Zusage", 0))
            return Ergebnis(false, grund, f)
        }
        if (a.treffen) {
            val t = termin(s, p, a, eigen = true); notiz(s, p, "${wer(p)} sagt zu: ${t.titel.substringBefore(" mit ")} am ${t.tag.mitWochentag()}.", a.titel)
            return Ergebnis(true, "Zusage: ${t.titel} am ${t.tag.kurz()}.", f)
        }
        val vorher = b.stufe
        val text = when (a.id) {
            "widerspruch" -> { val e = einigkeit(s, p); val gut = s.spieler.attr[Attr.RHETORIK.ordinal] + b.respekt / 2 + s.normal() * 14 > 62; begegnung(s, p, a.id, 0, if (gut) 1.0 else -0.4); if (gut) "${wer(p)} nimmt deinen Widerspruch ernst. Der Respekt wächst${if (e < 50) ", auch ohne Einigung" else ""}." else "Der Austausch bleibt kühl. ${wer(p)} sieht es anders." }
            "helfen" -> Bindung.helfen(s, p); "anvertrauen" -> Bindung.anvertrauen(s, p); "vorstellen" -> { begegnung(s, p, a.id, 0); Bindung.vorstellen(s, p) }
            "anruf" -> { begegnung(s, p, a.id, 0); s.ich.partnerschaft?.takeIf { it.person == p.id }?.let { it.naehe = (it.naehe + 1).coerceAtMost(100); it.zufrieden = (it.zufrieden + 1).coerceAtMost(100) }; if (p.real) "Ein kurzes, freundliches Telefonat." else Bindung.szene(s, p, "anruf") + Bindung.entdecke(s, p) }
            "geschenk" -> { s.ich.konto -= a.kosten; begegnung(s, p, a.id, 0); "${p.vor} hat damit nicht gerechnet und strahlt." + Bindung.entdecke(s, p) }
            "aussprache" -> if (b.streit != null) { val gut = Bindung.versoehne(s, p, true); Leben.abgleich(s); if (gut) { begegnung(s, p, a.id, 1); "Ihr redet lange und sagt euch auch das Unbequeme. Danach ist es wieder gut." } else "Ihr redet, aber es sitzt noch zu tief. ${wer(p)} braucht mehr Zeit." } else { b.rivalitaet = (b.rivalitaet - 26).coerceAtLeast(0); b.distanz = false; begegnung(s, p, a.id, 1); "Ein offenes Gespräch. Der Ton zwischen euch entspannt sich." }
            "rat" -> { begegnung(s, p, a.id, 0); val x = Attr.entries.filter { it != Attr.GLAUBWUERDIGKEIT }.minBy { s.spieler.attr[it.ordinal] }; Leben.lerne(s, x, 8); "Ein nützlicher Hinweis zu ${x.titel}." }
            "gratulation" -> { begegnung(s, p, a.id, 0); "${wer(p)} dankt für die Glückwünsche." }
            "fachaustausch" -> { begegnung(s, p, a.id, 1); val fe = p.pos.indices.maxBy { kotlin.math.abs(p.pos[it]) * 0.4 + s.themen[it] * 30 }; s.ich.fachgebiete.merge(fe, 2, Int::plus); Leben.lerne(s, Attr.FACHWISSEN, 5); "Ein konzentrierter Austausch über ${Feld.entries[fe].titel}." }
            else -> { begegnung(s, p, a.id, 0); "${wer(p)} ist zu einem Austausch bereit. Ihr seid nun in Kontakt." }
        }
        val neu = if (b.stufe > vorher && vorher > 0) " Neue Stufe: ${STUFEN[b.stufe]}." else ""
        notiz(s, p, text, a.titel); return Ergebnis(true, text + neu, f)
    }

    private fun ablehnung(s: Spielstand, p: Person, f: List<Faktor>): String {
        val v = verfuegbar(s, p); val schlecht = f.minByOrNull { it.wert }
        return when { v.faktor < 0.8 -> "${wer(p)} sagt ab: ${v.text}."; schlecht?.name == "Unterschied der Ämter" -> "Das Büro von ${p.name} hat derzeit keinen freien Termin. Ein größeres Netzwerk oder eine Empfehlung hilft."; schlecht?.name == "Angespanntes Verhältnis" -> "${wer(p)} möchte im Moment Abstand halten."; schlecht?.name == "Persönliche Einladung" -> "${wer(p)} bleibt lieber beim Beruflichen. Lernt euch zuerst besser kennen."; else -> "${wer(p)} hat diesmal keine Zeit." }
    }

    /** Termin am nächsten Tag, an dem beide können. Persönliches abends, Berufliches tagsüber, keine Doppelbelegung. */
    fun termin(s: Spielstand, p: Person, a: Kontaktart, eigen: Boolean): Termin {
        val zeit = if (a.persoenlich) 2 else 1; var t = s.tag + if (a.persoenlich) 2 + s.zufall(6) else 4 + s.zufall(9); if (verfuegbar(s, p).faktor < 0.8) t += 5
        if (a.id in setOf("tagesausflug", "wochenende")) t = t.naechster(5); while (s.termine.any { it.status == "offen" && it.tag == t && it.zeit == zeit } || (!a.persoenlich && !t.arbeitstag)) t++
        val ort = when (a.id) { "kaffee" -> "Café"; "essen" -> "Restaurant"; "spaziergang" -> "Park"; "feier", "kochen", "spieleabend", "runde" -> "Bei dir zu Hause"; "sport" -> "Sportplatz"; "kino" -> "Kino am Markt"; "tagesausflug", "wochenende" -> "Unterwegs"; else -> "Büro" }
        return Termin(s.neu("t"), t, zeit, "${if (a.id == "arbeitstermin") "Arbeitsgespräch" else if (a.id == "projekt") "Gemeinsames Vorhaben" else if (a.id == "essen") "Abendessen" else if (a.id == "kaffee") "Kaffee" else if (a.id == "sport") "Sport" else if (a.id == "kino") "Kino oder Konzert" else if (a.id == "kochen") "Kochabend" else if (a.id == "runde") "Abend mit Freunden" else if (a.id == "wochenende") "Wochenende" else a.titel.removePrefix("Zu einer ").removeSuffix(" einladen")} mit ${p.name}", ort, "kontakt", if (a.id == "runde") Bindung.runde(s, p) else listOf(p.id), privat = a.persoenlich, ref = a.id).also { s.termine += it; if (!eigen) p.zuletzt = s.tag }
    }

    // ------------------------------------------------------------------ Wirkung und Stufen
    fun neu(s: Spielstand, p: Person): Beziehung = p.beziehung ?: Beziehung(38 + s.zwischen(-3, 5), 30 + s.zwischen(-3, 4), 40, 0, 15, 8).also { p.beziehung = it }

    /** Einzige Stelle, an der Begegnungen wirken. `qualitaet` 0..6 aus Vorbereitung; `richtung` negativ bei misslungenem Verlauf. */
    fun begegnung(s: Spielstand, p: Person, art: String, qualitaet: Int = 0, richtung: Double = 1.0) {
        val b = neu(s, p); val a = NACH_ID[art]; val erste = b.seit == 0
        if (erste) { b.seit = s.tag }
        val mal = b.gemeinsam[art] ?: 0; b.gemeinsam[art] = mal + 1; b.begegnungen++; if (a?.persoenlich == true || art in setOf("treffen", "besuch", "geburtstag")) { b.persoenlich++; Bindung.andere(s, p) }; b.zuletztJe["erlebt:$art"] = s.tag
        // Wiederholung nutzt sich ab, Abwechslung trägt weiter. Übereinstimmung hilft, ist aber keine Bedingung.
        val e = einigkeit(s, p); val h = harmonie(s, p); val f = richtung * (0.72 + e / 360.0 + (h - 60) / 200.0 + s.spieler.attr[Attr.EMPATHIE.ordinal] / 500.0) / (1 + mal * 0.05) / enge(s, p) * (if (Bindung.passt(s, p, art)) 1.35 else 1.0)
        fun plus(alt: Int, x: Double, decke: Int) = if (x >= 0) (alt + (x * (1.12 - alt / decke.toDouble()).coerceIn(0.08, 1.0) + s.zufall(100) / 100.0).toInt()).coerceIn(0, maxOf(decke, alt)) else (alt + x.toInt()).coerceIn(0, 100)
        val sy = a?.sympathie ?: 3; val ve = a?.vertrauen ?: 2; val re = a?.respekt ?: 2; val ar = a?.arbeit ?: 4
        b.sympathie = plus(b.sympathie, (sy + qualitaet * 0.5) * f, 74 + h / 4); b.vertrauen = plus(b.vertrauen, (ve + qualitaet * 0.4) * f, 94); b.respekt = plus(b.respekt, (re + qualitaet * 0.6) * f, 96); b.arbeit = plus(b.arbeit, (ar + qualitaet * 0.5) * f, 98)
        b.einig = e; p.zuletzt = s.tag; b.verlauf.add(0, Erinnerung(s.tag, titel(art), if (richtung < 0) -3 else if (a?.persoenlich == true) 5 else 3)); while (b.verlauf.size > 24) b.verlauf.removeAt(b.verlauf.lastIndex)
        pruefeStufe(s, p)
    }

    /** Zeit für enge Beziehungen ist begrenzt: Wer viele Vertraute hat, kommt mit neuen langsamer voran. */
    fun vertraute(s: Spielstand) = s.personen.values.count { it.kreis == Kreis.POLITIK && it.id != ICH && stufe(it) >= VERTRAUT }
    private fun enge(s: Spielstand, p: Person) = if (p.kreis != Kreis.POLITIK) 1.0 else 1 + (vertraute(s) - 3).coerceAtLeast(0) * 0.25

    class Bedingung(val text: String, val ist: Int, val soll: Int) { val erfuellt get() = ist >= soll }
    /** Bedingungen der nächsten Stufe, so auch in der Oberfläche sichtbar. */
    fun bedingungen(s: Spielstand, p: Person): List<Bedingung> {
        val b = p.beziehung ?: return listOf(Bedingung("Erste Begegnung", 0, 1)); val tage = if (b.seit == 0) 0 else s.tag - b.seit
        if (p.kreis != Kreis.POLITIK) return if (b.stufe >= FREUND) emptyList() else listOf(Bedingung("Begegnungen", b.begegnungen, 2 + b.stufe * 2), Bedingung("Sympathie", b.sympathie, 44 + b.stufe * 6), Bedingung("Vertrauen", b.vertrauen, 38 + b.stufe * 7))
        return when (b.stufe) {
            UNBEKANNT -> listOf(Bedingung("Erste Begegnung", b.begegnungen, 1))
            BEKANNT -> listOf(Bedingung("Begegnungen", b.begegnungen, 3), Bedingung("Arbeitsbeziehung", b.arbeit, 14), Bedingung("Respekt", b.respekt, 44))
            BERUFLICH -> listOf(Bedingung("Begegnungen", b.begegnungen, 6), Bedingung("Verschiedene Anlässe", b.gemeinsam.size, 3), Bedingung("Vertrauen", b.vertrauen, 52), Bedingung("Respekt", b.respekt, 50), Bedingung("Tage seit Kennenlernen", tage, 90))
            VERTRAUT -> listOf(Bedingung("Persönliche Treffen", b.persoenlich, 4), Bedingung("Sympathie", b.sympathie, 68), Bedingung("Vertrauen", b.vertrauen, 66), Bedingung("Tage seit Kennenlernen", tage, 300))
            else -> emptyList()
        }
    }
    internal fun pruefeStufe(s: Spielstand, p: Person) {
        val b = p.beziehung ?: return; if (b.distanz && b.sympathie > 32 && b.rivalitaet < 35) b.distanz = false
        if (b.stufe >= FREUND || b.distanz || b.streit != null || p.id == s.ich.partnerschaft?.person || !bedingungen(s, p).all { it.erfuellt }) return
        b.stufe++
        if (b.stufe >= VERTRAUT && p.kreis == Kreis.POLITIK) { val t = if (b.stufe == FREUND) "Freundschaft mit ${p.name}" else "Vertrauter Kontakt: ${p.name}"; s.chronik.add(0, Chronik(s.tag, "Kontakt", t, if (p.real) "Teil deiner simulierten Geschichte, keine Aussage über die reale Person." else "", privat = b.stufe == FREUND)); s.ich.werdegang += Chronik(s.tag, "Kontakt", t); p.merke(s.tag, "Aus Zusammenarbeit wurde Vertrauen", 10) }
        if (p.kreis != Kreis.POLITIK && b.stufe in BERUFLICH..VERTRAUT) b.verlauf.add(0, Erinnerung(s.tag, "Neue Stufe: ${PRIVATSTUFEN[b.stufe]}", 4))
        if (b.stufe == FREUND) { if (p.kreis != Kreis.POLITIK) s.chronik.add(0, Chronik(s.tag, "Privat", "Freundschaft mit ${p.name}", "", privat = true)); s.ich.zufrieden = (s.ich.zufrieden + 6).coerceAtMost(100); notiz(s, p, "Aus vielen Begegnungen ist in diesem Spielstand eine Freundschaft geworden.", "") }
    }

    /** Monatliche Entwicklung: Kontakte brauchen Pflege, Freundschaften halten länger. */
    fun monat(s: Spielstand) {
        for (p in s.personen.values) {
            val b = p.beziehung ?: continue; if (p.id == ICH || p.kreis == Kreis.FAMILIE || p.kreis == Kreis.STAB || p.id == s.ich.partnerschaft?.person) continue
            val ruhe = s.tag - p.zuletzt; val frist = when (b.stufe) { FREUND -> 200; VERTRAUT -> 150; else -> 120 }
            if (ruhe > frist) { val x = if (b.stufe == FREUND) 1 else 2; if (b.sympathie > 45) b.sympathie -= x; if (b.vertrauen > 42 && s.chance(0.6)) b.vertrauen -= x; if (b.arbeit > 8) b.arbeit -= x }
            if (b.rivalitaet > 60 || b.sympathie < 18) b.distanz = true
            // Rückstufung mit Abstand zur Aufstiegsschwelle, damit Stufen nicht flackern.
            if (b.stufe == FREUND && (b.sympathie < 54 || b.vertrauen < 50) || b.stufe == VERTRAUT && (b.vertrauen < 38 || b.respekt < 34)) { b.stufe--; b.verlauf.add(0, Erinnerung(s.tag, "Der Kontakt hat sich abgekühlt", -2)); if (p.kreis == Kreis.POLITIK) notiz(s, p, "Euer Kontakt ist seltener geworden.", "") }
            b.einig = einigkeit(s, p)
        }
    }

    // ------------------------------------------------------------------ Ereignisse der Welt
    /** Parteiwechsel der Spielfigur: frühere und neue Parteifreunde reagieren in jeder Partei gleich. Freundschaften überstehen ihn meist. */
    fun parteiwechsel(s: Spielstand, alt: String?, neu: String?) {
        if (alt == neu) return
        for (p in s.personen.values) { val b = p.beziehung ?: continue; if (p.kreis != Kreis.POLITIK || p.partei == null) continue
            if (alt != null && p.partei == alt) { val m = if (b.stufe == FREUND) 0.4 else 1.0; b.vertrauen = (b.vertrauen - (14 * m).toInt()).coerceAtLeast(5); b.sympathie = (b.sympathie - (9 * m).toInt()).coerceAtLeast(5); b.loyalitaet = (b.loyalitaet - 12).coerceAtLeast(0); b.verlauf.add(0, Erinnerung(s.tag, "Du hast die gemeinsame Partei verlassen", -4)) }
            else if (neu != null && p.partei == neu) { b.vertrauen = (b.vertrauen + 5).coerceAtMost(100); b.verlauf.add(0, Erinnerung(s.tag, "Ihr gehört nun derselben Partei an", 3)) } }
    }

    private fun maske(s: Spielstand, p: Person) = p.id != ICH && p.kreis == Kreis.POLITIK && p.aktiv && p.id != s.ich.partnerschaft?.person
    /** Begegnung auf einer Veranstaltung. Wer kommt, hängt von Ebene, Land und Partei ab. */
    fun treffeAuf(s: Spielstand, art: String, anzahl: Int, filter: (Person) -> Boolean = { true }): List<Person> {
        val r = s.rangstufe(); val decke = when (r) { 0, 1 -> 62; 2 -> 72; 3 -> 78; else -> 100 }
        val l = s.personen.values.filter { maske(s, it) && filter(it) }.mapNotNull { p -> val rang = s.hauptamt(p.id)?.typ?.rang ?: 10; if (rang > decke && !(art == "parteitag" && p.partei == s.spieler.partei)) null else p to (rang * 0.4 + (if (p.land == s.spieler.land) 26 else if (r < 4) -20 else 0) + (if (p.partei == s.spieler.partei) 8 else 0) + (if (p.beziehung == null) 10 else 0) - (if (s.tag - p.zuletzt < 60) 25 else 0) + s.zufall(46)) }
            .sortedByDescending { it.second }.take(anzahl).map { it.first }
        l.forEach { begegnung(s, it, art) }; return l
    }

    /** Eigene Initiative der Kontakte: höchstens eine Nachricht je Woche, Anlass aus dem Spielzustand. */
    fun woche(s: Spielstand) {
        val offen = s.personen.values.filter { p -> p.kreis == Kreis.POLITIK && p.id != ICH && stufe(p) >= BERUFLICH && p.beziehung?.distanz == false && s.tag - (p.beziehung?.meldung ?: 0) > 34 }
        if (offen.isEmpty()) return
        val meinAmt = s.aemterVon(ICH).filter { s.tag - it.seit in 1..14 && it.typ.rang >= 24 }.maxByOrNull { it.typ.rang }
        if (meinAmt != null) offen.filter { stufe(it) >= VERTRAUT || it.partei == s.spieler.partei }.maxByOrNull { it.beziehung!!.stufe * 100 + it.beziehung!!.sympathie }?.let { p -> if ("glueck:${meinAmt.typ}:${meinAmt.ref}" !in s.story.marken) { s.story.marken["glueck:${meinAmt.typ}:${meinAmt.ref}"] = s.tag; meldung(s, p, if (p.real) "${p.name} gratuliert zum neuen Amt." else "Glückwunsch zum neuen Amt! Das hast du dir erarbeitet."); return } }
        if (!s.chance(0.42)) return
        val p = offen.maxByOrNull { val b = it.beziehung!!; b.sympathie * 0.5 + b.stufe * 14 + (s.tag - it.zuletzt).coerceAtMost(180) * 0.25 + (verfuegbar(s, it).faktor - 1) * 60 + s.zufall(30) } ?: return
        if (verfuegbar(s, p).faktor < 0.65) return
        val b = p.beziehung!!; val lang = s.tag - p.zuletzt > 45
        if (b.stufe >= VERTRAUT && lang && s.termine.none { it.status == "offen" && p.id in it.personen }) { val a = NACH_ID.getValue(if (b.stufe == FREUND) s.waehle(listOf("essen", "spaziergang", "kaffee")) else "kaffee"); s.entscheidungen += Entscheidung(s.neu("d"), "einladung", "Einladung von ${p.name}", if (p.real) "(Simulation) ${p.name} schlägt ein Treffen vor: ${a.text.replaceFirstChar { it.lowercase() }}." else "${p.vor} fragt, ob ihr euch mal wieder seht: ${a.text.replaceFirstChar { it.lowercase() }}.", listOf(Option("Zusagen"), Option("Absagen")), s.tag + 6, false, ref = "${p.id}|${a.id}", person = p.id, vorgabe = 1, seit = s.tag); b.meldung = s.tag; return }
        val e = einigkeit(s, p)
        meldung(s, p, if (p.real) when { e < 42 && s.chance(0.5) -> "${p.name} widerspricht einer deiner Positionen, sachlich und ohne Schärfe."; b.gemeinsam.containsKey("projekt") -> "${p.name} bedankt sich für die Zusammenarbeit am gemeinsamen Vorhaben."; else -> "${p.name} erkundigt sich nach deiner Arbeit und schlägt vor, in Kontakt zu bleiben." }
            else when { e < 42 && s.chance(0.5) -> "Bei deiner letzten Position sehe ich es anders. Lass uns darüber reden."; b.gemeinsam.containsKey("projekt") -> "Danke noch einmal für die Zusammenarbeit. Das hat etwas gebracht."; else -> "Wie läuft es bei dir? Wir haben uns eine Weile nicht gesprochen." })
    }
    private fun meldung(s: Spielstand, p: Person, t: String) { p.beziehung!!.meldung = s.tag; notiz(s, p, t, "") }
    fun einladung(s: Spielstand, ref: String, ja: Boolean): String {
        val (id, art) = ref.split("|"); val p = s.personen[id] ?: return "Die Einladung ist nicht mehr aktuell."; val a = NACH_ID.getValue(art); val b = neu(s, p)
        if (ja) { val t = termin(s, p, a, false); return "${t.titel} am ${t.tag.mitWochentag()}." }
        b.absagen++; b.sympathie = (b.sympathie - 1).coerceAtLeast(0); return "Du sagst freundlich ab. ${wer(p)} hat Verständnis."
    }

    /** Reale Personen erhalten keine erfundene wörtliche Rede, nur eine als Simulation gekennzeichnete Notiz. */
    fun wer(p: Person) = if (p.kreis == Kreis.POLITIK) p.name else p.vor
    private fun notiz(s: Spielstand, p: Person, t: String, anlass: String) {
        val th = s.threads.getOrPut(p.id) { Thread(p.id) }; if (anlass.isNotBlank()) th.neu(s.tag, true, anlass, hinweis = true)
        th.neu(s.tag, false, if (p.real) "(Simulation) $t" else t, hinweis = p.real || anlass.isNotBlank()); if (anlass.isBlank()) th.ungelesen++; th.archiviert = false; th.optionen = Kontakte.standardoptionen(s, p)
    }

    // ------------------------------------------------------------------ Kontaktbuch und Suche
    /** Ein Treffer im Kontaktbuch. `person` ist gesetzt, wenn die Person im Spielstand lebt; sonst stammt der Eintrag aus dem Katalog. */
    class Eintrag(val id: String, val name: String, val partei: String?, val land: String, val funktion: String, val person: Person?)
    val GRUPPEN = linkedMapOf("bund" to "Bundesregierung", "land" to "Landesregierungen", "partei" to "Parteiführungen", "bt" to "Bundestag", "kommune" to "Kommunal")
    private fun gruppe(s: Spielstand, p: Person): Set<String> { val r = HashSet<String>(); for (a in s.aemterVon(p.id)) when (a.typ) { AmtTyp.KANZLER, AmtTyp.VIZEKANZLER, AmtTyp.MINISTER, AmtTyp.STAATSSEKRETAER -> r += "bund"; AmtTyp.MP, AmtTyp.LANDESMINISTER -> r += "land"; AmtTyp.PARTEIVORSITZ, AmtTyp.GENERALSEKRETAER, AmtTyp.BUNDESVORSTAND, AmtTyp.LANDESVORSITZ, AmtTyp.FRAKTIONSVORSITZ -> r += "partei"; AmtTyp.MDB, AmtTyp.BTPRAESIDENT, AmtTyp.BTVIZE, AmtTyp.AUSSCHUSSVORSITZ -> r += "bt"; AmtTyp.BUERGERMEISTER, AmtTyp.GEMEINDERAT -> r += "kommune"; else -> Unit }; return r }

    fun suche(s: Spielstand, text: String = "", partei: String? = null, land: String? = null, gruppe: String? = null, max: Int = 80): List<Eintrag> {
        val worte = text.lowercase().split(" ").filter { it.isNotBlank() }; val r = ArrayList<Eintrag>()
        for (p in s.personen.values) { if (p.id == ICH || p.kreis != Kreis.POLITIK || partei != null && p.partei != partei || land != null && p.land != land || gruppe != null && gruppe !in gruppe(s, p)) continue
            val t = s.titel(p.id); val h = "${p.name} $t ${s.aemterVon(p.id).joinToString(" ") { s.amtstitel(it) }} ${landname(p.land)} ${p.partei?.let { s.parteien[it]?.kurz } ?: ""}".lowercase(); if (worte.all { it in h }) r += Eintrag(p.id, p.name, p.partei, p.land, t, p) }
        r.sortWith(compareByDescending<Eintrag> { stufe(it.person!!) }.thenByDescending { s.hauptamt(it.id)?.typ?.rang ?: 0 }.thenBy { it.name })
        if (r.size < max && s.szenario.modus != Modus.FIKTIV && (gruppe == null || gruppe == "bt")) for (m in Katalog.abgeordnete(s)) { if (r.size >= max) break
            if (Katalog.VORSATZ + m.person in s.personen || partei != null && m.partei != partei || land != null && m.land != land) continue; val d = Daten.personen.getValue(m.person); val t = Katalog.funktion(s, m)
            if (worte.all { it in "${d.name} $t ${landname(m.land)} ${m.partei?.let { x -> s.parteien[x]?.kurz } ?: ""}".lowercase() }) r += Eintrag(Katalog.VORSATZ + m.person, d.name, m.partei, m.land, t, null) }
        return r.take(max)
    }
    fun wichtigste(s: Spielstand, max: Int = 60): List<Person> = s.personen.values.filter { it.id != ICH && it.beziehung != null && (it.aktiv || stufe(it) >= BERUFLICH) }.sortedWith(compareByDescending<Person> { it.beziehung!!.favorit }.thenByDescending { stufe(it) * 100 + it.beziehung!!.gesamt }).take(max)

    /** Nächste sinnvolle Gelegenheit, abgeleitet aus Kalender, gemeinsamem Amt und Wartezeiten. */
    fun gelegenheit(s: Spielstand, p: Person): String {
        s.termine.filter { it.status == "offen" && p.id in it.personen && it.tag >= s.tag }.minByOrNull { it.tag }?.let { return "${it.tag.kurz()}: ${it.titel}" }
        val m = ARTEN.filter { hindernis(s, p, it) == null && it.id !in setOf("widerspruch", "gratulation") }
        if (hindernis(s, p, NACH_ID.getValue("gratulation")) == null) return "Heute: Gratulieren, neues Amt"
        if (stufe(p) == UNBEKANNT) { val e = empfehler(s, p); if (e.isNotEmpty()) return "Vorstellung über ${e[0].name}"; if (p.partei == s.spieler.partei && p.partei != null) s.parteien[p.partei]?.let { if (it.naechsterParteitag > s.tag && it.naechsterParteitag - s.tag < 400) return "Parteitag am ${it.naechsterParteitag.kurz()}" }; if (s.hat(AmtTyp.MDB) && s.hat(AmtTyp.MDB, "BT", p.id)) return "Nächste Sitzungswoche"; return if (m.any { it.id == "anfrage" }) "Kontaktanfrage oder politischer Empfang" else "Politischer Empfang" }
        return m.lastOrNull { it.persoenlich }?.titel ?: m.firstOrNull()?.titel ?: "In einigen Tagen wieder"
    }

    /** Für Spielstände vor Schema 2: Stufe aus dem bisherigen Verhältnis ableiten, nichts wird schlechter gestellt. */
    fun ableiten(s: Spielstand) { for (p in s.personen.values) { val b = p.beziehung ?: continue; if (b.stufe > 0) continue; val n = p.gedaechtnis.size; b.stufe = if (p.kreis == Kreis.FAMILIE || p.kreis == Kreis.PRIVAT && b.gesamt >= 42) FREUND else if (p.real) BEKANNT else when { b.gesamt >= 66 -> VERTRAUT; b.gesamt >= 46 -> BERUFLICH; else -> BEKANNT }; b.begegnungen = 1 + b.stufe * 2 + n; b.seit = (s.tag - 60 * b.stufe).coerceAtLeast(1); b.arbeit = (b.respekt * 0.5).toInt(); b.distanz = b.rivalitaet > 60; b.einig = einigkeit(s, p) } }
}
