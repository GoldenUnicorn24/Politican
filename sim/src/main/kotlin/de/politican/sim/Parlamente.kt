package de.politican.sim

import kotlin.math.exp

object Parlamente {
    val AUSSCHUESSE = linkedMapOf("haushalt" to "Haushalt", "arbeit" to "Arbeit und Soziales", "inneres" to "Inneres", "wirtschaft" to "Wirtschaft", "verteidigung" to "Verteidigung", "aussen" to "Auswärtiges", "bildung" to "Bildung", "gesundheit" to "Gesundheit", "verkehr" to "Verkehr", "umwelt" to "Umwelt", "europa" to "Europa", "recht" to "Recht und Verbraucherschutz", "finanzen" to "Finanzen", "digital" to "Digitales", "forschung" to "Forschung und Technologie", "landwirtschaft" to "Landwirtschaft", "bauen" to "Bauen und Wohnen", "entwicklung" to "Wirtschaftliche Zusammenarbeit", "menschenrechte" to "Menschenrechte", "petition" to "Petitionen", "sport" to "Sport und Ehrenamt", "tourismus" to "Tourismus", "kultur" to "Kultur und Medien", "wahlpruefung" to "Wahlprüfung")

    fun module(v: Vorlage): List<Massnahme> = module(v.massnahme)
    fun module(ids: String): List<Massnahme> = ids.split("+").mapNotNull { Inhalt.massnahmeNachId[it] }
    fun kosten(v: Vorlage): Double = module(v).sumOf { it.kosten } * v.skala / 100.0

    fun konstituiere(s: Spielstand, id: String) {
        val pl = s.parlamente.getValue(id); val typ = if (id == "BT") AmtTyp.MDB else AmtTyp.MDL; val ref = if (id == "BT") "BT" else pl.land!!
        val fraks = pl.sitze.filter { it.key != "son" && it.value > 0 }.keys.map { if (id == "BT") s.fraktion(it) else it }.distinct()
        s.aemter.filter { it.typ in setOf(AmtTyp.FRAKTIONSVORSITZ, AmtTyp.FRAKTIONSVORSTAND, AmtTyp.PGF) && it.ref.startsWith("$id:") }.forEach { a -> if (a.ref.substringAfter(":") !in fraks || !(s.hat(typ, ref, a.person) || id != "BT" && a.person != ICH)) { if (a.person == ICH) Karriere.verliere(s, a, "Neue Wahlperiode") else s.aemter.remove(a) } }
        for (f in fraks) if (s.inhaber(AmtTyp.FRAKTIONSVORSITZ, "$id:$f") == null) {
            val n = s.personen.values.filter { it.partei in fraktionsparteien(f) && it.id != ICH && it.aktiv && (id == "BT" || it.land == pl.land) && s.aemterVon(it.id).none { a -> a.typ.art == "regierung" } && it.alter(s.tag) < 66 }.maxByOrNull { it.attr[Attr.FUEHRUNG.ordinal] + it.bekannt + s.zufall(20) } ?: Personal.fiktiv(s, fraktionsparteien(f).first(), pl.land ?: "BE", guete = 56)
            s.aemter += Amt(AmtTyp.FRAKTIONSVORSITZ, "$id:$f", n.id, s.tag); if (!s.hat(typ, ref, n.id)) s.aemter += Amt(typ, ref, n.id, s.tag)
        }
        if (id == "BT") {
            for (p in pl.sitze.keys.filter { it != "son" }) if (s.aemter.count { it.typ == AmtTyp.MDB && s.personen[it.person]?.partei == p } < 5) repeat(3) { s.aemter += Amt(AmtTyp.MDB, "BT", Personal.fiktiv(s, p, if (p == "csu" || p == "avu") "BY" else s.waehle(Waehler.laender.filter { l -> Waehler.tritAn(s.parteien.getValue(p), l) }), guete = 50).id, s.tag) }
            // Die stärkste Fraktion stellt üblicherweise das Präsidium.
            val st = pl.sitze.entries.groupBy { s.fraktion(it.key) }.mapValues { e -> e.value.sumOf { it.value } }.filterKeys { it != "son" }.maxBy { it.value }.key
            val alt = s.aemter.firstOrNull { it.typ == AmtTyp.BTPRAESIDENT }
            if (alt == null || !s.hat(AmtTyp.MDB, "BT", alt.person) || s.fraktion(s.personen[alt.person]?.partei ?: "") != st) {
                if (alt != null) { if (alt.person == ICH) Karriere.verliere(s, alt, "Neue Mehrheitsverhältnisse") else s.aemter.remove(alt) }
                val ich = s.hat(AmtTyp.MDB) && s.fraktion(s.spieler.partei ?: "") == st && s.ich.ansehen > 78 && s.ich.glaub > 68 && !s.hat(AmtTyp.PARTEIVORSITZ)
                if (ich) s.entscheidungen += Entscheidung(s.neu("d"), "btpraesident", "Vorschlag: Bundestagspräsidium", "Deine Fraktion will dich für das Präsidium des Bundestages vorschlagen. Das Amt verlangt Zurückhaltung im Parteienstreit.", listOf(Option("Zur Wahl stellen"), Option("Ablehnen")), s.tag + 6, true, vorgabe = 1, seit = s.tag)
                val n = s.personen.values.filter { it.id != ICH && s.hat(AmtTyp.MDB, "BT", it.id) && s.fraktion(it.partei ?: "") == st && s.aemterVon(it.id).none { a -> a.typ.rang > 70 } }.maxByOrNull { it.attr[Attr.GLAUBWUERDIGKEIT.ordinal] + s.zufall(15) } ?: Personal.fiktiv(s, fraktionsparteien(st).first(), "BE", 45..64, guete = 62)
                s.aemter += Amt(AmtTyp.BTPRAESIDENT, "", n.id, s.tag)
            }
        }
    }

