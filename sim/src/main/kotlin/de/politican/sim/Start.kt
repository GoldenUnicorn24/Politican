package de.politican.sim

import java.util.UUID

class Beruf(val id: String, val titel: String, val gehalt: Double, val stunden: Int, val plus: Attr, val netz: Double = 3.0)

val BERUFE = listOf(
    Beruf("lehre", "Lehrkraft", 4900.0, 2, Attr.RHETORIK, 5.0), Beruf("pflege", "Pflegefachkraft", 3700.0, 2, Attr.EMPATHIE), Beruf("jura", "Juristin / Jurist", 6200.0, 2, Attr.VERHANDLUNG, 5.0),
    Beruf("it", "Softwareentwicklung", 5700.0, 2, Attr.STRATEGIE), Beruf("handwerk", "Handwerksmeister/in", 4300.0, 2, Attr.ORGANISATION, 6.0), Beruf("verwaltung", "Verwaltung", 4100.0, 2, Attr.FACHWISSEN, 4.0),
    Beruf("journalismus", "Journalismus", 4200.0, 2, Attr.MEDIEN, 6.0), Beruf("polizei", "Polizeidienst", 4200.0, 2, Attr.BELASTBARKEIT), Beruf("betrieb", "Eigener Betrieb", 5200.0, 2, Attr.FUEHRUNG, 7.0),
    Beruf("wissenschaft", "Wissenschaft", 4800.0, 2, Attr.FACHWISSEN), Beruf("sozial", "Soziale Arbeit", 3800.0, 2, Attr.EMPATHIE, 5.0), Beruf("landwirtschaft", "Landwirtschaft", 3600.0, 2, Attr.BELASTBARKEIT, 5.0),
    Beruf("mitarbeit", "Mitarbeit in einem Abgeordnetenbüro", 3900.0, 2, Attr.STRATEGIE, 9.0), Beruf("studium", "Studium", 1100.0, 1, Attr.FACHWISSEN, 4.0), Beruf("teilzeit", "Teilzeitstelle", 2200.0, 1, Attr.ORGANISATION), Beruf("ohne", "Ohne Beschäftigung", 1150.0, 0, Attr.EMPATHIE, 1.0),
)
val BILDUNGSWEGE = listOf("Hauptschulabschluss", "Mittlerer Abschluss", "Abgeschlossene Ausbildung", "Meister oder Fachschule", "Hochschulabschluss", "Promotion")
val CHARAKTERZUEGE = listOf("besonnen", "ehrgeizig", "humorvoll", "direkt", "diplomatisch", "neugierig", "pflichtbewusst", "spontan", "zurückhaltend", "herzlich", "skeptisch", "ausdauernd")
val HOBBYS = listOf("Laufen", "Kochen", "Lesen", "Musik", "Wandern", "Fotografie", "Fußball", "Garten", "Theater", "Radfahren", "Schach", "Reisen", "Segeln", "Handwerken")
val WERTE = listOf("Gerechtigkeit", "Freiheit", "Sicherheit", "Nachhaltigkeit", "Tradition", "Leistung", "Solidarität", "Toleranz", "Heimat", "Fortschritt")
val STARTWEGE = linkedMapOf(
    "buerger" to ("Interessierte Privatperson" to "Noch keine Parteibindung. Du entscheidest später."), "mitglied" to ("Einfaches Parteimitglied" to "Vor Kurzem eingetreten, noch wenig bekannt."),
    "jugend" to ("Nachwuchsorganisation" to "Gut vernetzt unter Jüngeren, wenig Rückhalt bei Älteren."), "mitarbeit" to ("Mitarbeit im Parteibüro" to "Kennt Abläufe und Menschen, wenig Bekanntheit."),
    "kommunal" to ("Kommunalpolitik" to "Ein Sitz im Rat deiner Gemeinde."), "erfahren" to ("Frühere politische Erfahrung" to "Mehr Ansehen, mehr Erwartungen."), "gruendung" to ("Eigene Partei gründen" to "Kleines Team, wenig Mittel, eigenes Programm."),
)

class ParteiEntwurf(
    val name: String, val kurz: String, val slogan: String, val farbe: Long, val pos: IntArray, val prioritaeten: List<Int>, val beitrag: Int, val satzung: Satzung, val hauptsitz: String,
    val logo: String? = null, val wappen: Int = 0, val profil: String = "", val gruenderteam: List<String> = emptyList(),
)

class PartnerEntwurf(
    val vor: String, val nach: String, val geb: Tag, val geschlecht: Geschlecht, val beruf: String, val zuege: List<String>, val hobbys: List<String>, val werte: List<String>, val stufe: String,
    val geschichte: String = "", val foto: String? = null, val look: Int = 1, val haltung: String = "unpolitisch", val partei: String? = null, val herkunft: String = "",
)

