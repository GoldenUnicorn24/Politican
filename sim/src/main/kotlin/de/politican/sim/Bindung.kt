package de.politican.sim

/** Eigener Zufall für das Privatleben. Er hängt nur an Spielstand, Tag und Schlüssel und verändert den Zufall der politischen Welt nicht. */
class Wurf(private var x: Long) {
    fun lang(): Long { x += -0x61c8864680b583ebL; var z = x; z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L; z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L; return z xor (z ushr 31) }
    fun zahl(): Double = (lang() ushr 11) * (1.0 / (1L shl 53))
    fun bis(n: Int): Int = if (n <= 1) 0 else (zahl() * n).toInt()
    fun zwischen(a: Int, b: Int): Int = a + bis(b - a + 1)
    fun <T> aus(l: List<T>): T = l[bis(l.size)]
}
fun Spielstand.wurf(k: String): Wurf = Wurf(seed * 1_000_003L + tag * 7919L + k.hashCode())

/**
 * Tiefe Beziehungen zu erfundenen Figuren: Wesen, Lebensfäden, Vertrauliches, Streit und Versöhnung, Eifersucht, Freundeskreis,
 * Reaktionen auf politische Entscheidungen. Reale Personen nehmen daran nie teil; für sie gelten nur die neutralen Regeln in [Netzwerk].
 */
object Bindung {
    class FadenArt(val id: String, val min: Int, val max: Int, val kreise: String, val titel: String, val worte: List<String>, val frage: String, val anfang: List<String>, val mitte: List<String>, val gut: List<String>, val schlecht: List<String>, val hilfe: String, val wirkung: String)
    class Antwort(val text: String, val art: String, val ergebnis: String)
    class Moment(val id: String, val kreise: String, val anlaesse: Set<String>, val text: String, val antworten: List<Antwort>)
    val FAEDEN: Map<String, FadenArt> by lazy { Inhalt.datenzeilen("faeden.txt").map { val a = it.split("|"); val (lo, hi) = a[1].split("-").map(String::toInt); fun l(i: Int) = a[i].split("^")
        FadenArt(a[0], lo, hi, a[2], a[3], a[4].split(","), a[5], l(6), l(7), l(8), l(9), a[10], a[11]) }.associateBy { it.id } }
    private val ANTWORT = Regex("^(.*?):(zuhoeren|ehrlich|witz|hilfe|privat|ausweichen):(.*)$")
    val MOMENTE: List<Moment> by lazy { Inhalt.datenzeilen("momente.txt").map { z -> val a = z.split("|"); Moment(a[0], a[1], a[2].split(",").toSet(), a[3], a.drop(4).map { ANTWORT.find(it)!!.destructured.let { (t, k, e) -> Antwort(t, k, e) } }) } }
    val SZENEN: Map<String, List<String>> by lazy { Inhalt.datenzeilen("szenen.txt").associate { val a = it.split("|"); a[0] to a.drop(1) } }

    // ------------------------------------------------------------------ Wesen
    class Wesen(val zuege: List<String>, val hobbys: List<String>)
    fun partner(s: Spielstand, p: Person) = s.ich.partnerschaft?.takeIf { it.person == p.id }
    /** Charakter und Vorlieben stehen je Spielstand und Person fest; für Partnerfiguren gelten die gewählten Angaben. */
    fun wesen(s: Spielstand, p: Person): Wesen {
        val w = Wurf(s.seed * 31 + p.id.hashCode()); val z = w.bis(CHARAKTERZUEGE.size); val h = w.bis(HOBBYS.size)
        val zz = listOf(CHARAKTERZUEGE[z], CHARAKTERZUEGE[(z + 1 + w.bis(CHARAKTERZUEGE.size - 1)) % CHARAKTERZUEGE.size]); val hh = listOf(HOBBYS[h], HOBBYS[(h + 1 + w.bis(HOBBYS.size - 1)) % HOBBYS.size])
        val ps = partner(s, p) ?: return Wesen(zz, hh); return Wesen(ps.zuege.distinct().ifEmpty { zz }, ps.hobbys.distinct().ifEmpty { hh })
    }
    /** Alle erfundenen Menschen, zu denen eine persönliche Beziehung möglich ist. */
    fun nah(s: Spielstand, p: Person): Boolean = !p.real && p.aktiv && p.id != ICH && p.beziehung != null && (p.kreis in setOf(Kreis.PRIVAT, Kreis.FAMILIE, Kreis.BERUF) || partner(s, p) != null || p.kreis == Kreis.POLITIK && p.beziehung!!.stufe >= Netzwerk.VERTRAUT)
    fun kreis(s: Spielstand): List<Person> = s.personen.values.filter { nah(s, it) }
    fun freunde(s: Spielstand): List<Person> = kreis(s).filter { it.kreis != Kreis.FAMILIE && partner(s, it) == null && it.beziehung!!.stufe >= Netzwerk.VERTRAUT }
    private fun buchstabe(s: Spielstand, p: Person) = if (partner(s, p) != null) 'L' else when (p.kreis) { Kreis.PRIVAT -> 'P'; Kreis.FAMILIE -> 'F'; Kreis.BERUF -> 'B'; else -> 'X' }
    fun eng(p: Person): Boolean = p.beziehung?.let { !it.distanz && it.streit == null && it.stufe >= Netzwerk.FREUND && it.vertrauen >= 80 && it.sympathie >= 76 && it.begegnungen >= 16 && it.persoenlich >= 8 } == true
    private fun f(s: Spielstand, p: Person, t: String) = Kontakte.fuelle(s, p, t)
    private fun Beziehung.plus(sy: Int = 0, ve: Int = 0, re: Int = 0, lo: Int = 0) { sympathie = (sympathie + sy).coerceIn(0, 100); vertrauen = (vertrauen + ve).coerceIn(0, 100); respekt = (respekt + re).coerceIn(0, 100); loyalitaet = (loyalitaet + lo).coerceIn(0, 100) }
    private fun platz(s: Spielstand) = s.entscheidungen.size < 4 && s.entscheidungen.none { it.art == "bindung" }
    private fun ruhig(s: Spielstand, p: Person) = (s.threads[p.id]?.ungelesen ?: 0) < 2
    private fun schreib(s: Spielstand, p: Person, art: String, extra: Map<String, String> = emptyMap()) { Gespraech.waehle(s, p, art)?.let { z -> var t = z; extra.forEach { (k, v) -> t = t.replace("{$k}", v) }; Kontakte.nachrichtVon(s, p, f(s, p, t)); p.zuletzt = s.tag } }

