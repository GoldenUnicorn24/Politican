package de.politican.sim

/** Gespräche ohne Sprachmodell: verstehen, Rückfragen behalten, Antworten aus Kern, Anschluss und Bezug auf den Spielstand bauen. */
object Gespraech {
    // ------------------------------------------------------------------ Verstehen
    private val W: List<Pair<String, List<String>>> = listOf(
        "treffen" to listOf("treffen", "kaffee trinken", " einen kaffee", " kaffee?", "essen gehen", "verabred", "zeit für mich", "zeit für uns", "hast du zeit", "hast du heute", "vorbeikommen", "spazieren", "sehen wir uns", "sehen uns", "wiedersehen", "was unternehmen", "etwas unternehmen", "ins kino", "komm doch", "kommst du mit"),
        "termin" to listOf("termin", "gespräch vereinbaren", "sprechstunde"), "unterstuetzung" to listOf("unterstütz", "stimme für", "stimmst du", "hilfst du mir", "rückendeckung", "wähl mich", "wählst du mich", "empfehl"),
        "entschuldigung" to listOf("entschuldig", "tut mir leid", "tut mir so leid", "sorry", "verzeih", "mein fehler", "war nicht fair von mir", "vertragen"), "dank" to listOf("danke", "dank dir", "vielen dank", "dankeschön"),
        "rat" to listOf(" rat ", "ratschlag", "tipp", "was würdest du", "was soll ich", "empfiehlst", "was rätst"), "zuneigung" to listOf("liebe dich", "lieb dich", "vermisse dich", "vermiss dich", "denke an dich", "denk an dich", "hab dich lieb", "habe dich lieb", "freue mich auf dich", "du fehlst mir"),
        "kummer" to listOf("mir geht es schlecht", "mir geht's schlecht", "mir gehts schlecht", "geht es mir nicht gut", "geht mir nicht gut", "bin traurig", "bin fertig", "völlig fertig", "total fertig", "bin müde", "bin erschöpft", "bin einsam", "habe angst", "hab angst", "kann nicht mehr", "zu viel", "überfordert", "stress", "gestresst", "katastrophe", "schlimmer tag", "schlechter tag", "scheißtag", "verloren", "geweint", "verzweifelt", "deprimiert", "abgelehnt", "ist gestorben", "trennung", "furchtbar", "schrecklich", "nicht so gut", "nicht gut"),
        "freude" to listOf("gewonnen", "geschafft", "bin glücklich", "bin so glücklich", "freue mich", "freu mich", "habe bestanden", "gute nachricht", "gute neuigkeit", "tolle neuigkeit", "bester tag", "hurra", "juhu", "yeah", "befördert", "wurde gewählt", "bin gewählt"),
        "wohl" to listOf("mir geht es gut", "mir geht's gut", "mir gehts gut", "geht mir gut", "geht mir super", "sehr gut", "ganz gut", "läuft super", "läuft gut", "alles gut", "alles bestens", "kann nicht klagen"),
        "kritik" to listOf("kritik", "das ist falsch", "falsch von dir", "enttäuscht von dir", "mich enttäuscht", "mich wirklich enttäuscht", "mich echt enttäuscht", "du enttäuschst", "ärgert mich", "ärgere mich über dich", "nicht einverstanden", "unmöglich von dir", "problem mit dir", "problem mit", "finde ich nicht gut", "war nicht in ordnung", "sauer auf dich"),
        "lob" to listOf("super", "klasse", "großartig", "toll gemacht", "gut gemacht", "respekt", "stark von dir", "glückwunsch", "gratul", "stolz auf dich", "du bist toll", "du bist lieb", "bewundere", "beeindruck"),
        "erinnerung" to listOf("weißt du noch", "erinnerst du dich", "damals als", "letztes mal", "war schön mit dir", "unser abend", "unser ausflug", "unser urlaub"), "hilfe" to listOf("kann ich dir helfen", "wie kann ich helfen", "wie kann ich dir helfen", "brauchst du hilfe", "ich helfe dir", "soll ich dir helfen", "kann ich etwas für dich tun", "bin für dich da"),
        "faden" to listOf("wie läuft es mit", "gibt es was neues", "gibt es etwas neues", "was neues", "erzähl mal", "erzähl von dir", "erzähl doch", "hat es geklappt", "wie weit bist du", "wie steht es um", "wie ging es weiter"), "hobby" to listOf("hobby", "hobbys", "freizeit", "was machst du gern", "was machst du so", "was magst du"),
        "beruf" to listOf("deine arbeit", "dein job", "deinem job", "beruflich", "deine kollegen", "auf der arbeit", "im büro"), "beziehung" to listOf("was bin ich für dich", "was sind wir", "magst du mich", "sind wir freunde", "wie findest du mich", "vertraust du mir", "unsere freundschaft", "unsere beziehung"),
        "sauer" to listOf("sauer auf mich", "böse auf mich", "bist du sauer", "bist du böse", "alles okay zwischen uns", "alles gut zwischen uns"),
        "geheimnis" to listOf("unter uns", "bleibt unter uns", "geheimnis", "sag es niemandem", "erzähl es niemandem", "behalte ich für mich", "im vertrauen"), "witz" to listOf("witz", "haha", "hihi", "lustig", "😂", "🤣", "😄"),
        "alltag" to listOf("dein tag", "wie war", "wochenende", "was hast du gemacht", "was machst du gerade", "was machst du heute"), "abschied" to listOf("tschüss", "bis dann", "bis bald", "bis später", "bis morgen", "gute nacht", "mach's gut", "machs gut", "schlaf gut"),
        "position" to listOf("was hältst", "was denkst du", "deine meinung", "meinung", "position", "wie stehst", "unser kurs", "wie siehst du"), "lage" to listOf("was steht an", "die lage", "überblick", "welche termine"), "presse" to listOf("interview", "bericht", "artikel", "zitat"),
        "wahl" to listOf("wahlkampf", "umfrage", "kandidat", "kandidier", "die wahl", "wahlen", "wahlabend"), "essen" to listOf("hunger", "gegessen", "kochst", "lecker", "pizza", "kuchen"), "wetter" to listOf("wetter", "regnet", "regen", "sonne", "schnee", "kalt draußen"), "geld" to listOf("geld", "teuer", "gehalt", "pleite", "schulden"), "kind" to listOf("die kinder", "unser kind", "unsere tochter", "unser sohn", "meine tochter", "mein sohn"),
        "smalltalk" to listOf("wie geht", "wie läuft", "alles klar", "was gibt", "wie fühlst", "alles okay"), "gruss" to listOf("hallo", " hi ", "moin", " hey ", " na ", "guten morgen", "guten tag", "guten abend", "servus", "grüß dich", "huhu"),
    )
    /** Bei Gleichstand gewinnt das Bestimmtere. Grüße und Plauderei treten hinter jede andere Absicht zurück. */
    private val RANG = W.mapIndexed { i, x -> x.first to i }.toMap()
    private val LEICHT = setOf("gruss", "smalltalk", "dank", "lob", "wetter", "essen", "position", "witz")
    private val THEMEN = mapOf(0 to listOf("wirtschaft", "betriebe", "marktwirt", "industrie", "mittelstand"), 1 to listOf("sozial", "rente", "bürgergeld", "armut", "miete", "wohnungsbau", "wohnungsnot", "pflegevers"), 2 to listOf("steuer", "abgaben"), 3 to listOf("energie", "strom", "windrad", "windräder", "windkraft", "solar", "heizung", "heizungsgesetz", "atom", "gaspreis"), 4 to listOf("schule", "bildung", "kita", "lehrer", "lehrkr", "universität"), 5 to listOf("migration", "asyl", "integration", "zuwander", "flücht"), 6 to listOf("polizei", "sicherheit", "kriminal"), 7 to listOf("digital", "internet", "künstliche intell", "glasfaser"), 8 to listOf("europa", " eu "), 9 to listOf("bundeswehr", "verteidigung", "wehrpflicht", "nato"), 10 to listOf("klima", "umwelt", "naturschutz"), 11 to listOf("bürgerrecht", "freiheit", "gleichstell", "cannabis"), 12 to listOf("föderal", "bundesländer", "kommunen"), 13 to listOf("bahn", "straßen", "verkehr", "busse", "radweg", "brücke", "tempolimit", "autobahn"))
    private val GROB = listOf("idiot", "dumm", "lügner", "lügst", "versager", "unfähig", "schäm dich", "halt den mund", "halt die klappe", "hau ab", "verpiss", "arsch", "fick dich", "blöde kuh", "hasse dich", "miststück", "penner")
    private val JA = Regex("^(ja|jo|jap|jep|klar|na klar|gern|gerne|sehr gern|natürlich|auf jeden fall|ok|okay|passt|abgemacht|bin dabei|unbedingt|sicher|mach ich|mache ich|logisch|immer)(?![a-zäöüß])")
    private val NEIN = Regex("^(nein|nee|nö|ne|leider nicht|leider nein|geht nicht|kann nicht|kann leider nicht|lieber nicht|ein andermal|diesmal nicht|heute nicht|keine zeit|schaffe ich nicht|sorry, keine|tut mir leid, keine|eher nicht)(?![a-zäöüß])")
    private val INTIM = listOf("sex", "nackt", "nacktfoto", "ausziehen", "strippen", "geil", "fummeln", "blasen", "vögeln", "ficken")
    private val NOT = listOf("umbringen", "nicht mehr leben", "das leben nehmen", "will sterben", "möchte sterben", "suizid", "selbstmord", "mir etwas antun", "mir was antun", "selbst verletz", "mich ritzen", "mich verletzen")
    /** Große Schritte gehören in ein Gespräch im Spiel, damit niemand im Chat aus Versehen heiratet. */
    private val SCHRITT = Regex("(heirate mich|heiraten|ziehst du zu mir|zu mir ziehen|zusammenziehen|zusammen ziehen|mit mir zusammen sein|mit mir gehen|ein paar sein|verloben|kinder (haben|bekommen)|kind (haben|bekommen)|mache schluss|mach schluss|schluss machen|will mich trennen|trenne mich|uns trennen)")
    private val WERBIST = listOf("bist du eine ki", "bist du ein bot", "bist du ein mensch", "bist du echt", "bist du real", "sprachmodell", "chatgpt", "bist du programmiert")
    private val POS = Regex("(?<![a-zäöüß])(gut|super|toll|prima|schön|bestens|glücklich|zufrieden|entspannt|wunderbar|klasse|spitze|fantastisch|herrlich)(?![a-zäöüß])"); private val NEG = Regex("(?<![a-zäöüß])(schlecht|mies|müde|traurig|stressig|anstrengend|schlimm|furchtbar|mist|scheiße|kaputt|schwer|einsam|krank|genervt|blöd|bescheiden)(?![a-zäöüß])")
    private val BILD = Regex("[\\x{1F300}-\\x{1FAFF}\\x{2600}-\\x{27BF}]"); fun emoji(t: String) = BILD.containsMatchIn(t)
    fun stimmung(text: String): Int { val t = text.lowercase(); val n = Regex("(nicht|kein|keine|nie|gar nicht) (so |ganz |besonders |mehr |wirklich )?(gut|toll|schön|schlecht|schlimm|glücklich|zufrieden)").find(t); if (n != null) return if (n.groupValues[3] in setOf("schlecht", "schlimm")) 1 else -1; val p = POS.findAll(t).count(); val m = NEG.findAll(t).count(); return if (p > m) 1 else if (m > p) -1 else 0 }