class NeuesSpiel(
    val szenario: Szenario, val seed: Long, val vor: String, val nach: String, val geb: Tag, val geschlecht: Geschlecht, val gemeinde: String, val staatsangehoerigkeit: String = "deutsch", val herkunft: String = "",
    val beruf: String = "verwaltung", val bildung: String = BILDUNGSWEGE[2], val attr: IntArray = IntArray(10) { 45 }, val pos: IntArray = IntArray(14), val zuege: List<String> = emptyList(), val interessen: List<String> = emptyList(),
    val werte: List<String> = emptyList(), val look: Int = 1, val foto: String? = null, val startweg: String = "mitglied", val partei: String? = null, val eigenePartei: ParteiEntwurf? = null,
    val romantik: Boolean = true, val partner: PartnerEntwurf? = null, val konto: Double = 6000.0, val erspartes: Double = 10000.0, val wohnung: String = "zwei", val familienstand: String = "ledig", val uuid: String = "", val bekannte: List<String> = emptyList(),
    val frei: Boolean = false, val wissen: IntArray = IntArray(FELDER),
) {
    fun pruefe(): String? = when {
        vor.isBlank() || nach.isBlank() -> "Bitte Vor- und Nachnamen eingeben."
        geb.plusJahre(18) > szenario.start -> "Die Spielfigur muss zum Startdatum mindestens 18 Jahre alt sein."
        geb.plusJahre(95) < szenario.start -> "Bitte ein plausibles Geburtsdatum wählen."
        Inhalt.gemeinden.none { it.id == gemeinde } -> "Bitte einen Wohnort wählen."
        startweg != "buerger" && startweg != "gruendung" && partei == null -> "Für diesen Startweg brauchst du eine Partei."
        startweg == "gruendung" && eigenePartei == null -> "Bitte lege zuerst deine Partei an."
        eigenePartei != null && (eigenePartei.name.isBlank() || eigenePartei.kurz.isBlank()) -> "Die Partei braucht Namen und Kürzel."
        partner != null && partner.geb.plusJahre(18) > szenario.start -> "Partnerinnen und Partner müssen mindestens 18 Jahre alt sein."
        partner != null && (partner.vor.isBlank()) -> "Bitte einen Namen für die Partnerin oder den Partner eingeben."
        szenario.start < tag(1990, 1, 1) || szenario.start > tag(2100, 12, 31) -> "Bitte ein Startdatum zwischen 1990 und 2100 wählen."
        attr.any { it !in 0..100 } || wissen.any { it !in 0..100 } -> "Werte liegen zwischen 0 und 100."
        !frei && attr.sum() > 510 -> "Mehr als 510 Punkte gibt es nur im freien Modus."
        else -> null
    }
}

object Personal {
    fun fiktiv(s: Spielstand, partei: String?, land: String, alter: IntRange = 28..66, kreis: Kreis = Kreis.POLITIK, guete: Int = 45, gemeinde: String? = null): Person {
        val g = if (s.chance(0.5)) Geschlecht.W else Geschlecht.M
        var vor: String; var nach: String; var versuch = 0
        do { vor = s.waehle(if (g == Geschlecht.W) Inhalt.vorW else Inhalt.vorM); nach = s.waehle(Inhalt.nachnamen); versuch++ } while (versuch < 12 && s.personen.values.any { it.nach == nach && it.vor == vor })
        val a = s.zwischen(alter.first, alter.last)
        val basis = partei?.let { s.parteien[it]?.pos } ?: IntArray(14)
        val p = Person(
            s.neu("n"), vor, nach, s.tag - a * 365 - s.zwischen(0, 364) - a / 4, g, false, s.waehle(Inhalt.berufe), partei, land,
            IntArray(10) { (guete + s.normal() * 13).toInt().coerceIn(12, 95) }, IntArray(14) { (basis[it] + s.normal() * 16).toInt().coerceIn(-100, 100) },
            (45 + s.normal() * 20).toInt().coerceIn(5, 98), (62 + s.normal() * 14).toInt().coerceIn(10, 98), (65 + s.normal() * 10).toInt().coerceIn(20, 95), (s.zufallLong() ushr 33).toInt(),
            kreis = kreis, ziel = s.waehle(Inhalt.haltungen), fluegel = partei?.let { s.zufall(s.parteien[it]?.fluegel?.size ?: 1) } ?: 0, bekannt = (guete / 4 + s.normal() * 5).toInt().coerceIn(1, 60), gemeinde = gemeinde,
        )
        s.personen[p.id] = p
        return p
    }
    fun kenne(s: Spielstand, p: Person, symp: Int = 45, vertr: Int = 38): Beziehung = p.beziehung ?: Beziehung(symp + s.zwischen(-8, 8), vertr + s.zwischen(-8, 8), 40 + s.zwischen(-8, 10), s.zwischen(0, 12), 25).also { p.beziehung = it; p.zuletzt = s.tag; it.seit = s.tag; it.begegnungen = 1; it.stufe = if (p.kreis == Kreis.FAMILIE || p.kreis == Kreis.PRIVAT && symp >= 48) Netzwerk.FREUND else if (p.kreis == Kreis.STAB || p.kreis == Kreis.BERUF) Netzwerk.BERUFLICH else Netzwerk.BEKANNT }
}