    // ------------------------------------------------------------------ Kennenlernen: was man voneinander weiß
    fun bekanntes(s: Spielstand, p: Person): List<String> { val w = wesen(s, p); return if (partner(s, p) != null || p.kreis == Kreis.FAMILIE) w.zuege.map { it } + w.hobbys.map { "mag $it" } else p.beziehung?.wissen.orEmpty() }
    /** Jede gemeinsame Zeit zeigt eine neue Seite, bis man sich kennt. */
    fun entdecke(s: Spielstand, p: Person): String {
        val b = p.beziehung ?: return ""; if (p.real || partner(s, p) != null || p.kreis == Kreis.FAMILIE) return ""; val w = wesen(s, p)
        val neu = (listOf("mag ${w.hobbys[0]}", w.zuege[0], "mag ${w.hobbys.last()}", w.zuege.last())).distinct().firstOrNull { it !in b.wissen } ?: return ""
        b.wissen += neu; return if (neu.startsWith("mag ")) " Du erfährst: ${Netzwerk.wer(p)} $neu." else " Du merkst: ${Netzwerk.wer(p)} ist $neu."
    }
    /** Nur was die Spielfigur schon weiß, darf die Oberfläche als passend anzeigen. */
    fun passtBekannt(s: Spielstand, p: Person, art: String): Boolean = !p.real && PASST[art]?.any { h -> "mag $h" in bekanntes(s, p) } == true
    private val PASST = mapOf("sport" to setOf("Laufen", "Radfahren", "Fußball", "Segeln", "Wandern"), "kino" to setOf("Musik", "Theater", "Lesen", "Fotografie"), "spaziergang" to setOf("Wandern", "Fotografie", "Garten", "Laufen"), "tagesausflug" to setOf("Wandern", "Fotografie", "Reisen", "Segeln", "Radfahren"), "wochenende" to setOf("Reisen", "Wandern", "Segeln", "Fotografie"), "kochen" to setOf("Kochen", "Garten"), "essen" to setOf("Kochen", "Reisen"), "spieleabend" to setOf("Schach", "Handwerken", "Lesen"))
    fun passt(s: Spielstand, p: Person, art: String): Boolean = !p.real && PASST[art]?.any { it in wesen(s, p).hobbys } == true
    /** Beschreibt eine gemeinsame Unternehmung als kleine Szene, immer anders als beim letzten Mal. */
    fun szene(s: Spielstand, p: Person, art: String): String {
        val l = SZENEN[art] ?: SZENEN.getValue("treffen"); val alt = p.beziehung?.verlauf?.map { it.text }.orEmpty(); val n = p.beziehung?.gemeinsam?.get(art) ?: 0
        return f(s, p, l[(Wurf(s.seed + p.id.hashCode()).bis(l.size) + n) % l.size]).also { if (it in alt) return it }
    }

    /** Nach privater Zeit: manchmal ein Moment, der eine Antwort verlangt. */
    fun danach(s: Spielstand, p: Person, art: String) {
        if (!nah(s, p) || !platz(s)) return; val w = s.wurf("moment${p.id}"); if (w.zahl() > 0.42) return; val k = buchstabe(s, p)
        val l = MOMENTE.filter { (k in it.kreise || "*" in it.kreise) && ("*" in it.anlaesse || art in it.anlaesse) && s.tag - (s.story.marken["moment:${it.id}:${p.id}"] ?: -9999) > 500 }; if (l.isEmpty()) return
        val m = w.aus(l); s.story.marken["moment:${m.id}:${p.id}"] = s.tag
        s.entscheidungen += Entscheidung(s.neu("d"), "bindung", "Ein Moment mit ${Netzwerk.wer(p)}", f(s, p, m.text), m.antworten.map { Option(f(s, p, it.text)) }, s.tag + 4, false, ref = "moment|${p.id}|${m.id}", person = p.id, vorgabe = m.antworten.indexOfFirst { it.art == "ausweichen" }.let { if (it < 0) 0 else it }, seit = s.tag)
    }
    private val MAG = mapOf("direkt" to "ehrlich", "ehrgeizig" to "ehrlich", "skeptisch" to "ehrlich", "humorvoll" to "witz", "spontan" to "witz", "herzlich" to "privat", "neugierig" to "privat", "zurückhaltend" to "zuhoeren", "besonnen" to "zuhoeren", "diplomatisch" to "zuhoeren", "pflichtbewusst" to "hilfe", "ausdauernd" to "hilfe")

