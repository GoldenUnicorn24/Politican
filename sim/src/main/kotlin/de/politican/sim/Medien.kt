package de.politican.sim

object Medien {
    class Redaktion(val id: String, val name: String, val profil: String, val pos: IntArray, val glaub: Int)
    /** Fiktive Medien mit unterschiedlicher Blickrichtung. */
    val REDAKTIONEN = listOf(
        Redaktion("bote", "Der Hauptstadtbote", "Überregionale Tageszeitung, nüchtern und ausführlich", IntArray(14), 86), Redaktion("forum", "Forum Wirtschaft", "Wirtschaftsblatt mit marktnaher Kommentierung", IntArray(14) { if (it in setOf(0, 2)) 65 else 15 }, 80),
        Redaktion("taglicht", "Taglicht", "Magazin mit Schwerpunkt auf Sozialem und Umwelt", IntArray(14) { if (it in setOf(1, 3, 10)) -60 else -20 }, 78), Redaktion("kanal", "Kanal Eins Regional", "Öffentliche Rundfunkredaktion für Länder und Kommunen", IntArray(14), 84),
        Redaktion("puls", "PULS", "Schnelle Onlineredaktion, zugespitzt", IntArray(14) { if (it in setOf(5, 6)) 40 else 10 }, 52), Redaktion("welt", "Kontinent", "Auslandsmagazin für Europa und Weltpolitik", IntArray(14) { if (it == 8) -40 else 0 }, 82),
    )
    private fun medium(s: Spielstand, rubrik: String) = when (rubrik) { "Wirtschaft" -> "Forum Wirtschaft"; "Welt", "Europa" -> "Kontinent"; "Bund" -> s.waehle(listOf("Der Hauptstadtbote", "Taglicht", "PULS")); "Leute" -> "PULS"; else -> if (rubrik in setOf("Sicherheit", "Partei")) "Der Hauptstadtbote" else "Kanal Eins Regional" }
    fun bericht(s: Spielstand, rubrik: String, titel: String, text: String, prio: Int, bild: String = "", ebene: Ebene = Ebene.BUND, meinungen: List<Pair<String, String>> = emptyList()): Artikel {
        val a = Artikel(s.neu("a"), s.tag, rubrik, titel, text, medium(s, rubrik), prio, bild, ebene, meinungen); s.news.add(0, a)
        if (s.news.size > 240) { val alt = s.news.filter { it.prio < 4 }.lastOrNull() ?: s.news.last(); s.news.remove(alt) }
        return a
    }
    fun partei(s: Spielstand, titel: String, text: String) = bericht(s, "Partei", titel, text, 2, "kongress")
    fun institution(s: Spielstand, titel: String, text: String) = bericht(s, "Bund", titel, text, 4, "verfassungsgericht")
    fun gesetz(s: Spielstand, v: Vorlage, erfolg: Boolean, grund: String) {
        val m = Parlamente.module(v).firstOrNull(); val rub = when (v.ebene) { Ebene.BUND, Ebene.EU -> "Bund"; Ebene.LAND -> landname(v.parlament.drop(3)); else -> "Kommune" }
        val prio = if (v.ich) 4 else if (v.ebene == Ebene.BUND) 3 else if (v.parlament == "LT-${s.spieler.land}" || v.ebene == Ebene.KOMMUNE) 2 else 1
        val mein = if (m == null) emptyList() else REDAKTIONEN.map { it to m.naehe(it.pos) }.sortedByDescending { it.second }.let { l -> listOf(l.first().first.name to "Lob: ${m.chance}.", l.last().first.name to "Zweifel: ${m.gefahr}.") }
        bericht(s, rub, if (erfolg) "Beschlossen: ${v.titel}" else "Gescheitert: ${v.titel}", if (erfolg) "${m?.text ?: ""} Die Vorlage kam von ${s.personen[v.initiator]?.name ?: s.parteien[v.partei]?.kurz}. ${m?.let { "Kosten: " + Parlamente.skaliert(s, v, kotlin.math.abs(Parlamente.kosten(v))) + (if (Parlamente.kosten(v) >= 0) " pro Jahr." else " Mehreinnahmen pro Jahr.") } ?: ""}".trim() else "$grund ${m?.text ?: ""}", prio, bildFuer(m?.ressort ?: "", v), v.ebene, mein)
    }
    fun bildFuer(ressort: String, v: Vorlage? = null): String = when (v?.ebene) { Ebene.LAND -> "landtag_${v.parlament.drop(3)}"; Ebene.KOMMUNE -> "rathaus"; else -> when (ressort) { "verkehr" -> "bahn"; "bauen" -> "wohnbau"; "wirtschaft" -> "stahl"; "umwelt" -> "wald"; "landwirtschaft" -> "acker"; "bildung" -> "schule"; "familie" -> "park"; "gesundheit" -> "krankenhaus"; "arbeit" -> "altbau"; "inneres" -> "polizei"; "justiz" -> "verfassungsgericht"; "finanzen" -> "ministerium"; "verteidigung" -> "verteidigung"; "aussen", "entwicklung" -> "diplomatie"; "kanzleramt" -> "kanzleramt"; else -> "plenarsaal" } }
    fun wahlbericht(s: Spielstand, e: Wahlergebnis) {
        val pers = e.personen.isNotEmpty(); val o = e.prozent.entries.filter { it.key != "son" }.sortedByDescending { it.value }; fun n(k: String) = if (pers) e.personen[k] ?: k else s.parteien[k]?.kurz ?: k
        val gew = e.prozent.entries.filter { it.key != "son" && it.key in e.vorProzent }.maxByOrNull { it.value - (e.vorProzent[it.key] ?: 0.0) }; val rub = when { e.parlament == "BT" || e.parlament == "BP" -> "Bund"; e.parlament == "EP" -> "Europa"; e.parlament.startsWith("LT-") -> landname(e.parlament.drop(3)); else -> "Kommune" }
        bericht(s, rub, "${e.titel}: ${n(o[0].key)} vorn", "${o.take(5).joinToString(", ") { "${n(it.key)} ${it.value.zahl()} %" }}. " + (if (gew != null && !pers) "Den größten Zuwachs erzielt ${n(gew.key)} (${(gew.value - e.vorProzent.getValue(gew.key)).vz()} Punkte). " else "") + (if (e.beteiligung > 0) "Die Beteiligung lag bei ${e.beteiligung.zahl()} %." else "") + (e.ich?.let { " ${s.spieler.name}: ${it.text}" } ?: ""), if (e.parlament == "BT") 5 else if (e.ich != null || e.parlament == "LT-${s.spieler.land}") 4 else 2, if (e.parlament.startsWith("LT-")) "landtag_${e.parlament.drop(3)}" else "wahl", if (e.parlament.startsWith("LT-")) Ebene.LAND else Ebene.BUND)
    }
    fun eroeffnung(s: Spielstand) {
        val j = s.tag.datum.year; val r = s.regierungen.getValue("BT")
        bericht(s, "Bund", "Was $j politisch wichtig wird", "${s.wahltermine.filter { it.tag < tag(j + 1, 1, 1) && it.art in setOf("BT", "LT", "EP") }.joinToString(", ") { "${it.titel} (${it.tag.kurz()})" }.ifBlank { "In diesem Jahr stehen keine großen Wahlen an." }}. Die Bundesregierung aus ${r.parteien.joinToString(", ") { s.parteien[it]?.kurz ?: it }} startet mit niedrigen Zustimmungswerten.", 4, "berlin")
        bericht(s, "Wirtschaft", "Konjunktur bleibt schwach", "Das Wachstum liegt bei ${s.wirtschaft.wachstum.zahl()} %, die Teuerung bei ${s.wirtschaft.inflation.zahl()} %. Der Haushalt steht unter Vorbehalt der vorläufigen Haushaltsführung.", 3, "boerse")
        bericht(s, landname(s.spieler.land), "${s.gemeinden[s.ich.gemeinde]?.name}: Ehrenamt sucht Verstärkung", "Vereine, Initiativen und Parteien werben zum Jahresbeginn um Menschen, die mitmachen wollen.", 2, "marktplatz", Ebene.KOMMUNE)
        if (s.szenario.modus != Modus.HISTORISCH) bericht(s, "Bund", "Hinweis zum Szenario", "Dieses Spiel verwendet ${if (s.szenario.modus == Modus.FIKTIV) "fiktive Parteien und Personen" else "veränderte Ausgangswerte"}. Der weitere Verlauf ist eine Modellprojektion.", 1, "zeitung")
    }
    /** Artikel aus dem Weltzustand, ohne Zufallskatalog. */
    fun woche(s: Spielstand) {
        val w = s.wirtschaft; val vor = w.verlauf.getOrNull(w.verlauf.size - 2)?.werte
        if (s.tag.datum.dayOfMonth <= 7 && vor != null) { val d = w.arbeitslosigkeit - (vor["alq"] ?: w.arbeitslosigkeit); val i = w.inflation - (vor["inflation"] ?: w.inflation); if (kotlin.math.abs(d) > 0.09) bericht(s, "Wirtschaft", if (d > 0) "Arbeitslosigkeit steigt auf ${w.arbeitslosigkeit.zahl()} %" else "Arbeitslosigkeit sinkt auf ${w.arbeitslosigkeit.zahl()} %", "Der Arbeitsmarkt reagiert mit Verzögerung auf Konjunktur und Politik.", 2, "auto") else if (kotlin.math.abs(i) > 0.22) bericht(s, "Wirtschaft", "Inflation ${if (i > 0) "zieht an" else "geht zurück"}: ${w.inflation.zahl()} %", "Vor allem ${if (w.energiepreis > 110) "Energie" else "Dienstleistungen"} prägen die Entwicklung.", 2, "marktplatz") }
        val u = s.umfragen.filter { it.ebene == "BT" }; if (u.size > 5) { val p = u[0].werte.keys.filter { it != "son" }.maxByOrNull { kotlin.math.abs(u[0].werte.getValue(it) - (u[4].werte[it] ?: 0.0)) }; if (p != null) { val d = u[0].werte.getValue(p) - (u[4].werte[p] ?: 0.0); if (kotlin.math.abs(d) >= 2) bericht(s, "Bund", "${s.parteien[p]?.kurz} ${if (d > 0) "legt zu" else "verliert"} in Umfragen", "${u[0].institut} misst ${u[0].werte.getValue(p).zahl()} % (${d.vz()} Punkte in vier Wochen). " + Waehler.erklaerung(s, p).take(2).map { it.name }.let { g -> if (g.isEmpty()) "" else "Als Gründe gelten: ${g.joinToString(", ")}." } + " Umfragen haben eine Fehlertoleranz.", 3, "bundestag") } }
        val l = s.laender.getValue(s.spieler.land); if (s.chance(0.2)) { val i = Ind.entries.minBy { l.ind.getValue(it.name) }; bericht(s, l.name, "${i.titel}: Druck auf die Landespolitik", "In ${l.name} liegt der Bereich ${i.titel} im Ländervergleich weit hinten (Index ${l.ind.getValue(i.name).zahl(0)} von 100). Verbände fordern ein Konzept.", 2, bildFuer(i.ressort), Ebene.LAND) }
    }
}