    // ------------------------------------------------------------ Gesetzgebung
    fun einbringen(s: Spielstand, massnahmen: String, ebene: Ebene, parlament: String, skala: Int, finanz: String, initiator: String, partei: String, titel: String? = null, laufzeit: Int = 0, regierung: Boolean = false, haushalt: Haushalt? = null, einsatz: String? = null): Vorlage {
        val ms = module(massnahmen)
        val v = Vorlage(s.neu("v"), massnahmen, titel ?: ms.firstOrNull()?.titel ?: "Vorlage", ebene, parlament, initiator, partei, skala, finanz, s.tag, zustimmungspflichtig = ebene == Ebene.BUND && ms.any { it.zustimmung } && haushalt == null && einsatz == null, haushalt = haushalt, einsatz = einsatz, ich = initiator == ICH, laufzeitJahre = laufzeit)
        v.stufe = if (regierung && ebene == Ebene.BUND) VorlagenStufe.KABINETT else VorlagenStufe.ENTWURF
        v.naechste = s.tag + if (haushalt != null) 10 else if (einsatz != null) 5 else if (ebene == Ebene.KOMMUNE) 10 else 18
        v.verlauf += "${s.tag.kurz()}: ${if (initiator == ICH) "Von dir" else "Von ${s.personen[initiator]?.name ?: s.parteien[partei]?.kurz ?: "der Regierung"}"} eingebracht. Geschätzte Kosten: ${if (haushalt != null) "Gesamthaushalt" else kosten(v).let { if (it >= 0) "${skaliert(s, v, it)} pro Jahr" else "${skaliert(s, v, -it)} Mehreinnahmen pro Jahr" }}."
        s.vorlagen.add(0, v); return v
    }
    fun skaliert(s: Spielstand, v: Vorlage, mrd: Double): String = when (v.ebene) { Ebene.BUND, Ebene.EU -> "${mrd.zahl()} Mrd. €"; Ebene.LAND -> "${(mrd * 1000 * landfaktor(s, v.parlament.drop(3))).zahl(0)} Mio. €"; Ebene.KOMMUNE -> "${(mrd * 1000 * (s.gemeinden[v.parlament.drop(3)]?.ew ?: 100000) / 83e6).zahl(1)} Mio. €" }
    fun landfaktor(s: Spielstand, l: String) = (s.laender[l]?.ew ?: 5e6) / 83e6

    /** Haltung einer Partei zur Vorlage, -100..100, mit benannten Gründen. */
    fun haltung(s: Spielstand, v: Vorlage, partei: String): List<Faktor> {
        val p = s.parteien[partei] ?: return listOf(Faktor("Keine Haltung", 0)); val reg = s.regierungen[v.parlament]; val f = mutableListOf<Faktor>()
        val regVorlage = reg != null && v.partei in reg.parteien
        if (v.einsatz != null) f += Faktor("Sicherheitspolitische Linie", (p.pos[Feld.VERTEIDIGUNG.ordinal] * 0.55).toInt())
        else if (v.haushalt == null) f += Faktor("Nähe zum Programm", (module(v).map { it.naehe(p.pos) }.average() * 0.62).toInt())
        if (partei == v.partei) f += Faktor("Eigene Vorlage", 48)
        if (reg != null && partei in reg.parteien && regVorlage) { val nah = if (v.haushalt != null || v.einsatz != null) 40.0 else module(v).map { it.naehe(p.pos) }.average(); f += Faktor("Koalitionsdisziplin", ((22 + (reg.vertrauen[partei] ?: 60) * 0.32) * (if (nah < -45) 0.1 else if (nah < -20) 0.45 else 1.0)).toInt()) }
        if (reg != null && partei !in reg.parteien && regVorlage) f += Faktor("Oppositionsrolle", if (v.haushalt != null) -70 else -20)
        if (reg != null && partei in reg.parteien && !regVorlage) f += Faktor("Vorlage der Opposition", -38)
        if (v.partei in p.ausschluss) f += Faktor("Keine Zusammenarbeit", -55)
        val k = if (v.haushalt == null) kosten(v) else 0.0; if (k > 6 && s.wirtschaft.haushalt.saldo < -30) f += Faktor("Hohe Kosten bei angespanntem Haushalt", -(p.pos[Feld.STEUERN.ordinal] + 40).coerceAtLeast(0) / 8)
        if (v.geaendert) f += Faktor("Kompromiss im Ausschuss", 14)
        if (v.werbung != 0) f += Faktor("Überzeugungsarbeit", v.werbung.coerceIn(0, 22))
        return f.filter { it.wert != 0 }
    }