    // ------------------------------------------------------------------ Lebensfäden
    fun faden(p: Person): FadenArt? = p.beziehung?.faden?.let { FAEDEN[it.art] }
    fun beginne(s: Spielstand, p: Person, a: FadenArt) {
        val b = p.beziehung ?: return; val w = s.wurf("faden${p.id}"); b.faden = Faden(a.id, s.tag, 0, s.tag + w.zwischen(12, 24)); b.faeden += a.id; while (b.faeden.size > 8) b.faeden.removeAt(0)
        Kontakte.nachrichtVon(s, p, f(s, p, w.aus(a.anfang)))
    }
    fun moeglich(s: Spielstand, p: Person): List<FadenArt> { val b = p.beziehung ?: return emptyList(); val a = p.alter(s.tag); val k = buchstabe(s, p); return FAEDEN.values.filter { k in it.kreise && a in it.min..it.max && it.id !in b.faeden } }
    private fun fadenWeiter(s: Spielstand, p: Person) {
        val b = p.beziehung!!; val x = b.faden ?: return; val a = FAEDEN[x.art]; if (a == null) { b.faden = null; return }; if (s.tag < x.naechste) return
        if (!ruhig(s, p) && s.tag - x.naechste < 20) return; val w = s.wurf("weiter${p.id}")
        if (x.phase == 0) { x.phase = 1; x.naechste = s.tag + w.zwischen(14, 34); if (b.streit == null) Kontakte.nachrichtVon(s, p, f(s, p, w.aus(a.mitte))); return }
        val gut = w.zahl() < (0.46 + x.hilfe * 0.17).coerceAtMost(0.94); b.faden = null
        if (gut) { p.merke(s.tag, "Gelungen: ${p.vor} ${a.titel}", 4 + x.hilfe * 3); if (x.hilfe > 0) b.plus(3, 3 + x.hilfe, 1, 2) } else p.merke(s.tag, "Es hat nicht geklappt: ${p.vor} ${a.titel}", if (x.hilfe > 0) 4 else -2)
        partner(s, p)?.let { it.zufrieden = (it.zufrieden + if (gut) 5 else -3).coerceIn(0, 100) }
        val l = if (gut) a.gut else a.schlecht; if (b.streit == null) Kontakte.nachrichtVon(s, p, f(s, p, if (x.hilfe > 0) l.last() else l.first()))
        b.verlauf.add(0, Erinnerung(s.tag, if (gut) "${p.vor} ${a.titel}: geschafft" else "${p.vor} ${a.titel}: nicht geklappt", if (gut) 3 else -1))
    }
    fun helfen(s: Spielstand, p: Person): String {
        val b = p.beziehung!!; val x = b.faden ?: return "Gerade braucht ${p.vor} keine Hilfe."; val a = FAEDEN.getValue(x.art); x.hilfe++; b.plus(5, 6, 3, 3); b.begegnungen++; b.persoenlich++
        partner(s, p)?.let { it.naehe = (it.naehe + 4).coerceAtMost(100); it.zufrieden = (it.zufrieden + 5).coerceAtMost(100); it.letzteZeit = s.tag }
        p.merke(s.tag, "Du hast geholfen: ${a.hilfe}", 9); p.zuletzt = s.tag; b.verlauf.add(0, Erinnerung(s.tag, a.hilfe, 5)); Netzwerk.pruefeStufe(s, p); Leben.abgleich(s)
        return f(s, p, a.wirkung) + entdecke(s, p)
    }

