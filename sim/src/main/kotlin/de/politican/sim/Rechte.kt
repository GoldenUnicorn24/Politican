package de.politican.sim

/** Kompetenzmatrix: Welche Rolle darf welche Handlung auslösen? Einzige Prüfstelle für alle Commands. */
enum class Recht(val titel: String, val begruendung: String) {
    ANTRAG_KOMMUNE("Kommunalen Antrag stellen", "Dafür brauchst du ein kommunales Mandat oder das Bürgermeisteramt."),
    GESETZ_LAND("Landesgesetz einbringen", "Einbringen können Mitglieder des Landtags und der Landesregierung."),
    GESETZ_BUND("Bundesgesetz einbringen", "Einbringen können Mitglieder des Bundestages, der Bundesregierung und der Bundesrat."),
    ABSTIMMEN_BUND("Im Bundestag abstimmen", "Nur Mitglieder des Bundestages stimmen ab."),
    ABSTIMMEN_LAND("Im Landtag abstimmen", "Nur Mitglieder des Landtags stimmen ab."),
    HAUSHALT_BUND("Haushaltsentwurf aufstellen", "Zuständig sind Finanzministerium und Bundeskanzleramt."),
    HAUSHALT_LAND("Landesmittel zuweisen", "Zuständig sind Finanzministerium und Regierungschef/in des Landes."),
    MINISTER_BERUFEN("Kabinett bilden", "Minister werden auf Vorschlag des Bundeskanzlers ernannt und entlassen."),
    LANDESMINISTER_BERUFEN("Landeskabinett bilden", "Zuständig ist die Regierungschefin oder der Regierungschef des Landes."),
    RESSORT_WEISUNG("Ressort steuern", "Nur die Leitung des Ressorts oder das Kanzleramt kann Aufträge erteilen."),
    KABINETT("Kabinett einberufen", "Nur das Bundeskanzleramt lädt zur Kabinettssitzung ein."),
    VERTRAUENSFRAGE("Vertrauensfrage stellen", "Nur der Bundeskanzler kann die Vertrauensfrage stellen (Art. 68 GG)."),
    MISSTRAUEN("Konstruktives Misstrauensvotum", "Der Antrag braucht eine Fraktionsführung oder den Parteivorsitz mit Bundestagsmandat."),
    DIPLOMATIE("Verhandlungen führen", "Verhandeln können Auswärtiges Amt und Bundeskanzleramt."),
    DIPLOMATIE_WIRTSCHAFT("Wirtschaftsabkommen vorbereiten", "Zuständig sind Wirtschaftsministerium, Auswärtiges Amt und Bundeskanzleramt."),
    HUMANITAER("Humanitäre Hilfe bewilligen", "Zuständig sind Auswärtiges Amt, Entwicklungsministerium und Bundeskanzleramt."),
    EU_POSITION("Deutsche Position im Rat festlegen", "Zuständig ist das fachlich verantwortliche Bundesministerium oder das Kanzleramt."),
    WEHR_PLANEN("Beschaffung beantragen", "Zuständig sind Verteidigungsministerium und Bundeskanzleramt. Der Bundestag bewilligt die Mittel."),
    EINSATZ_BEANTRAGEN("Einsatzmandat beantragen", "Die Bundesregierung beantragt, der Bundestag entscheidet."),
    SICHERHEIT("Sicherheitsprogramm steuern", "Zuständig sind Bundesinnenministerium und Bundeskanzleramt."),
    PARTEI_FUEHREN("Partei führen", "Das entscheidet der Bundesvorstand unter Leitung des Parteivorsitzes."),
    PARTEI_LAND("Landesverband führen", "Das entscheidet der Landesvorstand."),
    KOALITION("Koalition verhandeln", "Verhandlungen führt die Parteispitze."),
    ANFRAGE("Parlamentarische Anfrage stellen", "Dafür brauchst du ein Mandat im Landtag oder Bundestag."),
    BUERGERMEISTER("Rathaus führen", "Nur das Bürgermeisteramt kann diese Entscheidung treffen."),
    BEGNADIGUNG("Repräsentative Akte", "Das ist dem Bundespräsidialamt vorbehalten."),
}