object Start {
    /** Amtliche Sitzverteilung der Bundestagswahl vom 23.02.2025. */
    val SITZE_2025 = mapOf("cdu" to 164, "csu" to 44, "afd" to 152, "spd" to 120, "gru" to 85, "lin" to 64, "ssw" to 1)
    /** Erstellt einen vollständigen Spielstand. Reihenfolge und Seed bestimmen das Ergebnis eindeutig. */
    fun neu(n: NeuesSpiel): Spielstand {
        n.pruefe()?.let { throw IllegalArgumentException(it) }
        val sz = n.szenario; val lage = Daten.lage(sz.datensatz); val ds = lage.id
        val versatz = versatz(lage, sz.start); val basisTag = lage.stichtag.plusJahre(versatz)
        val g = Inhalt.gemeinden.first { it.id == n.gemeinde }
        val fiktiv = sz.modus == Modus.FIKTIV
        val idMap = if (fiktiv) Inhalt.fiktivparteien.mapValues { it.value[1] } else emptyMap()
        // Eine Partei ohne fiktives Gegenstück zählt in der fiktiven Welt zu den Sonstigen.
        fun pid(x: String) = if (fiktiv && x !in idMap) "son" else idMap[x] ?: x
        val parteiDaten = Inhalt.parteien.filter { it.ab <= ds && (!fiktiv || it.id in idMap) }
        val ichPerson = Person(ICH, n.vor.trim(), n.nach.trim(), n.geb, n.geschlecht, false, BERUFE.firstOrNull { it.id == n.beruf }?.titel ?: n.beruf, null, g.land, n.attr.copyOf(), n.pos.copyOf(), 70, 60, 70, n.look, foto = n.foto, gemeinde = g.id)
        BERUFE.firstOrNull { it.id == n.beruf }?.let { b -> ichPerson.attr[b.plus.ordinal] = (ichPerson.attr[b.plus.ordinal] + 6).coerceAtMost(maxOf(90, ichPerson.attr[b.plus.ordinal])) }
        val b = BERUFE.firstOrNull { it.id == n.beruf } ?: BERUFE.last()
        val spieler = Spieler(n.staatsangehoerigkeit, n.herkunft, g.id, b.id, n.bildung, b.stunden, b.gehalt, n.zuege.toMutableList(), n.interessen.toMutableList(), n.werte.toMutableList(),
            konto = n.konto, erspartes = n.erspartes, wohnung = Leben.wohnung(n.wohnung, g.name), netzwerk = b.netz, romantik = n.romantik)
        val parteien = LinkedHashMap<String, Partei>()
        for (d in parteiDaten) {
            val f = Inhalt.fiktivparteien[d.id].takeIf { fiktiv }
            val frueher = !fiktiv && d.gruendung > basisTag && versatz == 0
            parteien[pid(d.id)] = Partei(pid(d.id), f?.get(2) ?: d.kurz, f?.get(3) ?: d.name, f?.let { 0xFF000000 or it[4].toLong(16) } ?: d.farbe, d.gruendung, d.mitglieder.getValue(ds), d.kasse, d.pos.copyOf(),
                if (fiktiv) "Fiktive Partei. Programmatik und Werte sind frei modelliert." else d.profil, if (fiktiv) listOf("Zentrum", "Reformkreis") else d.fluegel, aktiv = !frueher,
                naechsterParteitag = basisTag + 150 + d.id.hashCode().mod(400))
        }
        if (sz.unvereinbarkeit) {
            // Öffentlich erklärte Koalitionsausschlüsse zum Startdatum; in der Sandbox abschaltbar.
            val afd = pid("afd"); for (x in listOf("cdu", "csu", "spd", "gru", "fdp", "lin", "fw", "ssw", "bsw", "tge").filter { x -> parteiDaten.any { it.id == x } }) { parteien[pid(x)]!!.ausschluss += afd; parteien[afd]!!.ausschluss += pid(x) }
            for (x in listOf("cdu", "csu")) { parteien[pid(x)]!!.ausschluss += pid("lin"); parteien[pid("lin")]!!.ausschluss += pid(x) }
        }
        val recht = if (ds == 2024) Wahlrecht(630, 5.0, 3, false, "Bundeswahlgesetz in der Fassung vom Juni 2023: 630 Sitze, Zweitstimmendeckung, keine Grundmandatsklausel. Verfahren beim Bundesverfassungsgericht anhängig.")
        else Wahlrecht(630, 5.0, 3, true, "Bundeswahlgesetz mit Maßgabe des Bundesverfassungsgerichts vom 30.07.2024: 630 Sitze, Zweitstimmendeckung, Grundmandatsklausel gilt fort.")
        val s = Spielstand(uuid = n.uuid.ifBlank { UUID(n.seed, n.seed * 31 + n.vor.hashCode()).toString() }, titel = "${n.vor} ${n.nach}", szenario = sz, tag = basisTag, seed = n.seed, rng = n.seed, ich = spieler,
            personen = linkedMapOf(ICH to ichPerson), parteien = parteien, aemter = mutableListOf(), parlamente = linkedMapOf(), regierungen = linkedMapOf(), wahlrecht = recht,
            wirtschaft = Oekonomie.start(ds, sz, basisTag, versatz == 0), laender = linkedMapOf(), gemeinden = linkedMapOf(), welt = Aussen.start(ds, sz, basisTag), wehr = Wehrwesen.start(ds))
        // Parlamente
        fun sitze(m: Map<String, Int>): MutableMap<String, Int> { val r = LinkedHashMap<String, Int>(); m.forEach { (k, v) -> r.merge(pid(k), v, Int::plus) }; return r }
        fun v(t: Tag) = t.plusJahre(versatz)
        // Zusammensetzung aus den Stammdaten des Bundestages, damit Sitzverteilung und Personenkatalog übereinstimmen.
        val bt = Daten.bundestag(lage.stichtag).entries.sortedByDescending { it.value }.associate { it.key to it.value }
        val neuerBt = ds >= 202505
        s.parlamente["BT"] = Parlament("BT", "Deutscher Bundestag", Ebene.BUND, null, sitze(bt), v(if (neuerBt) tag(2025, 2, 23) else tag(2021, 9, 26)), v(if (ds == 2024) tag(2025, 9, 28) else if (ds == 2025) tag(2025, 2, 23) else tag(2029, 2, 25)).naechsterSonntag(), 4, 630)
        s.parlamente["EP"] = Parlament("EP", "Europäisches Parlament (deutsche Sitze)", Ebene.EU, null, sitze(if (ds == 2024) mapOf("cdu" to 23, "csu" to 6, "gru" to 21, "spd" to 16, "afd" to 9, "lin" to 5, "fdp" to 5, "fw" to 2, "son" to 9) else mapOf("cdu" to 23, "csu" to 6, "afd" to 15, "spd" to 14, "gru" to 12, "bsw" to 6, "fdp" to 5, "lin" to 3, "fw" to 3, "son" to 9)),
            v(if (ds == 2024) tag(2019, 5, 26) else tag(2024, 6, 9)), v(if (ds == 2024) tag(2024, 6, 9) else tag(2029, 6, 10)).naechsterSonntag(), 5, 96)
        for (l in Inhalt.landtage.filter { ds in it.jahre }) {
            s.parlamente["LT-${l.land}"] = Parlament("LT-${l.land}", landtagsname(l.land), Ebene.LAND, l.land, sitze(l.sitze), v(l.wahl), v(l.naechste).naechsterSonntag(), l.periode, l.groesse)
            s.regierungen["LT-${l.land}"] = Regierung("LT-${l.land}", l.regierung.map(::pid).filter { it != "son" }.toMutableList(), v(l.wahl), geplantAb = if (l.geplantAb > 0) v(l.geplantAb) else 0, geplant = l.geplant.map(::pid))
            s.laender[l.land] = Oekonomie.land(l, ds)
        }
        val koalition = when { ds == 2024 -> listOf("spd", "gru", "fdp"); ds == 2025 -> listOf("spd", "gru"); else -> listOf("cdu", "csu", "spd") }
        s.regierungen["BT"] = Regierung("BT", koalition.map(::pid).toMutableList(), v(if (neuerBt) tag(2025, 5, 6) else tag(2021, 12, 8)), koalition.associate { pid(it) to if (it == "fdp") 38 else if (ds == 202612) 54 else if (neuerBt) 66 else 58 }.toMutableMap(),
            when (ds) { 2024 -> 27.0; 2025 -> 24.0; 202505 -> 40.0; else -> 28.0 }, vertragsname = if (fiktiv) "Koalitionsvertrag" else if (neuerBt) "Verantwortung für Deutschland" else "Mehr Fortschritt wagen")
        if (ds == 2025) { s.parlamente["BT"]!!.aufgeloest = true }
        for (d in Inhalt.gemeinden) s.gemeinden[d.id] = Gemeinde(d.id, d.land, d.name, d.ew, d.wk, d.ew * 380.0, d.ew * 1500.0, Ind.entries.associate { i -> i.name to (s.wirtschaft.ind.getValue(i.name) + s.laender.getValue(d.land).sensibel.getOrDefault(i.name, 0.0) + (d.name.hashCode() + i.ordinal * 7919).mod(13) - 6).coerceIn(10.0, 90.0) }.toMutableMap())
        // Wählerbasis
        val vorlage = if (fiktiv) Inhalt.fiktivparteien.entries.associate { it.value[1] to it.key } else emptyMap()
        val umfr = parteiDaten.associate { pid(it.id) to (sz.umfragen[pid(it.id)] ?: it.umfrage.getValue(ds).coerceAtLeast(0.02)) }.let { m -> val sum = m.values.sum(); m.mapValues { it.value / sum * 100 } }
        Waehler.kalibriere(s, umfr, vorlage); Waehler.aktualisiere(s)
        for (l in Inhalt.landtage.filter { ds in it.jahre }) for ((p, x) in l.prozent) {
            val bund = s.stand.getValue(l.land)[pid(p)] ?: continue
            // Landtagswahlen folgen teilweise eigenen Mustern (Amtsbonus, regionale Themen).
            s.regionalbonus["${l.land}:${pid(p)}"] = (0.45 * kotlin.math.ln((x + 0.5) / (bund + 0.5))).coerceIn(-0.8, 0.8)
        }
        for (p in parteien.values) for (l in Waehler.laender) if (Waehler.tritAn(p, l) || !p.aktiv) { p.orga[l] = (30 + 12 * kotlin.math.ln(1 + p.mitglieder / 4000.0) + s.zwischen(-6, 6)).toInt().coerceIn(3, 95); p.zugelassen += l }
        personal(s, lage, versatz, fiktiv, ::pid)
        for (l in Inhalt.landtage.filter { ds in it.jahre && it.verhandlung.isNotEmpty() }) laufendeBildung(s, l, ::pid)
        for ((id, p) in s.parlamente) Wahlen.setzeTermin(s, id, p.naechste)
        for (d in Inhalt.gemeinden) if (d.id == g.id) { val erste = generateSequence(v(d.wahl)) { it.plusJahre(5) }.first { it > basisTag }.naechsterSonntag(); Wahlen.kommunalparlament(s, s.gemeinden.getValue(d.id), erste) }
        val bp = generateSequence(v(tag(2027, 2, 14))) { it.plusJahre(5) }.first { it > basisTag }.naechsterSonntag()
        s.wahltermine += Wahltermin(s.neu("w"), "BP", "BP", bp, "Bundesversammlung", bp - 60)
        s.wahltermine.sortBy { it.tag }
        ichEinrichten(s, n, g)
        historischeWahlen(s, ds, versatz, ::pid)
        if (ds == 202612) beschlossenerHaushalt(s)
        Medien.eroeffnung(s)
        repeat(3) { Waehler.umfrage(s) }
        val letzte = s.umfragen.toList(); s.umfragen.clear(); letzte.forEachIndexed { i, u -> s.umfragen += Umfrage(basisTag - 5 - i * 9, u.institut, u.werte, u.n, u.ebene) }
        // Am Stichtag selbst zeigt das Spiel den belegten Mittelwert, erst danach simulierte Umfragen.
        if (!fiktiv && versatz == 0 && sz.umfragen.isEmpty()) s.umfragen.add(0, Umfrage(basisTag, "Mittel veröffentlichter Umfragen", umfr.mapValues { it.value.r1() }, 0))
        // Individueller Starttag: Die Welt läuft vom Stichtag bis zum gewählten Tag modelliert vor. Das ist Alternativgeschichte, keine spätere Tatsache.
        if (sz.start > basisTag) { val m = Spiel(s); while (s.tag < sz.start) m.vorlauf(); s.entscheidungen.clear(); s.ich.stress = 20; s.ich.energie = 85; s.ich.konto = n.konto; s.ich.erspartes = n.erspartes }
        Kontakte.begruessung(s)
        return s
    }

