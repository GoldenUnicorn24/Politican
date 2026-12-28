package de.politican.sim

/**
 * Personenkatalog: Abgeordnete und Amtsinhaber der Ausgangslage als unveränderliche Nachschlagedaten.
 * Nur wer im Spiel eine Rolle hat, liegt als [Person] im Spielstand. Weitere Katalogpersonen entstehen beim ersten Kontakt.
 */
object Katalog {
    const val VORSATZ = "r_"
    private val kandidaten = HashMap<Int, List<Mandat>>()

    fun anlegen(s: Spielstand, d: PersonDaten, partei: String?, stichtag: Tag, versatz: Int): Person {
        val m = Daten.mandat(d.id, stichtag); val pa = partei ?: m?.partei
        val p = Person(VORSATZ + d.id, d.vor, d.nach, d.geb.plusJahre(versatz), d.g, true, "Politik", pa?.takeIf { it in s.parteien }, m?.land ?: d.land.ifBlank { "BE" }, IntArray(10) { 58 },
            (pa?.let { s.parteien[it]?.pos } ?: IntArray(14)).copyOf(), 60, 75, 60, d.id.hashCode() and 0x7fffffff, bekannt = if (Daten.amtszeiten.any { it.person == d.id && it.gilt(stichtag) && AmtTyp.valueOf(it.funktion.substringBefore(":")).rang >= 70 }) 60 else 25)
        s.personen[p.id] = p; return p
    }

    /** Abgeordnete des Bundestages am Stichtag der Ausgangslage. */
    @Synchronized fun abgeordnete(s: Spielstand): List<Mandat> = kandidaten.getOrPut(s.szenario.datensatz) { val t = Daten.lage(s.szenario.datensatz).stichtag; Daten.mandate.filter { it.gilt(t) }.sortedBy { Daten.personen.getValue(it.person).nach } }
    /** Nach einer simulierten Bundestagswahl ist offen, wer das Mandat behalten hat; der Katalog behauptet dann nichts. */
    fun nochImAmt(s: Spielstand) = "bt_wahl" !in s.story.marken
    fun funktion(s: Spielstand, m: Mandat) = if (nochImAmt(s)) "Mitglied des Bundestages" + (if (m.wk > 0) " · ${Inhalt.wkNachNr[m.wk]?.name}" else " · Landesliste") else "Mitglied des ${m.wp}. Bundestages"

    /** Holt eine Person in den Spielstand, wenn sie dort noch nicht lebt. */
    fun hole(s: Spielstand, id: String): Person? {
        s.personen[id]?.let { return it }
        if (s.szenario.modus == Modus.FIKTIV || !id.startsWith(VORSATZ)) return null
        val lage = Daten.lage(s.szenario.datensatz); val d = Daten.personen[id.removePrefix(VORSATZ)] ?: return null; val m = Daten.mandat(d.id, lage.stichtag) ?: return null
        val p = anlegen(s, d, m.partei, lage.stichtag, Start.versatz(lage, s.szenario.start)); p.zuletzt = 0
        if (nochImAmt(s)) s.aemter += Amt(AmtTyp.MDB, "BT", p.id, s.szenario.start.coerceAtMost(s.tag)); return p
    }

    /** Öffentliche Laufbahn aus den Quellen, ausschließlich bis zum Stichtag des gewählten Starts. */
    class Station(val von: Tag, val bis: Tag, val text: String, val quelle: String)
    fun laufbahn(s: Spielstand, id: String): List<Station> {
        val k = id.removePrefix(VORSATZ); if (!id.startsWith(VORSATZ) || k !in Daten.personen) return emptyList(); val t = Daten.lage(s.szenario.datensatz).stichtag
        val a = Daten.amtszeiten.filter { it.person == k && it.von <= t && it.funktion != "MDB" }.map { z -> Station(z.von, if (z.bis in 1..t) z.bis else 0, z.titel.ifBlank { funktionstitel(s, z) }, z.quelle) }
        val m = Daten.mandate.filter { it.person == k && it.von <= t }.map { Station(it.von, if (it.bis in 1..t) it.bis else 0, "Mitglied des ${it.wp}. Deutschen Bundestages", "bt") }
        return (a + m).sortedByDescending { it.von }
    }
    private fun funktionstitel(s: Spielstand, z: Amtszeit): String { val typ = AmtTyp.valueOf(z.funktion.substringBefore(":")); val ref = z.funktion.substringAfter(":", ""); return typ.titel + when (typ) { AmtTyp.MINISTER, AmtTyp.STAATSSEKRETAER -> " · ${ressorts(s.szenario.datensatz)[ref] ?: RESSORTS[ref] ?: ref}"; AmtTyp.PARTEIVORSITZ, AmtTyp.GENERALSEKRETAER -> " · ${s.parteien[ref]?.kurz ?: ref}"; AmtTyp.MP -> " · ${landname(ref)}"; AmtTyp.LANDESVORSITZ -> " · ${landname(ref.substringAfter(":"))}"; AmtTyp.FRAKTIONSVORSITZ, AmtTyp.FRAKTIONSVORSTAND, AmtTyp.PGF -> " · ${s.fraktionsname(ref.substringAfter(":"))}"; AmtTyp.AUSSCHUSSVORSITZ -> " · ${Parlamente.AUSSCHUESSE[ref] ?: ref}"; else -> "" } }
}