    // ------------------------------------------------------------------ Streit und Versöhnung
    fun streite(s: Spielstand, p: Person, grund: String, schwere: Int) {
        val b = p.beziehung ?: return; if (p.real || p.kreis in setOf(Kreis.MEDIEN, Kreis.STAB)) return; val x = b.streit
        if (x == null) { b.streit = Streit(grund, s.tag, schwere.coerceIn(10, 80)); b.verlauf.add(0, Erinnerung(s.tag, "Streit: „$grund“", -5)); s.chronik.add(0, Chronik(s.tag, "Privat", "Streit mit ${p.name}", "„$grund“, sagt ${p.vor}.", privat = true)) } else x.schwere = (x.schwere + schwere / 2).coerceAtMost(90)
        partner(s, p)?.let { it.zufrieden = (it.zufrieden - schwere / 5).coerceAtLeast(0) }; s.threads[p.id]?.let { it.frage = ""; it.optionen = Kontakte.standardoptionen(s, p) }
    }
    /** Aussicht auf Versöhnung 0..100: Vertrauen, Einfühlung und etwas Abstand helfen, Schwere und Druck schaden. */
    fun aussicht(s: Spielstand, p: Person, persoenlich: Boolean): Int { val b = p.beziehung!!; val x = b.streit ?: return 100; val w = wesen(s, p).zuege; val tage = s.tag - x.seit
        return (52 + (if (persoenlich) 22 else 0) + b.vertrauen / 4 + s.spieler.attr[Attr.EMPATHIE.ordinal] / 5 + (if (tage in 2..40) 8 else 0) + (if ("herzlich" in w || "diplomatisch" in w) 8 else 0) - (if ("skeptisch" in w) 8 else 0) - x.schwere - (if (s.tag - x.letzter < 3 && x.letzter > 0) 25 else 0)).coerceIn(4, 96) }
    fun versoehne(s: Spielstand, p: Person, persoenlich: Boolean, malus: Int = 0): Boolean {
        val w = s.wurf("vers${p.id}${p.beziehung?.streit?.versuche}")
        val b = p.beziehung!!; val x = b.streit ?: return true; val ja = w.zahl() * 100 < aussicht(s, p, persoenlich) - malus; x.versuche++; x.letzter = s.tag
        if (!ja) { x.schwere = (x.schwere - if (persoenlich) 14 else 8).coerceAtLeast(5); return false }
        b.streit = null; b.distanz = false; b.rivalitaet = (b.rivalitaet - 15).coerceAtLeast(0); b.plus(5, 7, 3); b.verlauf.add(0, Erinnerung(s.tag, "Ihr habt euch versöhnt", 6)); p.merke(s.tag, "Aussprache nach dem Streit", 9)
        partner(s, p)?.let { it.zufrieden = (it.zufrieden + 12).coerceAtMost(100); it.naehe = (it.naehe + 4).coerceAtMost(100); it.eifersucht = 0; it.grenze = (it.grenze - 1).coerceAtLeast(0) }; s.threads[p.id]?.let { it.optionen = Kontakte.standardoptionen(s, p) }; return true
    }
    /** Termin versäumt: einmal ist ärgerlich, mehrmals wird es ein Streit. */
    fun versetzt(s: Spielstand, p: Person) { if (!nah(s, p)) return; val m = "versetzt:${p.id}"; val n = if (s.tag - (s.story.marken["$m:tag"] ?: -999) < 120) (s.story.marken[m] ?: 0) + 1 else 1; s.story.marken[m] = n; s.story.marken["$m:tag"] = s.tag; if (n >= 2) { streite(s, p, "Du hast mich mehrmals versetzt", 22 + n * 5); s.story.marken[m] = 0 } else if (p.beziehung!!.streit == null && ruhig(s, p)) schreib(s, p, "ruf_versetzt") }

    fun geburtstagVergessen(s: Spielstand, p: Person) { val b = p.beziehung ?: return; b.plus(-4, -3); p.merke(s.tag, "Du hast einen Geburtstag verpasst", -5); if (b.streit == null && ruhig(s, p)) schreib(s, p, "ruf_vergessen") }

    // ------------------------------------------------------------------ Vertrauliches
    private val GEHEIM = mapOf("kuendigung" to "überlegt, alles hinzuwerfen und neu anzufangen", "verliebt" to "hat sich verliebt und weiß nicht, wie es weitergeht", "geld" to "hat sich Geld geliehen und schämt sich dafür", "ausland" to "hat eine Zusage aus dem Ausland und noch niemandem davon erzählt", "zweifel" to "zweifelt daran, ob der eingeschlagene Weg der richtige ist", "brief" to "hat einen alten Brief gefunden, der vieles in der Familie erklärt")
    fun geheimnis(art: String) = GEHEIM[art] ?: ""
    private val GEHEIMTEXT = mapOf("kuendigung" to "Ich muss dir etwas sagen, das unter uns bleibt: Ich überlege, alles hinzuwerfen und neu anzufangen.", "verliebt" to "Bitte erzähl das niemandem: Ich habe mich verliebt. Und ich habe keine Ahnung, was ich jetzt mache.", "geld" to "Das ist mir unangenehm, aber du sollst es wissen: Ich habe mir Geld geliehen. Bitte behalte es für dich.", "ausland" to "Ich habe eine Zusage aus dem Ausland. Du bist die erste Person, der ich es sage. Bitte noch zu niemandem ein Wort.", "zweifel" to "Unter uns: Ich weiß nicht mehr, ob mein Weg der richtige ist. Das habe ich noch niemandem gesagt.", "brief" to "Ich habe einen alten Brief gefunden, der in unserer Familie vieles erklärt. Bitte sag es niemandem, bis ich weiß, was ich damit mache.")
    fun anvertrauen(s: Spielstand, p: Person): String {
        val b = p.beziehung!!; val was = when { s.ich.stress > 60 -> "wie sehr dir gerade alles zu viel ist"; s.ich.schulden > 10000 -> "dass dir deine Schulden Sorgen machen"; s.kandidaturen.any { it.status == "angemeldet" } -> "wie groß deine Angst ist, bei der Aufstellung zu scheitern"; s.ich.glaub < 35 -> "dass du eine Entscheidung bereust"; else -> "dass du manchmal zweifelst, ob du der richtige Mensch für die Politik bist" }
        b.vertraulich += Vertrauliches("eigen", s.tag, true); while (b.vertraulich.size > 10) b.vertraulich.removeAt(0); b.plus(4, 8, 1, 4); s.ich.stress = (s.ich.stress - 8).coerceAtLeast(0); b.begegnungen++; b.persoenlich++; p.zuletzt = s.tag; b.verlauf.add(0, Erinnerung(s.tag, "Du hast dich anvertraut", 6)); partner(s, p)?.let { it.naehe = (it.naehe + 4).coerceAtMost(100) }
        Netzwerk.pruefeStufe(s, p); Leben.abgleich(s); return "Du erzählst ${Netzwerk.wer(p)}, $was. Danach ist dir leichter."
    }
    private fun vertrautSichAn(s: Spielstand, p: Person) { val b = p.beziehung!!; val w = s.wurf("geheim${p.id}"); val art = w.aus(GEHEIM.keys.filter { g -> b.vertraulich.none { it.art == g } && !(g == "verliebt" && partner(s, p) != null) }.ifEmpty { return }); b.vertraulich += Vertrauliches(art, s.tag, false); b.plus(2, 4); val t = Kontakte.nachrichtVon(s, p, GEHEIMTEXT.getValue(art), listOf(ChatOption("Das bleibt unter uns.", "geheimnis", "herzlich"), ChatOption("Danke, dass du es mir sagst.", "geheimnis", "herzlich"), ChatOption("Wie kann ich dir helfen?", "hilfe", "herzlich"))); return t }
    private fun neugier(s: Spielstand) {
        val l = kreis(s).filter { p -> p.beziehung!!.vertraulich.any { !it.eigen && it.stand == "offen" && s.tag - it.tag in 12..220 } }; if (l.isEmpty()) return; val w = s.wurf("neugier"); val p = w.aus(l); val q = kreis(s).filter { it.id != p.id && partner(s, it) == null && it.beziehung!!.stufe >= Netzwerk.BERUFLICH }.let { if (it.isEmpty()) return else w.aus(it) }
        val v = p.beziehung!!.vertraulich.first { !it.eigen && it.stand == "offen" }
        s.entscheidungen += Entscheidung(s.neu("d"), "bindung", "${q.vor} fragt nach ${p.vor}", "${q.vor} fragt dich: „Mit ${p.vor} stimmt doch etwas nicht. Weißt du, was los ist?“ Du weißt: ${p.vor} ${geheimnis(v.art)}. Versprochen hast du Stillschweigen.", listOf(Option("Nichts sagen und auf ${p.vor} verweisen"), Option("Ausweichen: „Mir ist nichts aufgefallen“"), Option("Im Vertrauen erzählen")), s.tag + 6, false, ref = "geheim|${p.id}|${v.art}|${q.id}", person = q.id, vorgabe = 0, seit = s.tag)
    }