    fun landtagsname(l: String) = when (l) { "HH" -> "Hamburgische Bürgerschaft"; "HB" -> "Bremische Bürgerschaft"; "BE" -> "Abgeordnetenhaus von Berlin"; else -> "Landtag " + landname(l) }

    /** Jahre, um die eine Ausgangslage verschoben wird. Null, solange der Start höchstens [Daten.VORLAUF_MAX] Tage nach dem Stichtag liegt. */
    fun versatz(lage: Startlage, start: Tag): Int {
        if (start >= lage.stichtag && start - lage.stichtag <= Daten.VORLAUF_MAX) return 0
        var v = start.datum.year - lage.stichtag.datum.year; if (lage.stichtag.plusJahre(v) > start) v--; return v
    }

    /** Am Stichtag laufende Koalitionsverhandlungen; der Ausgang wird simuliert, nicht vorweggenommen. */
    private fun laufendeBildung(s: Spielstand, l: LandtagDaten, pid: (String) -> String) {
        val id = "LT-${l.land}"; s.regierungen.getValue(id).geschaeftsfuehrend = true
        val b = Regierungsbildung(id, s.tag - 60, "verhandlung", pid(l.verhandlung[0]), mutableListOf(), naechste = s.tag + 18)
        Regieren.setzePartner(s, b, l.verhandlung.drop(1).map(pid)); b.verlauf += "Koalitionsverhandlungen laufen am Stichtag."; s.bildungen += b
    }