    fun abstimmen(s: Spielstand, v: Vorlage, parlament: String, noetigAbs: Int? = null, ich: String? = null): Abstimmung {
        val pl = s.parlamente.getValue(parlament); val ja = linkedMapOf<String, Int>(); val nein = linkedMapOf<String, Int>(); val en = linkedMapOf<String, Int>(); val ab = linkedMapOf<String, Int>()
        for ((p, n) in pl.sitze) {
            val h = if (p == "son") -8 else haltung(s, v, p).sumOf { it.wert }; val z = 1 / (1 + exp(-(h + s.normal() * 5) / 11.0)); val gesch = (s.parteien[p]?.geschlossen ?: 50) / 100.0
            val weg = (n * (0.02 + s.zufall() * 0.05)).toInt(); val da = n - weg
            // Fraktionen stimmen überwiegend geschlossen; Abweichler hängen von Eindeutigkeit und Geschlossenheit ab.
            val abweich = (1 - kotlin.math.abs(z - 0.5) * 2) * (1.05 - gesch) * 0.6
            var j: Int; var e: Int; var ne: Int
            if (z in 0.42..0.58) { e = (da * (0.55 + s.zufall() * 0.3)).toInt(); j = ((da - e) * z).toInt(); ne = da - e - j }
            else { val a = (da * abweich).toInt(); if (z > 0.5) { j = da - a; e = a / 2; ne = a - e } else { ne = da - a; e = a / 2; j = a - e } }
            if (p == s.spieler.partei && ich != null && n > 0) { when (ich) { "ja" -> if (ne > 0) { ne--; j++ } else if (e > 0) { e--; j++ }; "nein" -> if (j > 0) { j--; ne++ } else if (e > 0) { e--; ne++ }; "enthaltung" -> if (j > 0) { j--; e++ } else if (ne > 0) { ne--; e++ } } }
            ja[p] = j; nein[p] = ne; en[p] = e; ab[p] = weg
        }
        val sj = ja.values.sum(); val sn = nein.values.sum(); val ok = if (noetigAbs != null) sj >= noetigAbs else sj > sn
        return Abstimmung(s.tag, pl.name, ja, nein, en, ab, noetigAbs ?: ((sj + sn) / 2 + 1), ok, ich ?: "")
    }

    fun bundesrat(s: Spielstand, v: Vorlage): Pair<Abstimmung, Boolean> {
        val ja = linkedMapOf<String, Int>(); val nein = linkedMapOf<String, Int>(); val en = linkedMapOf<String, Int>()
        for (l in s.laender.values) {
            val reg = s.regierungen.getValue("LT-${l.id}"); val h = reg.parteien.map { p -> module(v).map { it.naehe(s.parteien.getValue(p).pos) }.average() * 0.6 + (if (p in (s.regierungen["BT"]?.parteien ?: emptyList())) 26 else -4) + (if (v.geaendert) 14 else 0) + v.werbung.coerceIn(0, 16) + s.normal() * 5 }
            // Länder stimmen einheitlich; bei Uneinigkeit der Koalition enthalten sie sich.
            if (h.all { it > 0 }) ja[l.id] = l.stimmen else if (h.all { it < -4 }) nein[l.id] = l.stimmen else en[l.id] = l.stimmen
        }
        val sj = ja.values.sum(); return if (v.zustimmungspflichtig) Abstimmung(s.tag, "Bundesrat", ja, nein, en, emptyMap(), 35, sj >= 35) to (sj >= 35)
        else { val veto = nein.values.sum() >= 35; Abstimmung(s.tag, "Bundesrat", ja, nein, en, emptyMap(), 35, !veto) to !veto }
    }