    // ------------------------------------------------------------------ Freundeskreis
    /** Einladung an mehrere: die gewählte Person und bis zu vier weitere aus dem eigenen Kreis. */
    fun runde(s: Spielstand, p: Person): List<String> { val w = s.wurf("runde${p.id}"); return listOf(p.id) + kreis(s).filter { it.id != p.id && it.beziehung!!.stufe >= Netzwerk.BERUFLICH && it.beziehung!!.streit == null && !it.beziehung!!.distanz && it.kreis != Kreis.FAMILIE }.sortedByDescending { it.beziehung!!.sympathie + w.bis(40) }.take(4).map { it.id } }
    fun rundeNachher(s: Spielstand, ids: List<String>): String {
        val l = ids.mapNotNull { s.personen[it] }.filter { it.aktiv }; val w = s.wurf("rundeende"); var text = ""
        for (i in l.indices) for (j in i + 1 until l.size) { val a = l[i]; val b = l[j]; val v = ((a.netz[b.id] ?: 45) + w.zwischen(-6, 16)).coerceIn(0, 100); a.netz[b.id] = v; b.netz[a.id] = v; if (v < 34 && text.isEmpty() && platz(s)) { text = " Nur zwischen ${a.vor} und ${b.vor} fällt ein scharfes Wort."; s.entscheidungen += Entscheidung(s.neu("d"), "bindung", "${a.vor} und ${b.vor} haben sich gestritten", "Beide erzählen dir ihre Seite. Beide erwarten, dass du etwas dazu sagst.", listOf(Option("Beide an einen Tisch holen"), Option("Zu ${a.vor} halten"), Option("Zu ${b.vor} halten"), Option("Dich heraushalten")), s.tag + 7, false, ref = "zwei|${a.id}|${b.id}", person = a.id, vorgabe = 3, seit = s.tag) } }
        if (text.isEmpty() && l.size >= 2) { val (a, b) = l.shuffledMit(w).take(2); if ((a.netz[b.id] ?: 0) > 58) text = " ${a.vor} und ${b.vor} verstehen sich blendend." }
        return text
    }
    private fun <T> List<T>.shuffledMit(w: Wurf): List<T> { val r = toMutableList(); for (i in r.lastIndex downTo 1) { val j = w.bis(i + 1); val x = r[i]; r[i] = r[j]; r[j] = x }; return r }
    fun vorstellen(s: Spielstand, p: Person): String {
        if (kreis(s).count { it.kreis == Kreis.PRIVAT } >= 14) return "${p.vor} überlegt, aber eigentlich kennst du schon alle."
        val a = s.spieler.alter(s.tag); val q = Personal.fiktiv(s, null, s.spieler.land, (a - 8).coerceIn(18, 80)..(a + 9).coerceIn(20, 85), Kreis.PRIVAT, 48, s.ich.gemeinde); q.ziel = ""; val b = Personal.kenne(s, q, 47, 38); b.stufe = Netzwerk.BEKANNT; q.netz[p.id] = 62; p.netz[q.id] = 62
        b.verlauf.add(0, Erinnerung(s.tag, "Vorgestellt durch ${p.vor}", 3)); val w = wesen(s, q); b.wissen += "mag ${w.hobbys[0]}"; Kontakte.nachrichtVon(s, q, "Hallo ${s.spieler.vor}, hier ist ${q.vor}. ${p.vor} meinte, wir sollten uns kennenlernen. Kaffee?#treffen"); return "${p.vor} stellt dir ${q.name} vor. Ihr habt sofort ein Thema: ${w.hobbys[0]}."
    }