    /** Der am 27.11.2026 beschlossene Bundeshaushalt 2027 tritt im Spiel zum Jahreswechsel in Kraft. */
    private fun beschlossenerHaushalt(s: Spielstand) {
        val alt = s.wirtschaft.haushalt; val plan = Daten.kennzahlen.filterKeys { it.startsWith("plan27:") }.entries.associate { it.key.drop(7) to it.value.werte.getValue(202612) }
        val belegt = alt.ausgaben.keys.filter { it in plan }; val offen = alt.ausgaben.keys - belegt.toSet()
        val rest = plan.getValue("summe") - plan.getValue("zinsen") - belegt.sumOf { plan.getValue(it) }; val f = rest / offen.sumOf { alt.ausgaben.getValue(it) }
        val h = Haushalt(alt.jahr + 1, alt.ausgaben.mapValues { (k, v) -> plan[k] ?: (v * f).r1() }.toMutableMap(), plan.getValue("zinsen"), plan.getValue("steuern"), plan.getValue("sonstige"), 0.0); h.nka = (-h.saldo).r1()
        val r = s.regierungen.getValue("BT").parteien
        s.vorlagen += Vorlage(s.neu("v"), "haushalt", "Bundeshaushalt ${h.jahr}", Ebene.BUND, "BT", s.inhaber(AmtTyp.MINISTER, "finanzen")?.id ?: "", r.first(), 100, "", s.tag - 150, VorlagenStufe.IN_KRAFT, haushalt = h, wirksamAb = tag(h.jahr, 1, 1)).also { it.verlauf += "Vor Beginn deiner Laufbahn vom Bundestag beschlossen." }
    }