fun Spielstand.aemterVon(id: String): List<Amt> = aemter.filter { it.person == id }
fun Spielstand.hat(typ: AmtTyp, ref: String? = null, id: String = ICH): Boolean = aemter.any { it.person == id && it.typ == typ && (ref == null || it.ref == ref) }
fun Spielstand.inhaber(typ: AmtTyp, ref: String = ""): Person? = aemter.firstOrNull { it.typ == typ && it.ref == ref }?.let { personen[it.person] }
fun Spielstand.kanzler(): Person? = inhaber(AmtTyp.KANZLER)

fun Spielstand.darf(r: Recht, ref: String = ""): Boolean {
    val bundReg = hat(AmtTyp.KANZLER) || hat(AmtTyp.MINISTER) || hat(AmtTyp.VIZEKANZLER)
    fun min(vararg x: String) = hat(AmtTyp.KANZLER) || x.any { hat(AmtTyp.MINISTER, it) }
    return when (r) {
        Recht.ANTRAG_KOMMUNE -> hat(AmtTyp.GEMEINDERAT) || hat(AmtTyp.BUERGERMEISTER)
        Recht.GESETZ_LAND -> hat(AmtTyp.MDL) || hat(AmtTyp.LANDESMINISTER) || hat(AmtTyp.MP)
        Recht.GESETZ_BUND -> hat(AmtTyp.MDB) || bundReg || hat(AmtTyp.MP)
        Recht.ABSTIMMEN_BUND -> hat(AmtTyp.MDB)
        Recht.ABSTIMMEN_LAND -> hat(AmtTyp.MDL)
        Recht.HAUSHALT_BUND -> min("finanzen")
        Recht.HAUSHALT_LAND -> hat(AmtTyp.MP) || aemterVon(ICH).any { it.typ == AmtTyp.LANDESMINISTER && it.ref.endsWith(":finanzen") }
        Recht.MINISTER_BERUFEN, Recht.KABINETT, Recht.VERTRAUENSFRAGE -> hat(AmtTyp.KANZLER)
        Recht.LANDESMINISTER_BERUFEN -> hat(AmtTyp.MP)
        Recht.RESSORT_WEISUNG -> hat(AmtTyp.KANZLER) || hat(AmtTyp.MINISTER, ref)
        Recht.MISSTRAUEN -> hat(AmtTyp.MDB) && (hat(AmtTyp.FRAKTIONSVORSITZ, "BT:${fraktion(spieler.partei ?: "")}") || hat(AmtTyp.PARTEIVORSITZ))
        Recht.DIPLOMATIE -> min("aussen")
        Recht.DIPLOMATIE_WIRTSCHAFT -> min("aussen", "wirtschaft")
        Recht.HUMANITAER -> min("aussen", "entwicklung")
        Recht.EU_POSITION -> hat(AmtTyp.KANZLER) || hat(AmtTyp.MINISTER, "aussen") || (ref.isNotEmpty() && hat(AmtTyp.MINISTER, ref))
        Recht.WEHR_PLANEN -> min("verteidigung")
        Recht.EINSATZ_BEANTRAGEN -> min("verteidigung", "aussen")
        Recht.SICHERHEIT -> min("inneres")
        Recht.PARTEI_FUEHREN -> hat(AmtTyp.PARTEIVORSITZ)
        Recht.PARTEI_LAND -> hat(AmtTyp.PARTEIVORSITZ) || (ref.isNotEmpty() && hat(AmtTyp.LANDESVORSITZ, "${spieler.partei}:$ref"))
        Recht.KOALITION -> if (ref == "BT" || ref.isEmpty()) hat(AmtTyp.PARTEIVORSITZ) || (meinePartei?.eigene == true && hat(AmtTyp.PARTEIVORSITZ)) else hat(AmtTyp.LANDESVORSITZ, "${spieler.partei}:${ref.removePrefix("LT-")}")
        Recht.ANFRAGE -> hat(AmtTyp.MDB) || hat(AmtTyp.MDL)
        Recht.BUERGERMEISTER -> hat(AmtTyp.BUERGERMEISTER)
        Recht.BEGNADIGUNG -> hat(AmtTyp.BUNDESPRAESIDENT)
    }
}