    fun linie(s: Spielstand, v: Vorlage): String { val h = haltung(s, v, s.spieler.partei ?: return "frei").sumOf { it.wert }; return if (h > 8) "ja" else if (h < -8) "nein" else "enthaltung" }

    fun schritt(s: Spielstand, v: Vorlage) {
        fun log(t: String) { v.verlauf += "${s.tag.kurz()}: $t" }
        fun weiter(st: VorlagenStufe, tage: Int) { v.stufe = st; v.naechste = s.tag + tage }
        fun scheitert(t: String) { v.stufe = VorlagenStufe.GESCHEITERT; log(t); val reg = s.regierungen[v.parlament]; if (reg != null && v.partei in reg.parteien) { reg.zustimmung -= 1.2; reg.parteien.forEach { reg.vertrauen.merge(it, -3, Int::plus) } }; if (v.ich) { s.ich.zufrieden = (s.ich.zufrieden - 4).coerceAtLeast(0); s.chronik.add(0, Chronik(s.tag, "Gesetz", "Gescheitert: ${v.titel}", t)) }; Medien.gesetz(s, v, false, t) }
        val mitglied = if (v.ebene == Ebene.BUND) s.hat(AmtTyp.MDB) else if (v.ebene == Ebene.LAND) s.hat(AmtTyp.MDL, v.parlament.drop(3)) else s.hat(AmtTyp.GEMEINDERAT, v.parlament.drop(3))
        when (v.stufe) {
            VorlagenStufe.KABINETT -> {
                val reg = s.regierungen.getValue("BT"); val dagegen = reg.parteien.filter { it != v.partei && v.haushalt == null && v.einsatz == null && module(v).map { m -> m.naehe(s.parteien.getValue(it).pos) }.average() < -20 }
                if (dagegen.any { module(v).map { m -> m.naehe(s.parteien.getValue(it).pos) }.average() < -48 }) { dagegen.forEach { reg.vertrauen.merge(it, -4, Int::plus) }; scheitert("Das Kabinett lehnt ab: ${dagegen.joinToString { s.parteien[it]?.kurz ?: it }} sieht den Koalitionsvertrag verletzt."); return }
                if (dagegen.isNotEmpty()) { v.skala = (v.skala * 0.7).toInt().coerceAtLeast(20); v.geaendert = true; dagegen.forEach { reg.vertrauen.merge(it, -2, Int::plus) }; log("Kabinett einigt sich nach Einwänden von ${dagegen.joinToString { s.parteien[it]?.kurz ?: it }} auf eine kleinere Fassung.") } else log("Kabinett beschließt den Entwurf.")
                weiter(VorlagenStufe.ERSTE_LESUNG, 16)
            }
            VorlagenStufe.ENTWURF -> { log("Kostenschätzung liegt vor, Zuleitung an das Parlament."); weiter(if (v.ebene == Ebene.KOMMUNE) VorlagenStufe.AUSSCHUSS else VorlagenStufe.ERSTE_LESUNG, 14) }
            VorlagenStufe.ERSTE_LESUNG -> { log("Erste Lesung, Überweisung an den Ausschuss."); weiter(VorlagenStufe.AUSSCHUSS, if (v.einsatz != null) 5 else if (v.haushalt != null) 21 else 30) }
            VorlagenStufe.AUSSCHUSS -> {
                val pl = s.parlamente.getValue(v.parlament); val zust = pl.sitze.entries.sumOf { (p, n) -> if (haltung(s, v, p).sumOf { it.wert } > 0) n else 0 }
                if (v.haushalt == null && v.einsatz == null && zust < pl.mehrheit && !v.geaendert) { v.geaendert = true; v.skala = (v.skala * 0.75).toInt().coerceAtLeast(20); log("Anhörung der Sachverständigen. Der Ausschuss empfiehlt eine geänderte, kleinere Fassung.") } else log("Anhörung abgeschlossen, Beschlussempfehlung liegt vor.")
                weiter(VorlagenStufe.SCHLUSS, 9)
                if (mitglied && "abstimmungen" !in s.ich.delegation) s.entscheidungen += Entscheidung(s.neu("d"), "abstimmung", "Abstimmung: ${v.titel}", "Am ${(s.tag + 9).kurz()} stimmt ${pl.name} ab. " + (module(v).firstOrNull()?.text ?: "") + " Linie deiner Fraktion: ${linie(s, v)}.", listOf(Option("Ja"), Option("Nein"), Option("Enthaltung")), s.tag + 9, true, ref = v.id, vorgabe = when (linie(s, v)) { "ja" -> 0; "nein" -> 1; else -> 2 }, seit = s.tag)
            }
            VorlagenStufe.SCHLUSS -> {
                val ich = if (mitglied) s.story.marken["stimme:${v.id}"]?.let { listOf("ja", "nein", "enthaltung")[it] } ?: linie(s, v) else null
                val a = abstimmen(s, v, v.parlament, ich = ich); v.abstimmungen += a; s.story.marken.remove("stimme:${v.id}")
                if (ich != null && ich != linie(s, v)) { s.ich.fraktionstreue = (s.ich.fraktionstreue - 7).coerceAtLeast(0); s.ich.ansehen = (s.ich.ansehen - 1.5).coerceAtLeast(0.0); s.ich.glaub = (s.ich.glaub + 1).coerceAtMost(100.0) } else if (ich != null) s.ich.fraktionstreue = (s.ich.fraktionstreue + 1).coerceAtMost(100)
                log("Schlussabstimmung: ${a.ja.values.sum()} Ja, ${a.nein.values.sum()} Nein, ${a.enth.values.sum()} Enthaltungen.")
                if (!a.angenommen) scheitert("${s.parlamente[v.parlament]?.name}: keine Mehrheit.")
                else if (v.ebene == Ebene.BUND && v.einsatz == null && v.haushalt == null) weiter(VorlagenStufe.BUNDESRAT, 20) else weiter(VorlagenStufe.AUSFERTIGUNG, 7)
            }
            VorlagenStufe.BUNDESRAT -> {
                val (a, ok) = bundesrat(s, v); v.abstimmungen += a
                if (ok) { log(if (v.zustimmungspflichtig) "Bundesrat stimmt zu (${a.ja.values.sum()} von 69)." else "Bundesrat erhebt keinen Einspruch."); weiter(VorlagenStufe.AUSFERTIGUNG, 14) }
                else if (v.story("verm")) { if (v.zustimmungspflichtig) scheitert("Der Bundesrat verweigert die Zustimmung (${a.ja.values.sum()} von 35 nötigen Stimmen).") else { log("Bundesrat legt Einspruch ein."); weiter(VorlagenStufe.EINSPRUCH, 10) } }
                else { log("Bundesrat ruft den Vermittlungsausschuss an (${a.ja.values.sum()} Ja-Stimmen)."); weiter(VorlagenStufe.VERMITTLUNG, 24) }
            }
            VorlagenStufe.VERMITTLUNG -> { v.verlauf += "verm"; v.geaendert = true; v.werbung += 8; v.skala = (v.skala * 0.82).toInt().coerceAtLeast(15); log("Der Vermittlungsausschuss schlägt einen Kompromiss vor."); val a = abstimmen(s, v, "BT", ich = if (mitglied) linie(s, v) else null); v.abstimmungen += a; if (a.angenommen) weiter(VorlagenStufe.BUNDESRAT, 12) else scheitert("Der Bundestag lehnt das Vermittlungsergebnis ab.") }
            VorlagenStufe.EINSPRUCH -> { val a = abstimmen(s, v, "BT", s.parlamente.getValue("BT").mehrheit); v.abstimmungen += a; if (a.angenommen) { log("Bundestag weist den Einspruch mit Kanzlermehrheit zurück."); weiter(VorlagenStufe.AUSFERTIGUNG, 14) } else scheitert("Der Einspruch des Bundesrates bleibt bestehen.") }
            VorlagenStufe.AUSFERTIGUNG -> {
                if (v.ebene == Ebene.BUND && s.hat(AmtTyp.BUNDESPRAESIDENT) && !v.geprueft && module(v).any { it.risiko >= 25 }) { v.geprueft = true; v.naechste = s.tag + 10; s.entscheidungen += Entscheidung(s.neu("d"), "ausfertigung", "Ausfertigung: ${v.titel}", "Das Gesetz liegt dir zur Unterschrift vor. Fachleute sehen verfassungsrechtliche Zweifel. Verweigern darfst du nur bei offenkundiger Verfassungswidrigkeit.", listOf(Option("Unterschreiben"), Option("Unterschrift verweigern")), s.tag + 9, true, ref = v.id, seit = s.tag); return }
                inKraft(s, v); log(if (v.ebene == Ebene.KOMMUNE) "Beschluss wird umgesetzt." else "Ausgefertigt und verkündet, tritt in Kraft.")
            }
            VorlagenStufe.GERICHT -> {
                val ris = module(v).maxOfOrNull { it.risiko } ?: 0; val r = s.zufall()
                if (r < ris / 130.0) { v.stufe = VorlagenStufe.AUFGEHOBEN; s.wirkungen.removeAll { it.vorlage == v.id }; log("Das Verfassungsgericht erklärt das Gesetz für nichtig."); s.regierungen[v.parlament]?.let { it.zustimmung -= 2.5 }; Medien.institution(s, "Verfassungsgericht kippt Gesetz: ${v.titel}", "Die Richterinnen und Richter sehen Grundrechte verletzt. Die Regelung gilt nicht weiter.") }
                else if (r < ris / 55.0) { v.stufe = VorlagenStufe.IN_KRAFT; v.skala = (v.skala * 0.7).toInt(); s.wirkungen.filter { it.vorlage == v.id }.toList().forEach { s.wirkungen.remove(it); s.wirkungen += Gesetzeswirkung(it.massnahme, v.skala, it.ab, it.ebene, it.land, it.titel, it.vorlage, it.bis) }; log("Das Verfassungsgericht verlangt Nachbesserungen; die Wirkung wird eingeschränkt.") }
                else { v.stufe = VorlagenStufe.IN_KRAFT; log("Das Verfassungsgericht bestätigt das Gesetz.") }
            }
            else -> Unit
        }
    }
    private fun Vorlage.story(x: String) = verlauf.contains(x)