    private fun personal(s: Spielstand, lage: Startlage, versatz: Int, fiktiv: Boolean, pid: (String) -> String) {
        val t = s.tag
        fun amt(typ: AmtTyp, ref: String, p: Person) { s.aemter += Amt(typ, ref, p.id, t) }
        val stichtag = lage.stichtag
        for ((id, aemter) in Daten.aemterAm(stichtag).groupBy { it.person }) {
            val d = Daten.personen.getValue(id)
            val p = if (fiktiv) Personal.fiktiv(s, aemter[0].partei?.let(pid)?.takeIf { it != "son" }, d.land.ifBlank { "BE" }, 38..64, guete = 58) else Katalog.anlegen(s, d, aemter[0].partei, stichtag, versatz)
            if (Daten.mandat(id, stichtag) != null) amt(AmtTyp.MDB, "BT", p)
            for (a in aemter) {
                val typ = a.funktion.substringBefore(":"); val ref = a.funktion.substringAfter(":", "")
                when (typ) {
                    "MDB" -> Unit
                    "MDEP" -> amt(AmtTyp.MDEP, "EP", p)
                    "PARTEIVORSITZ", "GENERALSEKRETAER" -> if (pid(ref) in s.parteien && pid(ref) != "son") amt(AmtTyp.valueOf(typ), pid(ref), p)
                    "LANDESVORSITZ" -> ref.split(":").let { amt(AmtTyp.LANDESVORSITZ, pid(it[0]) + ":" + it[1], p) }
                    "FRAKTIONSVORSITZ", "PGF", "FRAKTIONSVORSTAND" -> ref.split(":").let { r -> amt(AmtTyp.valueOf(typ), r[0] + ":" + (if (fiktiv && r[1] == "union") "vunion" else pid(r[1])), p) }
                    else -> s.aemter += Amt(AmtTyp.valueOf(typ), ref, p.id, t, if (typ == "LANDESMINISTER") a.titel else "")
                }
            }
        }
        // Parteispitzen, Landesverbände und Landesregierungen mit fiktiven Personen ergänzen.
        for (p in s.parteien.values) if (p.id != "son") {
            if (s.inhaber(AmtTyp.PARTEIVORSITZ, p.id) == null) amt(AmtTyp.PARTEIVORSITZ, p.id, Personal.fiktiv(s, p.id, if (p.id == "ssw" || p.id == "nfw") "SH" else "BY", 40..62, guete = 56))
            if (s.inhaber(AmtTyp.GENERALSEKRETAER, p.id) == null) amt(AmtTyp.GENERALSEKRETAER, p.id, Personal.fiktiv(s, p.id, s.waehle(Waehler.laender), 32..58, guete = 54))
            repeat(3) { amt(AmtTyp.BUNDESVORSTAND, p.id, Personal.fiktiv(s, p.id, s.waehle(Waehler.laender), guete = 52)) }
            for (l in Waehler.laender) if (Waehler.tritAn(p, l) || !p.aktiv) {
                if (s.inhaber(AmtTyp.LANDESVORSITZ, "${p.id}:$l") == null) amt(AmtTyp.LANDESVORSITZ, "${p.id}:$l", Personal.fiktiv(s, p.id, l, 34..63, guete = 50))
            }
        }
        for ((id, r) in s.regierungen) if (id != "BT") {
            val l = id.drop(3)
            if (s.inhaber(AmtTyp.MP, l) == null) amt(AmtTyp.MP, l, Personal.fiktiv(s, r.parteien[0], l, 45..63, guete = 60))
            if (s.aemter.count { it.typ == AmtTyp.LANDESMINISTER && it.ref.startsWith("$l:") } < 4) landeskabinett(s, r, l)
            for (pa in s.parlamente.getValue(id).sitze.keys) if (pa != "son" && s.inhaber(AmtTyp.FRAKTIONSVORSITZ, "$id:$pa") == null) amt(AmtTyp.FRAKTIONSVORSITZ, "$id:$pa", s.inhaber(AmtTyp.LANDESVORSITZ, "$pa:$l")?.takeIf { s.aemterVon(it.id).none { a -> a.typ.art == "regierung" } } ?: Personal.fiktiv(s, pa, l, guete = 50))
        }
        for (r in listOf("SPRECHER")) for (p in listOf("spd", "cdu", "gru", "fdp", "lin", "afd").map(pid).filter { (s.parlamente.getValue("BT").sitze[it] ?: 0) > 30 }.take(5)) repeat(3) { val x = Personal.fiktiv(s, p, s.waehle(Waehler.laender), guete = 50); amt(AmtTyp.MDB, "BT", x); amt(AmtTyp.valueOf(r), "${s.zufall(14)}:$p", x) }
        for (m in Medien.REDAKTIONEN) { val x = Personal.fiktiv(s, null, "BE", 28..60, Kreis.MEDIEN, 55); x.beruf = "Redaktion „${m.name}“"; x.ziel = m.id }
    }