/** CDU und CSU bilden im Bundestag eine gemeinsame Fraktion. */
fun Spielstand.fraktion(partei: String): String = when (partei) { "cdu", "csu" -> "union"; "bvp", "avu" -> "vunion"; else -> partei }
fun Spielstand.fraktionsname(f: String): String = when (f) { "union" -> "CDU/CSU"; "vunion" -> "BVP/AVU"; else -> parteien[f]?.kurz ?: f }
fun Spielstand.fraktionsfarbe(f: String): Long = parteien[when (f) { "union" -> "cdu"; "vunion" -> "bvp"; else -> f }]?.farbe ?: 0xFF8A93A3
fun fraktionsparteien(f: String): List<String> = when (f) { "union" -> listOf("cdu", "csu"); "vunion" -> listOf("bvp", "avu"); else -> listOf(f) }

/** Politische Ebene der Spielfigur: 0 privat, 1 Mitglied, 2 kommunal, 3 Land, 4 Bund, 5 Regierung, 6 Kanzleramt. */
fun Spielstand.rangstufe(): Int {
    val r = aemterVon(ICH)
    return when {
        r.any { it.typ == AmtTyp.KANZLER || it.typ == AmtTyp.BUNDESPRAESIDENT } -> 6
        r.any { it.typ == AmtTyp.MINISTER || it.typ == AmtTyp.VIZEKANZLER || it.typ == AmtTyp.MP } -> 5
        r.any { it.typ == AmtTyp.MDB || it.typ == AmtTyp.MDEP || it.typ == AmtTyp.PARTEIVORSITZ || it.typ == AmtTyp.GENERALSEKRETAER } && !(meinePartei?.eigene == true && r.none { it.typ.art == "mandat" }) -> 4
        r.any { it.typ == AmtTyp.MDL || it.typ == AmtTyp.LANDESMINISTER || it.typ == AmtTyp.LANDESVORSITZ || it.typ == AmtTyp.LANDESVORSTAND || it.typ == AmtTyp.BUNDESVORSTAND } -> 3
        r.isNotEmpty() -> 2
        spieler.partei != null -> 1
        else -> 0
    }
}