    // ------------------------------------------------------------------ Eifersucht in der Partnerschaft
    /** Private Zeit mit anderen zählt nur, wenn die eigene Beziehung dabei zu kurz kommt. */
    fun andere(s: Spielstand, p: Person) { val ps = Leben.paar(s) ?: return; if (p.kreis == Kreis.FAMILIE || p.id == ps.person || p.real) return; val lang = s.tag - ps.letzteZeit; val w = wesen(s, s.personen[ps.person] ?: return).zuege; val x = (if (lang > 14) 14 else if (lang > 6) 8 else 2) + (if ("skeptisch" in w) 3 else 0) - (if ("besonnen" in w || "humorvoll" in w) 3 else 0); ps.eifersucht = (ps.eifersucht + x).coerceIn(0, 100); ps.anlass = p.id }
    private fun eifersucht(s: Spielstand) {
        val ps = Leben.paar(s) ?: return; val p = s.personen[ps.person] ?: return; ps.eifersucht = (ps.eifersucht - if (s.tag - ps.letzteZeit <= 7) 7 else 1).coerceAtLeast(0)
        if (ps.eifersucht < 42 || !platz(s) || s.tag - (s.story.marken["eifersucht"] ?: -999) < 60 || p.beziehung?.streit != null) return; val q = s.personen[ps.anlass] ?: return; s.story.marken["eifersucht"] = s.tag
        s.entscheidungen += Entscheidung(s.neu("d"), "bindung", "${p.vor} fühlt sich zurückgesetzt", "„Du hast in letzter Zeit viel Zeit für ${q.vor}. Für uns bleibt der Rest.“ ${p.vor} sagt das ruhig, aber es ist ernst gemeint.", listOf(Option("Einen festen Abend für euch zwei einplanen"), Option("${p.vor} und ${q.vor} miteinander bekannt machen"), Option("Erklären, dass Freundschaften dir wichtig sind"), Option("Abwinken")), s.tag + 5, false, ref = "eifer|${p.id}|${q.id}", person = p.id, vorgabe = 3, seit = s.tag)
    }

    // ------------------------------------------------------------------ Politik wirkt ins Private
    /** Ein Gesetz der Spielfigur tritt in Kraft: Wer nah ist und stark anders oder ganz genauso denkt, meldet sich. */
    fun gesetz(s: Spielstand, titel: String, naehe: (Person) -> Double) {
        val l = kreis(s).filter { it.beziehung!!.stufe >= Netzwerk.BERUFLICH }.map { it to naehe(it) }.sortedByDescending { kotlin.math.abs(it.second) }.take(3); var n = 0
        for ((p, x) in l) { val b = p.beziehung!!; if (n >= 2 || kotlin.math.abs(x) < 34 || s.tag - (s.story.marken["gesetz:${p.id}"] ?: -999) < 50) continue; s.story.marken["gesetz:${p.id}"] = s.tag; n++
            if (x > 0) { b.plus(2, 1, 5, 2); p.merke(s.tag, "Stolz auf dein Gesetz „$titel“", 6); if (b.streit == null && ruhig(s, p)) schreib(s, p, "ruf_gesetz_gut", mapOf("gesetz" to titel)) }
            else { val hart = x < -58 && wesen(s, p).zuege.any { it in setOf("direkt", "skeptisch", "ehrgeizig") }; b.plus(-4, -3, -2); p.merke(s.tag, "Dein Gesetz „$titel“ hat enttäuscht", -9); if (hart) streite(s, p, "Dein Gesetz „$titel“ war für mich ein Bruch", 30); if (ruhig(s, p)) schreib(s, p, "ruf_gesetz_schlecht", mapOf("gesetz" to titel)) } }
    }
    fun neuesAmt(s: Spielstand, titel: String) { val l = kreis(s).filter { it.beziehung!!.streit == null }.sortedByDescending { (if (partner(s, it) != null) 200 else 0) + it.beziehung!!.gesamt }.take(2); for (p in l) if (ruhig(s, p)) schreib(s, p, "ruf_amt", mapOf("amtneu" to titel)) }
    fun niederlage(s: Spielstand) { kreis(s).filter { it.beziehung!!.streit == null && it.beziehung!!.stufe >= Netzwerk.VERTRAUT }.maxByOrNull { (if (partner(s, it) != null) 200 else 0) + it.beziehung!!.gesamt }?.let { if (ruhig(s, it)) schreib(s, it, "ruf_niederlage") } }