    fun landeskabinett(s: Spielstand, r: Regierung, l: String) {
        val res = LANDESRESSORTS.keys.toList()
        for ((i, x) in res.withIndex()) if (s.aemter.none { it.typ == AmtTyp.LANDESMINISTER && it.ref == "$l:$x" }) {
            if (x == "soziales" || x == "gesundheit" && l in setOf("SL", "HB", "HH")) continue
            val partei = if (i == 0 || r.parteien.size == 1) r.parteien[(i + 1) % r.parteien.size] else r.parteien[i % r.parteien.size]
            s.aemter += Amt(AmtTyp.LANDESMINISTER, "$l:$x", Personal.fiktiv(s, partei, l, 36..62, guete = 52).id, s.tag)
        }
    }

    private fun ichEinrichten(s: Spielstand, n: NeuesSpiel, g: GemeindeDaten) {
        val ich = s.ich; val p = s.spieler
        val erf = when (n.startweg) { "erfahren" -> 26 to 16.0; "jugend" -> 22 to 9.0; "mitarbeit" -> 24 to 12.0; "kommunal" -> 30 to 11.0; "mitglied" -> 14 to 5.0; else -> 8 to 3.0 }
        ich.ansehen = erf.first.toDouble(); ich.netzwerk += erf.second; ich.bekannt = if (n.startweg in setOf("kommunal", "erfahren")) 6.0 else 1.5
        ich.hobbys += n.interessen.filter { it in HOBBYS }
        ich.werdegang += Chronik(n.geb, "Leben", "Geboren", n.herkunft)
        ich.werdegang += Chronik((n.geb.plusJahre(22)).coerceAtMost(s.tag), "Beruf", BERUFE.firstOrNull { it.id == n.beruf }?.titel ?: n.beruf, n.bildung)
        if (n.startweg == "gruendung" && n.eigenePartei != null) Parteiwesen.gruenden(s, n.eigenePartei, true)
        else if (n.partei != null && n.startweg != "buerger") {
            val pa = s.parteien[n.partei]?.takeIf { it.aktiv } ?: s.parteien.values.first { it.aktiv && Waehler.tritAn(it, g.land) }
            p.partei = if (pa.id == "cdu" && g.land == "BY") "csu" else if (pa.id == "csu" && g.land != "BY") "cdu" else pa.id
            ich.parteistatus = "mitglied"; ich.eintritt = when (n.startweg) { "mitglied" -> s.tag - 40; "jugend" -> s.tag - 900; else -> s.tag - 2200 }
            ich.werdegang += Chronik(ich.eintritt, "Partei", "Eintritt in die Partei", s.parteien.getValue(p.partei!!).name)
            Parteiwesen.ortsverband(s)
            if (n.startweg == "kommunal") { Wahlen.kommunalparlament(s, s.gemeinden.getValue(g.id), null); s.aemter += Amt(AmtTyp.GEMEINDERAT, g.id, ICH, s.tag - 500) }
            if (n.startweg == "jugend") ich.fachgebiete[Feld.BILDUNG.ordinal] = 20
        }
        s.freierModus = n.frei; if (n.frei) n.wissen.forEachIndexed { k, v -> if (v > 0) ich.fachgebiete[k] = v.coerceAtMost(100) }
        Leben.umfeld(s)
        n.partner?.let { Leben.partnerAnlegen(s, it) }
        // Startbekanntschaften gibt es nur in der Sandbox; sie bleiben als solche gekennzeichnet.
        if (s.szenario.modus == Modus.SANDBOX) for (id in n.bekannte.take(5)) Katalog.hole(s, id)?.let { x -> x.beziehung = Beziehung(48, 42, 48, 0, 20, 10, arbeit = 16, stufe = Netzwerk.BERUFLICH, seit = s.tag - 200, begegnungen = 3, startbekannt = true, einig = Netzwerk.einigkeit(s, x)).also { b -> b.verlauf += Erinnerung(s.tag, Netzwerk.titel("start"), 2) }; x.zuletzt = s.tag }
        // Sandbox: höheres Startamt nur auf ausdrücklichen Wunsch.
        when (s.szenario.startamt) {
            "MDL" -> s.aemter += Amt(AmtTyp.MDL, g.land, ICH, s.tag)
            "MDB" -> s.aemter += Amt(AmtTyp.MDB, "BT", ICH, s.tag)
            "MINISTER" -> { s.aemter += Amt(AmtTyp.MDB, "BT", ICH, s.tag); Regieren.ernenne(s, "wirtschaft", ICH, still = true) }
            "PARTEIVORSITZ" -> p.partei?.let { x -> s.aemter.removeAll { it.typ == AmtTyp.PARTEIVORSITZ && it.ref == x }; s.aemter += Amt(AmtTyp.PARTEIVORSITZ, x, ICH, s.tag) }
            "KANZLER" -> { p.partei?.let { x ->
                s.aemter.removeAll { it.typ == AmtTyp.KANZLER }; s.aemter += Amt(AmtTyp.MDB, "BT", ICH, s.tag); s.aemter += Amt(AmtTyp.KANZLER, "", ICH, s.tag)
                val r = s.regierungen.getValue("BT"); val pl = s.parlamente.getValue("BT"); val alt = r.parteien.toList()
                if (x !in r.parteien) { val k = Regieren.koalitionen(s, pl).firstOrNull { x in it.first }?.first ?: fraktionsparteien(s.fraktion(x)).filter { (pl.sitze[it] ?: 0) > 0 }.ifEmpty { listOf(x) }; r.parteien.clear(); r.parteien += x; r.parteien += k.filter { it != x } }
                else { r.parteien.remove(x); r.parteien.add(0, x) }
                r.seit = s.tag; r.geschaeftsfuehrend = false; r.ziele.clear(); r.vertragsname = ""; r.vertrauen.clear(); r.parteien.forEach { r.vertrauen[it] = 68 }
                s.aemter.removeAll { it.typ == AmtTyp.VIZEKANZLER || it.typ == AmtTyp.STAATSSEKRETAER || it.typ == AmtTyp.MINISTER && (s.personen[it.person]?.partei !in r.parteien || alt != r.parteien.toList()) }; Regieren.kabinettFuellen(s) } }
        }
        if (s.szenario.startamt.isNotBlank()) { ich.bekannt = 45.0; ich.ansehen = 60.0; ich.netzwerk = 45.0; ich.arbeitszeit = 0; ich.beruf = "politik" }
    }