    private fun gebiet(s: Spielstand, ebene: Ebene, parlament: String) = if (ebene == Ebene.KOMMUNE) parlament.drop(3) else s.parlamente[parlament]?.land
    /** Gilt genau diese Regelung hier schon in diesem Umfang und noch mindestens ein Jahr? */
    fun giltBereits(s: Spielstand, massnahme: String, ebene: Ebene, parlament: String, skala: Int) = s.wirkungen.any { it.massnahme == massnahme && it.ebene == ebene && it.land == gebiet(s, ebene, parlament) && kotlin.math.abs(it.skala - skala) < 10 && (it.bis == 0 || it.bis > s.tag + 365) }
    private fun inKraft(s: Spielstand, v: Vorlage) {
        v.stufe = VorlagenStufe.IN_KRAFT; v.wirksamAb = s.tag
        val reg = s.regierungen[v.parlament]
        when {
            v.haushalt != null -> {
                if (v.haushalt!!.jahr == s.tag.datum.year) {
                    s.wirtschaft.haushalt = v.haushalt!!; s.wirtschaft.haushaltsstatus = "beschlossen"
                } else if (v.haushalt!!.jahr < s.tag.datum.year) v.verlauf += "Haushaltsjahr abgelaufen; keine Änderung am aktuellen Haushalt."
            }
            v.einsatz?.startsWith("b:") == true -> Wehrwesen.starteProjekt(s, v.einsatz.drop(2))
            v.einsatz != null -> s.wehr.einsaetze.firstOrNull { it.id == v.einsatz }?.let { it.aktiv = true; it.bis = s.tag + 365 }
            else -> {
                for (m in module(v)) { s.wirkungen.removeAll { it.massnahme == m.id && it.ebene == v.ebene && it.land == gebiet(s, v.ebene, v.parlament) }; s.wirkungen += Gesetzeswirkung(m.id, v.skala, s.tag, v.ebene, gebiet(s, v.ebene, v.parlament), v.titel, v.id, if (v.laufzeitJahre > 0) s.tag.plusJahre(v.laufzeitJahre) else 0); if (m.wirkungen.any { it.groesse == "schuldenregel" }) s.story.marken["schuldenregel"] = s.tag }
                if (module(v).any { it.id == "wahlalter" }) { s.wahlrecht.grundmandatAktiv = true; s.wahlrecht.stand = "Durch Gesetz vom ${s.tag.kurz()} reformiert." }
                val risiko = module(v).maxOfOrNull { it.risiko } ?: 0
                if (v.ebene != Ebene.KOMMUNE && risiko >= 15 && s.chance(risiko / 90.0)) { v.stufe = VorlagenStufe.GERICHT; v.naechste = s.tag + s.zwischen(160, 340); v.verlauf += "${s.tag.kurz()}: Klage beim Verfassungsgericht eingereicht. Das Gesetz gilt zunächst." }
            }
        }
        if (reg != null && v.partei in reg.parteien) {
            reg.zustimmung += 0.5; val f = module(v).flatMap { it.linien.keys }.toSet(); reg.ziele.filter { it.feld in f && !it.erfuellt }.take(1).forEach { it.erfuellt = true; reg.parteien.forEach { p -> reg.vertrauen.merge(p, 3, Int::plus) } }
            if (v.haushalt == null && v.einsatz == null) for (p in s.parteien.values.filter { it.id in reg.parteien }) { val n = module(v).map { it.naehe(p.pos) }.average(); Waehler.impuls(s, p.id, (n - 5) / 100 * 0.035, "Gesetz „${v.titel}“", s.parlamente[v.parlament]?.land) }
        }
        for (m in module(v)) for ((f, _) in m.linien) s.themen[f] = (s.themen[f] + 0.06).coerceAtMost(2.2)
        if (v.ich && v.haushalt == null && v.einsatz == null) Bindung.gesetz(s, v.titel) { p -> module(v).map { it.naehe(p.pos) }.average().let { x -> if (x.isNaN()) 0.0 else x.toDouble() } }
        if (v.ich) { s.ich.statistik.merge("gesetze", 1, Int::plus); s.ich.ansehen = (s.ich.ansehen + 3).coerceAtMost(100.0); s.ich.bekannt = (s.ich.bekannt + when (v.ebene) { Ebene.KOMMUNE -> 0.8; Ebene.LAND -> 1.8; else -> 3.0 }).coerceAtMost(100.0); s.ich.werdegang += Chronik(s.tag, "Gesetz", "Durchgesetzt: ${v.titel}"); s.chronik.add(0, Chronik(s.tag, "Gesetz", "In Kraft: ${v.titel}", "Die Wirkung baut sich über Monate auf.")) }
        if (v.haushalt == null || v.ich) Medien.gesetz(s, v, true, "")
    }