fun Spielstand.amtstitel(a: Amt): String {
    val teile = a.ref.split(":")
    fun g(w: String, m: String): String { val p = personen[a.person]; return when (p?.geschlecht) { Geschlecht.W -> w; Geschlecht.M -> m; else -> "$m/in" } }
    return when (a.typ) {
        AmtTyp.KANZLER -> g("Bundeskanzlerin", "Bundeskanzler")
        AmtTyp.VIZEKANZLER -> g("Vizekanzlerin", "Vizekanzler")
        AmtTyp.MINISTER -> g("Bundesministerin", "Bundesminister") + " · " + (bundesressorts[a.ref] ?: a.ref)
        AmtTyp.STAATSSEKRETAER -> g("Parl. Staatssekretärin", "Parl. Staatssekretär") + " · " + (bundesressorts[a.ref] ?: a.ref)
        AmtTyp.MP -> when (a.ref) { "HH" -> g("Erste Bürgermeisterin", "Erster Bürgermeister"); "BE" -> g("Regierende Bürgermeisterin", "Regierender Bürgermeister"); "HB" -> g("Präsidentin des Senats", "Präsident des Senats"); else -> g("Ministerpräsidentin", "Ministerpräsident") } + " · " + landname(a.ref)
        AmtTyp.LANDESMINISTER -> if (a.titel.isNotBlank()) a.titel + ", " + landname(teile[0]) else (if (teile[0] in setOf("HH", "BE", "HB")) g("Senatorin", "Senator") else g("Landesministerin", "Landesminister")) + " · " + (LANDESRESSORTS[teile.getOrElse(1) { "" }] ?: "") + ", " + landname(teile[0])
        AmtTyp.PARTEIVORSITZ -> g("Bundesvorsitzende", "Bundesvorsitzender") + " · " + (parteien[a.ref]?.kurz ?: "")
        AmtTyp.GENERALSEKRETAER -> g("Generalsekretärin", "Generalsekretär") + " · " + (parteien[a.ref]?.kurz ?: "")
        AmtTyp.LANDESVORSITZ -> g("Landesvorsitzende", "Landesvorsitzender") + " · " + (parteien[teile[0]]?.kurz ?: "") + " " + landname(teile.getOrElse(1) { "" })
        AmtTyp.LANDESVORSTAND -> "Mitglied im Landesvorstand · " + landname(teile.getOrElse(1) { "" })
        AmtTyp.BUNDESVORSTAND -> "Mitglied im Bundesvorstand · " + (parteien[a.ref]?.kurz ?: "")
        AmtTyp.KREISVORSITZ -> g("Kreisvorsitzende", "Kreisvorsitzender")
        AmtTyp.ORTSVORSTAND -> "Mitglied im Ortsvorstand"
        AmtTyp.GEMEINDERAT -> "Kommunales Mandat · " + (gemeinden[a.ref.substringBefore("#")]?.name ?: "")
        AmtTyp.BUERGERMEISTER -> (when { a.ref.startsWith("HH-") -> "Bezirksamtsleitung"; a.ref.startsWith("BE-") -> g("Bezirksbürgermeisterin", "Bezirksbürgermeister"); (gemeinden[a.ref]?.ew ?: 0) >= 90000 -> g("Oberbürgermeisterin", "Oberbürgermeister"); else -> g("Bürgermeisterin", "Bürgermeister") }) + " · " + (gemeinden[a.ref]?.name ?: "")
        AmtTyp.MDL -> when (teile[0]) { "HH" -> "Mitglied der Bürgerschaft"; "HB" -> "Mitglied der Bürgerschaft (Bremen)"; "BE" -> "Mitglied des Abgeordnetenhauses"; else -> "Mitglied des Landtags · " + landname(teile[0]) }
        AmtTyp.MDB -> "Mitglied des Bundestages"
        AmtTyp.MDEP -> "Mitglied des Europäischen Parlaments"
        AmtTyp.FRAKTIONSVORSITZ -> g("Fraktionsvorsitzende", "Fraktionsvorsitzender") + " · " + fraktionsname(teile.getOrElse(1) { "" }) + if (teile[0].startsWith("LT-")) " " + landname(teile[0].drop(3)) else ""
        AmtTyp.FRAKTIONSVORSTAND -> "Fraktionsvorstand · " + fraktionsname(teile.getOrElse(1) { "" })
        AmtTyp.PGF -> "Parl. Geschäftsführung · " + fraktionsname(teile.getOrElse(1) { "" })
        AmtTyp.AUSSCHUSSVORSITZ -> "Ausschussvorsitz · " + (Parlamente.AUSSCHUESSE[teile[0]] ?: teile[0])
        AmtTyp.SPRECHER -> g("Sprecherin", "Sprecher") + " · " + (Feld.entries.getOrNull(teile[0].toIntOrNull() ?: -1)?.titel ?: teile[0])
        AmtTyp.BTPRAESIDENT -> g("Bundestagspräsidentin", "Bundestagspräsident")
        AmtTyp.BTVIZE -> g("Vizepräsidentin", "Vizepräsident") + " des Bundestages"
        AmtTyp.BUNDESPRAESIDENT -> g("Bundespräsidentin", "Bundespräsident")
        AmtTyp.BUNDESRATSPRAESIDENT -> g("Bundesratspräsidentin", "Bundesratspräsident")
        AmtTyp.BVERFGPRAESIDENT -> g("Präsidentin", "Präsident") + " des Bundesverfassungsgerichts"
        AmtTyp.EUKOMMISSION -> g("Präsidentin", "Präsident") + " der EU-Kommission"
        AmtTyp.BUNDESBANK -> g("Präsidentin", "Präsident") + " der Bundesbank"
    }
}
fun landname(l: String): String = Inhalt.landtage.firstOrNull { it.land == l }?.name ?: l
fun Spielstand.hauptamt(id: String): Amt? = aemterVon(id).maxByOrNull { it.typ.rang }
fun Spielstand.titel(id: String): String = hauptamt(id)?.let { amtstitel(it) } ?: personen[id]?.let { p -> p.partei?.let { "Mitglied · " + (parteien[it]?.kurz ?: "") } ?: p.berufText } ?: ""