    private fun historischeWahlen(s: Spielstand, ds: Int, versatz: Int, pid: (String) -> String) {
        fun proz(m: Map<String, Int>): Map<String, Double> { val g = m.values.sum().toDouble(); val r = LinkedHashMap<String, Double>(); m.forEach { (k, v) -> r.merge(pid(k), v / g * 100, Double::plus) }; return r.mapValues { it.value.r2() } }
        fun sitze(m: Map<String, Int>): Map<String, Int> { val r = LinkedHashMap<String, Int>(); m.forEach { (k, v) -> r.merge(pid(k), v, Int::plus) }; return r }
        fun bundestagswahl(id: String, wk: List<WkDaten>, tag: Tag, sitzeEcht: Map<String, Int>, vor: Wahlergebnis?, hinweis: String, mandat: (Int) -> Boolean): Wahlergebnis {
            val ges = HashMap<String, Int>(); wk.forEach { k -> k.zweit.forEach { (p, v) -> ges.merge(p, v, Int::plus) } }
            val dir = HashMap<String, Int>()
            val erg = wk.map { k -> val e = proz(k.erst); val o = e.entries.sortedByDescending { it.value }; dir.merge(o[0].key, 1, Int::plus); WkErgebnis(k.nr, e.filterValues { it > 1.5 }, proz(k.zweit).filterValues { it > 1.5 }, o[0].key, mandat(k.nr), (o[0].value - o[1].value).r1()) }
            val lae = wk.groupBy { it.land }.mapValues { (_, ks) -> val m = HashMap<String, Int>(); ks.forEach { k -> k.zweit.forEach { (p, v) -> m.merge(p, v, Int::plus) } }; proz(m) }
            return Wahlergebnis(id, "BT", "Bundestagswahl ${tag.datum.year}", tag.plusJahre(versatz), ges.entries.groupBy({ pid(it.key) }, { it.value.toLong() }).mapValues { it.value.sum() }, proz(ges), sitze(sitzeEcht), vor?.prozent.orEmpty(), vor?.sitze.orEmpty(), (wk.sumOf { it.waehler.toDouble() } / wk.sumOf { it.wb.toDouble() } * 100).r1(), lae, erg, dir, hinweis = hinweis, real = true)
        }
        val w21 = bundestagswahl("h_bt21", Inhalt.wahlkreise, tag(2021, 9, 26), mapOf("spd" to 206, "cdu" to 152, "csu" to 45, "gru" to 118, "fdp" to 92, "afd" to 83, "lin" to 39, "ssw" to 1), null, "Amtliches Ergebnis, umgerechnet auf die Wahlkreise 2025 (Bundeswahlleiterin). Sitzverteilung nach damaligem Recht (736 Sitze).") { true }
        s.wahlen += w21
        if (ds >= 202505) {
            val mitSitz = Daten.bt25.filter { it.sitz }.map { it.nr }.toSet()
            s.wahlen += bundestagswahl("h_bt25", Daten.wahlkreise(ds), tag(2025, 2, 23), SITZE_2025, w21, "Endgültiges amtliches Ergebnis (Bundeswahlleiterin). 630 Sitze; ${299 - mitSitz.size} Wahlkreissiege blieben ohne Zweitstimmendeckung.") { it in mitSitz }
            w21.wahlkreise = emptyList()
        }
        for (l in Inhalt.landtage.filter { ds in it.jahre }) s.wahlen += Wahlergebnis("h_${l.land}", "LT-${l.land}", landtagsname(l.land) + " " + l.wahl.datum.year, l.wahl.plusJahre(versatz), emptyMap(), l.prozent.mapKeys { pid(it.key) }, sitze(l.sitze), emptyMap(), emptyMap(), 0.0, hinweis = "Gerundetes amtliches Ergebnis; Parteien unter der Hürde teilweise zusammengefasst. Sitze einschließlich späterer Fraktionswechsel bis zum Stichtag.", real = true)
        s.wahlen.sortByDescending { it.tag }
    }
}