    // ------------------------------------------------------------------ Entscheidungen
    fun entscheide(s: Spielstand, ref: String, opt: Int): String {
        val r = ref.split("|"); val p = s.personen[r.getOrNull(1)] ?: return "Der Moment ist vorbei."; val b = p.beziehung ?: return "Der Moment ist vorbei."; val ps = partner(s, p)
        when (r[0]) {
            "moment" -> { val a = MOMENTE.firstOrNull { it.id == r[2] }?.antworten?.getOrNull(opt) ?: return "Der Moment ist vorbei."; val gern = wesen(s, p).zuege.any { MAG[it] == a.art }
                when { a.art == "ausweichen" -> b.plus(-1, -2); gern -> b.plus(5, 7, 2); else -> b.plus(3, 3, 1) }; if (a.art == "hilfe" && r[2] == "rechnung") s.ich.konto -= 25; ps?.let { it.naehe = (it.naehe + if (a.art == "ausweichen") -1 else if (gern) 4 else 2).coerceIn(0, 100); it.zufrieden = (it.zufrieden + if (a.art == "ausweichen") -3 else 3).coerceIn(0, 100) }
                p.merke(s.tag, if (a.art == "ausweichen") "Du bist im Gespräch ausgewichen" else "Ein gutes Gespräch zur richtigen Zeit", if (a.art == "ausweichen") -3 else if (gern) 8 else 5); Netzwerk.pruefeStufe(s, p); Leben.abgleich(s); return f(s, p, a.ergebnis) + if (gern && a.art != "ausweichen") " Genau das hat ${p.vor} gebraucht." else "" }
            "geheim" -> { val v = b.vertraulich.firstOrNull { it.art == r[2] && it.stand == "offen" } ?: return "Darüber spricht niemand mehr."; val q = s.personen[r.getOrNull(3)]
                if (opt < 2) { v.stand = "gehalten"; b.plus(3, 8, 3, 4); p.merke(s.tag, "Du hast ein Geheimnis bewahrt", 12); if (opt == 1) q?.beziehung?.plus(0, -1); return "Du hältst dein Wort. ${p.vor} erfährt davon und ist dir dankbar." }
                v.stand = "erzaehlt"; q?.beziehung?.plus(1, 1); return if (s.wurf("verrat${p.id}").zahl() < 0.65) { b.plus(-10, -20, -6, -8); p.merke(s.tag, "Du hast ein Geheimnis weitererzählt", -18); streite(s, p, "Du hast mein Geheimnis weitererzählt", 48); "Es macht die Runde. Am Abend weiß ${p.vor}, von wem es kam." } else "${q?.vor ?: "Dein Gegenüber"} nickt und behält es für sich. Diesmal." }
            "zwei" -> { val q = s.personen[r[2]] ?: return "Der Streit ist vergessen."; val c = q.beziehung ?: return "Der Streit ist vergessen."; fun netz(v: Int) { p.netz[q.id] = v; q.netz[p.id] = v }
                return when (opt) { 0 -> if (s.wurf("zwei${p.id}").zahl() < 0.4 + s.spieler.attr[Attr.VERHANDLUNG.ordinal] / 200.0) { netz(60); b.plus(3, 5, 5); c.plus(3, 5, 5); Leben.lerne(s, Attr.EMPATHIE, 8); "Es wird laut, dann leise, dann lachen beide. Das hast du gut gemacht." } else { netz(28); b.plus(0, 1, 2); c.plus(0, 1, 2); "Sie reden, einigen sich aber nicht. Beide rechnen dir den Versuch an." }
                    1 -> { b.plus(4, 4); c.plus(-7, -8); q.merke(s.tag, "Du hast dich auf die andere Seite gestellt", -9); "${p.vor} ist froh, ${q.vor} enttäuscht." }; 2 -> { c.plus(4, 4); b.plus(-7, -8); p.merke(s.tag, "Du hast dich auf die andere Seite gestellt", -9); "${q.vor} ist froh, ${p.vor} enttäuscht." }; else -> { b.plus(-1, -1); c.plus(-1, -1); "Die beiden müssen das selbst klären." } } }
            "eifer" -> { val q = s.personen[r[2]]; ps ?: return "Das hat sich erledigt."
                return when (opt) { 0 -> { ps.eifersucht = 8; ps.zufrieden = (ps.zufrieden + 9).coerceAtMost(100); Leben.partnerAbend(s)?.let { t -> s.termine += Termin(s.neu("t"), t, 2, "Abend nur für euch zwei", "", "partner", listOf(p.id), privat = true, vorbereitung = 1) }; "${p.vor} lächelt zum ersten Mal an diesem Tag. Der Abend steht im Kalender." }
                    1 -> { ps.eifersucht = 15; ps.zufrieden = (ps.zufrieden + 5).coerceAtMost(100); q?.let { p.netz[it.id] = 60; it.netz[p.id] = 60; it.beziehung?.plus(2, 2) }; "Ihr kocht zu dritt. Hinterher sagt ${p.vor}: „Jetzt verstehe ich, warum du ${q?.vor ?: "sie"} magst.“" }
                    2 -> if ("besonnen" in wesen(s, p).zuege || ps.zufrieden > 60) { ps.eifersucht = 20; b.plus(0, 2, 3); "${p.vor} denkt darüber nach und findet, du hast recht. Mit Maß." } else { ps.eifersucht = 34; ps.zufrieden = (ps.zufrieden - 4).coerceAtLeast(0); "${p.vor} hört es sich an, wirkt aber nicht überzeugt." }
                    else -> { streite(s, p, "Du nimmst mich nicht ernst", 32); ps.eifersucht = 30; "„Schon gut“, sagt ${p.vor}. Es ist nicht gut." } } }
            "krise" -> return if (opt == 0) { s.ich.stress = (s.ich.stress - 16).coerceAtLeast(0); s.ich.zufrieden = (s.ich.zufrieden + 5).coerceAtMost(100); b.plus(3, 6, 0, 3); b.verlauf.add(0, Erinnerung(s.tag, "${p.vor} war in einer schweren Zeit für dich da", 6)); "${p.vor} kommt vorbei, bringt Suppe mit und nimmt dir einen Abend lang alles ab." } else { b.plus(0, -1); "Du sagst, dass du zurechtkommst. ${p.vor} fragt in ein paar Tagen noch einmal." }
        }
        return "Erledigt."
    }