    /** Eigenständige Vorhaben von Regierungen und Opposition. */
    fun monat(s: Spielstand) {
        for (v in s.vorlagen.filter { it.stufe == VorlagenStufe.IN_KRAFT && it.bilanz.isEmpty() && it.wirksamAb > 0 && s.tag - it.wirksamAb > 540 && it.haushalt == null && it.einsatz == null }) v.bilanz = "Zwischenbilanz ${s.tag.kurz()}: " + module(v).flatMap { m -> m.wirkungen.filter { it.wert != 0.0 }.map { w -> "${groesse(w.groesse)} ${(w.wert * v.skala / 100 * minOf(1.0, (s.tag - v.wirksamAb) / 30.4 / w.monate)).vz()}" } }.take(4).joinToString(", ")
        s.vorlagen.filter { it.stufe.beendet }.drop(90).forEach { s.vorlagen.remove(it) }
        val bt = s.regierungen.getValue("BT"); val laufend = s.vorlagen.count { it.ebene == Ebene.BUND && !it.stufe.beendet && it.stufe != VorlagenStufe.GERICHT }
        if (!bt.geschaeftsfuehrend && !s.parlamente.getValue("BT").aufgeloest && laufend < 7 && s.chance(0.62)) {
            val m = auswahl(s, bt, Ebene.BUND) { m -> !(s.hat(AmtTyp.MINISTER, m.ressort)) }
            if (m != null) {
                val min = s.inhaber(AmtTyp.MINISTER, m.ressort); val sk = s.zwischen(5, 11) * 10
                if (s.hat(AmtTyp.KANZLER) && "kabinettsvorlagen" !in s.ich.delegation) s.entscheidungen += Entscheidung(s.neu("d"), "kabinettsvorlage", "Kabinettsvorlage: ${m.titel}", "${min?.name ?: "Das Fachressort"} schlägt vor: ${m.text} Kosten: ${(m.kosten * sk / 100).zahl()} Mrd. € im Jahr. Chance: ${m.chance}. Risiko: ${m.gefahr}.", listOf(Option("Freigeben"), Option("Kleiner fassen"), Option("Zurückstellen")), s.tag + 12, false, ref = "${m.id}:$sk", person = min?.id, seit = s.tag)
                else einbringen(s, m.id, Ebene.BUND, "BT", sk, "haushalt", min?.id ?: "", min?.partei ?: bt.parteien.first(), regierung = true)
            }
        }
        if (s.chance(0.3)) { val opp = s.parlamente.getValue("BT").sitze.filter { it.key !in bt.parteien && it.key != "son" && it.value > 20 }.keys.toList(); if (opp.isNotEmpty() && laufend < 9 && !s.parlamente.getValue("BT").aufgeloest) { val p = s.waehle(opp); val m = Inhalt.massnahmen.filter { Ebene.BUND in it.ebenen && s.vorlagen.none { v -> v.massnahme == it.id && s.tag - v.eingebracht < 900 } }.maxByOrNull { it.naehe(s.parteien.getValue(p).pos) + s.zufall(30) }; if (m != null) einbringen(s, m.id, Ebene.BUND, "BT", 60, "haushalt", s.inhaber(AmtTyp.FRAKTIONSVORSITZ, "BT:${s.fraktion(p)}")?.takeIf { it.id != ICH }?.id ?: "", p) } }
        for ((id, r) in s.regierungen) if (id != "BT" && !r.geschaeftsfuehrend && s.chance(if (id == "LT-${s.spieler.land}") 0.3 else 0.09)) auswahl(s, r, Ebene.LAND) { true }?.let { m -> if (s.vorlagen.count { it.parlament == id && !it.stufe.beendet } < 3) einbringen(s, m.id, Ebene.LAND, id, s.zwischen(5, 10) * 10, "haushalt", "", s.waehle(r.parteien), regierung = true) }
        val kid = "KO-${s.ich.gemeinde}"; if (s.parlamente[kid] != null && s.vorlagen.count { it.parlament == kid && !it.stufe.beendet } < 2 && s.chance(0.3)) { val pl = s.parlamente.getValue(kid); val p = s.waehle(pl.sitze.filter { it.key != "son" && it.value > 0 }.keys.toList()); Inhalt.massnahmen.filter { Ebene.KOMMUNE in it.ebenen && s.vorlagen.none { v -> v.massnahme == it.id && v.parlament == kid && s.tag - v.eingebracht < 1000 } }.maxByOrNull { it.naehe(s.parteien.getValue(p).pos) + s.zufall(50) }?.let { einbringen(s, it.id, Ebene.KOMMUNE, kid, 60, "haushalt", "", p) } }
    }
    private fun auswahl(s: Spielstand, r: Regierung, e: Ebene, f: (Massnahme) -> Boolean): Massnahme? {
        val knapp = s.wirtschaft.haushalt.saldo < -45; val dring = Ind.entries.minByOrNull { s.wirtschaft.ind.getValue(it.name) }
        val land = r.id.drop(3); val gilt = HashSet<String>(); for (w in s.wirkungen) if (w.ebene == e && (e == Ebene.BUND || w.land == land)) gilt += w.massnahme
        val beraten = s.vorlagen.filter { it.parlament == r.id && s.tag - it.eingebracht < 1100 }.map { it.massnahme }
        return Inhalt.massnahmen.filter { e in it.ebenen && it.id != "wahlalter" && it.id !in gilt && beraten.none { v -> v.contains(it.id) } && f(it) }
            .maxByOrNull { m -> val ns = r.parteien.map { m.naehe(s.parteien.getValue(it).pos) }; ns.average() * 0.6 + ns.min() * 0.5 - (if (knapp) m.kosten * 3.5 else m.kosten * 0.6) + (if (r.ziele.any { !it.erfuellt && it.feld in m.linien }) 18 else 0) + (if (m.wirkungen.any { it.groesse == dring?.name && it.wert > 0 }) 14 else 0) + s.zufall(26) }?.takeIf { m -> r.parteien.all { m.naehe(s.parteien.getValue(it).pos) > -25 } }
    }