    fun deute(text: String): Kontakte.Absicht {
        val roh = text.lowercase().replace('’', '\'').trim(); val t = " " + roh.replace(Regex("[.,!?;:…\"„“()]"), " ").replace(Regex("\\s+"), " ") + " "
        fun hat(l: List<String>) = l.any { t.contains(it) }
        val f = THEMEN.entries.firstOrNull { (_, w) -> w.any { t.contains(it) } }?.key
        val grob = GROB.any { w -> t.contains(w) && !t.contains("nicht $w") && !t.contains("ich $w") && !t.contains("ich bin so $w") }; val ton = when { grob -> "schroff"; hat(listOf("bitte", "danke", "lieb", "freu", "gern", "herzlich")) -> "herzlich"; text.count { it == '!' } > 1 -> "drängend"; else -> "sachlich" }
        val zu = if (JA.containsMatchIn(roh)) 1 else if (NEIN.containsMatchIn(roh)) -1 else 0; val st = stimmung(roh)
        val tr = W.map { (a, w) -> a to w.filter { t.contains(it) }.sumOf { 6 + it.trim().length } - (if (a in LEICHT) 7 else 0) }.filter { (a, x) -> x > (if (a in LEICHT) -7 else 0) }.sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { RANG[it.first] })
        var art = when { hat(NOT) -> "notfall"; hat(WERBIST) -> "echt"; INTIM.any { t.contains(" $it") } -> "grenze"; grob -> "angriff"; SCHRITT.containsMatchIn(t) -> "schritt"; else -> tr.firstOrNull()?.first ?: if (f != null) "thema" else if (zu > 0) "ja" else if (zu < 0) "nein" else if (text.contains("?")) "frage" else if (st > 0) "wohl" else if (st < 0) "kummer" else "offen" }
        if (art in setOf("smalltalk", "position", "offen", "gruss", "frage", "wahl") && f != null) art = "thema"
        // „Wie war dein Tag“ fragt, „Mein Tag war schlecht“ erzählt.
        if (art == "alltag" && !text.contains("?") && t.contains(" mein ")) art = if (st < 0) "kummer" else if (st > 0) "wohl" else "offen"
        if (art in setOf("frage", "offen", "gruss", "smalltalk", "essen") && Regex("(hast|hättest) du .{0,24}zeit|(magst|willst|möchtest) du .{0,24}(mitkommen|vorbeikommen|treffen)").containsMatchIn(t)) art = "treffen"
        if (art == "frage" && Regex("^ ?(was|wer|wie|wo|wann|warum|wieso|weshalb|welche[rsn]?|wen|wem|woher|wohin|wofür|womit) ").containsMatchIn(t)) art = "wfrage"
        if (art == "offen" && st == 0 && Regex(" (ich habe|ich hab|ich war|ich bin|ich musste|ich durfte|mir ist|mir hat|wir haben|wir waren|heute|gestern|gerade) ").containsMatchIn(t) && t.length > 16 && !t.contains(" nicht ")) art = "erzaehlt"
        if (art == "gruss" && tr.any { it.first == "smalltalk" }) art = "smalltalk"
        return Kontakte.Absicht(art, ton, f, if (tr.isEmpty() && f == null && art in setOf("offen", "frage", "wfrage", "erzaehlt")) 25 else if (tr.isEmpty()) 60 else (55 + tr[0].second * 2).coerceIn(50, 95), zu, st)
    }
    /** Selbstaussagen, die sich eine Figur merkt. Nur harmlose Vorlieben, wörtlich und kurz. */
    private val VORLIEBE = Regex("\\b(ich (mag|liebe|hasse|sammle|spiele|lerne|träume von|wünsche mir)|mein(e)? lieblings[a-zäöüß]+ (ist|sind)) (?!dich\\b|euch\\b|es\\b|uns\\b)[^.!?\\n]{3,60}", RegexOption.IGNORE_CASE)
    fun merksatz(text: String): String? = VORLIEBE.find(text)?.value?.trim()?.trimEnd(',', ' ')?.takeIf { x -> GROB.none { it in x.lowercase() } && INTIM.none { it in x.lowercase() } }

    // ------------------------------------------------------------------ Texte wählen
    private fun kreis(s: Spielstand, p: Person) = if (Bindung.partner(s, p)?.stufe in Leben.PAARSTUFEN) "PARTNER" else p.kreis.name
    fun hat(art: String) = Inhalt.chatNachArt.containsKey(art)
    /** Passender Baustein: eigene Gruppe und eigener Charakter haben Vorrang, kürzlich Gesagtes wird gemieden. */
    fun waehle(s: Spielstand, p: Person, art: String, w: Wurf = s.wurf("$art${p.id}${s.threads[p.id]?.nr ?: 0}")): String? {
        val k = kreis(s, p); val wert = p.beziehung?.gesamt ?: 20; val z = if (p.real) emptyList() else Bindung.wesen(s, p).zuege
        val l = Inhalt.chatNachArt[art].orEmpty().filter { (it.kreis == "*" || it.kreis == k) && wert in it.min..it.max && (it.ton.length <= 1 || it.ton in z) }.ifEmpty { Inhalt.chatNachArt[art].orEmpty().filter { it.kreis == "*" && it.ton.length <= 1 } }.ifEmpty { return null }
        val alt = s.threads[p.id]?.nachrichten?.filter { !it.ich }?.takeLast(40)?.map { it.text }.orEmpty()
        val pool = ArrayList<Pair<String, Int>>(); for (b in l) for (x in b.texte) pool += x to (if (b.kreis != "*") 4 else 1) * (if (b.ton.length > 1) 2 else 1)
        val frisch = pool.filter { (x, _) -> val y = x.substringBefore('#').let { t -> Kontakte.fuelle(s, p, t) }; alt.none { it.contains(y) } }.ifEmpty { val kurz = alt.takeLast(12); pool.filter { (x, _) -> val y = Kontakte.fuelle(s, p, x.substringBefore('#')); kurz.none { it.contains(y) } } }.ifEmpty { pool }
        var r = w.bis(frisch.sumOf { it.second }); for ((x, g) in frisch) { r -= g; if (r < 0) return x }; return frisch.last().first
    }

    // ------------------------------------------------------------------ Bezug auf den Spielstand
    private val ERLEBT = linkedMapOf("urlaub" to "unseren Urlaub", "wochenende" to "unser gemeinsames Wochenende", "tagesausflug" to "unseren Tagesausflug", "runde" to "den Abend in großer Runde", "feier" to "die Feier bei dir", "spieleabend" to "unseren Spieleabend", "kochen" to "unseren Kochabend", "kino" to "unseren Kinoabend", "essen" to "unser Abendessen", "sport" to "unser Training", "spaziergang" to "unseren Spaziergang", "kaffee" to "unseren Kaffee", "geburtstag" to "meinen Geburtstag mit dir")
    private fun wann(t: Int) = when { t < 3 -> "vor Kurzem"; t < 14 -> "neulich"; t < 60 -> "vor ein paar Wochen"; t < 330 -> "vor ein paar Monaten"; else -> "damals" }
    fun erlebnis(s: Spielstand, p: Person): String? { val b = p.beziehung ?: return null; val l = ERLEBT.keys.mapNotNull { k -> b.zuletztJe["erlebt:$k"]?.let { k to it } }.ifEmpty { return null }; val (k, t) = s.wurf("erlebt${s.threads[p.id]?.nr}").aus(l); return "${ERLEBT[k]} ${wann(s.tag - t)}" }
    /** Fragen und Bemerkungen zum tatsächlichen Leben der Spielfigur, wichtigste zuerst. Endung #x öffnet eine Rückfrage. */
    fun bezuege(s: Spielstand, p: Person): List<String> { val l = ArrayList<String>(); val b = p.beziehung ?: return l; val i = s.ich; val d = s.tag.datum
        s.termine.filter { it.status == "offen" && p.id in it.personen && it.tag > s.tag }.minByOrNull { it.tag }?.let { if (it.tag - s.tag < 8) l += "Wir sehen uns ja am ${WOCHENTAGE[it.tag.wochentag]}." }
        if (s.aemterVon(ICH).any { s.tag - it.seit in 1..60 && it.seit > s.szenario.start }) l += "Wie läuft es im neuen Amt?#tag"
        if (s.wahltermine.any { !it.erledigt && it.tag - s.tag in 1..60 } && s.spieler.partei != null) l += "Hältst du durch im Wahlkampf?#tag"
        if (s.kandidaturen.any { it.status == "angemeldet" }) l += "Bist du nervös wegen deiner Bewerbung?#tag"
        if (i.stress > 58) l += "Schläfst du eigentlich genug?#tag"
        s.vorlagen.firstOrNull { it.ich && it.stufe == VorlagenStufe.IN_KRAFT && s.tag - it.wirksamAb in 0..60 }?.let { l += "Ich habe von „${it.titel}“ gelesen. Bist du zufrieden damit?#tag" }
        if (b.vertrauen > 45) b.gemerkt.firstOrNull { s.tag - it.tag > 6 }?.let { l += "Du hast mal geschrieben: „${it.text}“. Ist das noch so?#tag" }
        i.kinder.firstOrNull()?.let { if (Bindung.partner(s, p) == null) l += "Wie geht es ${it.vor}?#tag" }
        Leben.paar(s)?.let { ps -> if (ps.person != p.id && b.stufe >= Netzwerk.BERUFLICH) s.personen[ps.person]?.let { l += "Grüß ${it.vor} von mir." } }
        if (d.monthValue == 12 && d.dayOfMonth < 24) l += "Hast du schon alle Geschenke?#tag"; if (d.monthValue in 6..7) l += "Hast du im Sommer etwas vor?#vorliebe"
        if (b.faden == null && b.stufe >= Netzwerk.VERTRAUT) erlebnis(s, p)?.let { l += "An $it denke ich gern zurück." }
        return l }

    /** Aktueller Stand eines Lebensfadens in eigenen Worten der Figur. */
    private fun lage(p: Person): String { val x = p.beziehung!!.faden!!; val thema = Bindung.FAEDEN[x.art]?.worte?.first() ?: "alles"
        return when { x.phase == 0 && x.hilfe == 0 -> "Du meinst das Thema ${thema.replaceFirstChar { it.uppercase() }}? Da stehe ich noch ganz am Anfang."; x.phase == 0 -> "Es geht los, und dank dir mit einem guten Gefühl."; x.hilfe > 0 -> "Es geht voran. Deine Hilfe hat mehr gebracht, als du denkst."; else -> "Es zieht sich. Aber danke, dass du dich erkundigst. Das macht sonst kaum jemand." } }

    // ------------------------------------------------------------------ Antwort bauen
    class Zug(val text: String, val frage: String = "", val kern: String = text)
    private fun zug(s: Spielstand, p: Person, kern: String, z: String, anschluss: String?): Zug {
        val b = p.beziehung!!; var t = kern.substringBefore('#'); var fr = kern.substringAfter('#', "")
        val erl = erlebnis(s, p); t = t.replace("{faden_lage}", if (b.faden != null) lage(p) else "").replace("{erinnerung}", erl?.let { "Na klar. An $it denke ich gern zurück." } ?: "").replace("{streit}", b.streit?.grund ?: "Da ist noch etwas offen").replace("{phobby}", Bindung.wesen(s, p).hobbys.first())
        val feld = z.toIntOrNull(); if (feld != null) { val x = kotlin.math.abs(p.pos[feld.coerceIn(0, 13)] - s.spieler.pos[feld.coerceIn(0, 13)]); t = t.replace("{naehe}", if (x < 30) "liegen wir nah beieinander" else if (x < 70) "sind wir uns immerhin halb einig" else "sehen wir es ziemlich verschieden") }
        t = Kontakte.fuelle(s, p, t, z); val k = t
        if (fr.isEmpty() && anschluss != null) { t += " " + Kontakte.fuelle(s, p, anschluss.substringBefore('#'), z); fr = anschluss.substringAfter('#', "") }
        if (fr == "meinung") fr = "meinung:${z.toIntOrNull() ?: s.themen.indices.maxBy { s.themen[it] }}"
        return Zug(t, fr, k)
    }
    private val PLAUDER = setOf("smalltalk", "gruss", "alltag", "beruf", "dank", "offen", "wetter", "witz", "wohl", "faden_leer", "wahl", "verstanden")
    fun antwort(s: Spielstand, p: Person, art: String, z: String): Zug {
        val t = s.threads[p.id]; val w = s.wurf("zug${p.id}${t?.nr ?: 0}"); val schl = if (z.startsWith("ja")) "$art+" else if (z in setOf("nein", "nichts", "partei", "schon")) "$art-$z" else art
        val kern = waehle(s, p, schl) ?: waehle(s, p, art) ?: waehle(s, p, "offen")!!
        // Nicht jede Nachricht endet mit einer Frage; sonst klingt es nach Verhör.
        val letzteFrage = t?.nachrichten?.filter { !it.ich }?.takeLast(1)?.any { it.text.trimEnd().endsWith("?") } == true; val alt = t?.nachrichten?.filter { !it.ich }?.takeLast(20)?.map { it.text }.orEmpty()
        val bez = if (art in PLAUDER && !p.real && w.zahl() < 0.55) bezuege(s, p).firstOrNull { x -> alt.none { it.contains(x.substringBefore('#')) } } else null
        val folge = bez ?: if (!letzteFrage && w.zahl() < 0.7) waehle(s, p, "folge:$art")?.takeIf { x -> !(x.endsWith("#treffen") && s.termine.any { it.status == "offen" && p.id in it.personen }) } else null
        return zug(s, p, kern, z, if (kern.contains('#') || kern.trimEnd().endsWith("?")) null else folge)
    }
    fun baustein(s: Spielstand, p: Person, art: String, z: String = ""): Zug? = waehle(s, p, art)?.let { zug(s, p, it, z, null) }

    /** Anklickbare Antworten, passend zur offenen Rückfrage und zum Leben der Person. */
    fun optionen(s: Spielstand, p: Person): List<ChatOption> {
        val t = s.threads[p.id]; val b = p.beziehung; val o = ArrayList<ChatOption>(); if (p.real || b == null) return emptyList()
        if (b.streit != null) return listOf(ChatOption("Es tut mir leid. Wirklich.", "entschuldigung", "herzlich"), ChatOption("Ich habe es anders gemeint.", "erklaerung"), ChatOption("Können wir uns treffen und reden?", "treffen", "herzlich"))
        when (t?.frage?.substringBefore(':') ?: "") {
            "treffen", "infostand", "hilfe" -> { o += ChatOption("Ja, sehr gern!", "ja", "herzlich"); o += ChatOption("Leider keine Zeit.", "nein") }
            "zeit" -> { o += ChatOption("Du hast recht. Heute Abend gehört uns.", "ja", "herzlich"); o += ChatOption("Heute schaffe ich es nicht.", "nein") }
            "rat" -> { o += ChatOption("Ruf an. Einer muss anfangen.", "ja", "herzlich"); o += ChatOption("Warte noch ein paar Tage.", "nein") }
            "tag" -> { o += ChatOption("Mir geht es gut!", "wohl", "herzlich"); o += ChatOption("Ehrlich gesagt nicht so gut.", "kummer") }
            "ablenkung" -> { o += ChatOption("Ablenkung, bitte.", "ja", "freundlich"); o += ChatOption("Ich möchte darüber reden.", "offen") }
            "meinung" -> { o += ChatOption("Ich sage dir, wie ich dazu stehe.", "position") }
        }
        b.faden?.let { x -> Bindung.FAEDEN[x.art]?.let { a -> o += ChatOption(a.frage, "faden", "freundlich"); if (x.hilfe < 2) o += ChatOption("Kann ich dir helfen?", "hilfe", "herzlich") } }
        return o
    }
}