    // ------------------------------------------------------------------ Zeitablauf
    fun tag(s: Spielstand) {
        val d = s.tag.datum; val ich = s.spieler.geb.datum
        s.aemterVon(ICH).filter { s.tag - it.seit in 0..2 && it.seit > s.szenario.start + 1 && it.typ.rang >= 15 }.maxByOrNull { it.typ.rang }?.let { a -> val k = "amtsruf:${a.typ}"; if (s.tag - (s.story.marken[k] ?: -9999) > 300) { s.story.marken[k] = s.tag; neuesAmt(s, s.amtstitel(a)) } }
        s.wahlen.firstOrNull { it.tag == s.tag && it.ich?.gewaehlt == false }?.let { niederlage(s) }
        if (d.dayOfMonth == ich.dayOfMonth && d.monthValue == ich.monthValue) kreis(s).filter { it.beziehung!!.streit == null }.sortedByDescending { (if (partner(s, it) != null) 200 else 0) + it.beziehung!!.gesamt }.take(3).forEach { schreib(s, it, "ruf_geburtstag") }
        for (p in kreis(s)) { val b = p.beziehung!!; if (b.faden != null) fadenWeiter(s, p)
            if (partner(s, p) == null && b.stufe >= Netzwerk.VERTRAUT && b.streit == null) { val g = (s.tag + 6).datum; val x = p.geb.datum; if (x.dayOfMonth == g.dayOfMonth && x.monthValue == g.monthValue) s.termine += Termin(s.neu("t"), s.tag + 6, 2, "Geburtstag von ${p.name}", "", "geburtstag", listOf(p.id), privat = true) } }
    }
    fun woche(s: Spielstand) {
        val w = s.wurf("woche"); val l = kreis(s); eifersucht(s)
        for (p in l) { val b = p.beziehung!!; val x = b.streit ?: continue; val t = s.tag - x.seit; x.schwere = (x.schwere - 1).coerceAtLeast(5); if (t in 21..27 && b.stufe >= Netzwerk.VERTRAUT && ruhig(s, p)) schreib(s, p, "ruf_streit"); if (t > 75) { b.plus(-1, -1); if (t > 150 && x.schwere <= 12) b.streit = null } }
        // Höchstens ein Anstoß je Woche, damit Nachrichten etwas bedeuten.
        val frei = l.filter { it.beziehung!!.streit == null && !it.beziehung!!.distanz && ruhig(s, it) }; if (frei.isEmpty()) return
        val stufe = frei.filter { it.beziehung!!.stufe >= Netzwerk.VERTRAUT || partner(s, it) != null }
        when {
            s.ich.stress > 74 && platz(s) && stufe.isNotEmpty() && s.tag - (s.story.marken["krise"] ?: -999) > 50 -> { s.story.marken["krise"] = s.tag; val p = stufe.maxBy { it.beziehung!!.vertrauen }; s.entscheidungen += Entscheidung(s.neu("d"), "bindung", "${p.vor} macht sich Sorgen", "„Du klingst, als würdest du seit Wochen nicht richtig schlafen. Lass mich dir etwas abnehmen, ja?“", listOf(Option("Hilfe annehmen"), Option("Danke, es geht schon")), s.tag + 5, false, ref = "krise|${p.id}", person = p.id, vorgabe = 1, seit = s.tag) }
            l.count { it.beziehung!!.faden != null } < 3 && w.zahl() < 0.17 -> frei.filter { it.beziehung!!.faden == null && it.beziehung!!.stufe >= Netzwerk.BERUFLICH }.ifEmpty { null }?.let { k -> val p = w.aus(k); moeglich(s, p).ifEmpty { p.beziehung!!.faeden.clear(); null }?.let { beginne(s, p, w.aus(it)) } }
            w.zahl() < 0.10 && platz(s) -> neugier(s)
            w.zahl() < 0.09 -> stufe.filter { p -> p.beziehung!!.vertrauen >= 58 && p.beziehung!!.vertraulich.none { !it.eigen && (it.stand == "offen" || s.tag - it.tag < 400) } }.ifEmpty { null }?.let { vertrautSichAn(s, w.aus(it)) }
            w.zahl() < 0.08 -> stufe.filter { s.tag - it.zuletzt > 60 }.ifEmpty { null }?.let { schreib(s, w.aus(it), "ruf_lange") }
        }
    }
    /** Alte Merker verfallen, damit der Spielstand über Jahrzehnte klein bleibt. */
    fun monat(s: Spielstand) { s.story.marken.entries.removeAll { (k, v) -> (k.startsWith("moment:") || k.startsWith("gesetz:") || k.startsWith("versetzt:")) && s.tag - v > 700 && !(k.startsWith("versetzt:") && !k.endsWith(":tag")) || k.startsWith("versetzt:") && k.substringAfter(":").substringBefore(":") !in s.personen } }
}