    fun groesse(g: String): String = Ind.entries.firstOrNull { it.name == g }?.titel ?: when (g) { "pot" -> "Wachstumspotenzial"; "infl" -> "Inflation"; "alq" -> "Arbeitslosigkeit"; "energiepreis" -> "Energiepreise"; "vertrauen" -> "Politisches Vertrauen"; "wehr" -> "Einsatzbereitschaft"; "ungleich" -> "Ungleichheit"; "ansehen" -> "Internationales Ansehen"; "zuwanderung" -> "Zuwanderung (Tsd.)"; "personal" -> "Personal der Bundeswehr (Tsd.)"; "zivil" -> "Zivilschutz"; "schuldenregel" -> "Haushaltsspielraum"; else -> g }

    /** Summe aller wirksamen Gesetze auf eine Größe, mit Anlaufzeit. */
    fun wirkung(s: Spielstand, groesse: String, land: String? = null, gemeinde: String? = null): Double {
        var x = 0.0
        for (w in s.wirkungen) {
            if (w.bis in 1..s.tag) continue
            val faktor = when (w.ebene) { Ebene.BUND, Ebene.EU -> if (land == null && gemeinde == null) 1.0 else 0.0; Ebene.LAND -> if (land != null && w.land == land) 0.8 else if (land == null && gemeinde == null) 0.75 * landfaktor(s, w.land ?: "BE") else 0.0; Ebene.KOMMUNE -> if (gemeinde != null && w.land == gemeinde) 0.9 else 0.0 }
            if (faktor == 0.0) continue
            for (e in Inhalt.massnahmeNachId[w.massnahme]?.wirkungen ?: continue) if (e.groesse == groesse) { val mon = (s.tag - w.ab) / 30.4; x += e.wert * w.skala / 100.0 * minOf(1.0, mon / e.monate) * faktor * (if (e.groesse == "infl") maxOf(0.0, 1 - (mon - e.monate).coerceAtLeast(0.0) / 12) else 1.0) }
        }
        return x
    }
    fun laufendeKosten(s: Spielstand, ressort: String? = null): Double = s.wirkungen.filter { it.ebene == Ebene.BUND && it.bis !in 1..s.tag }.sumOf { w -> Inhalt.massnahmeNachId[w.massnahme]?.takeIf { ressort == null || it.ressort == ressort }?.let { it.kosten * w.skala / 100 } ?: 0.0 }
}
