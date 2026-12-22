package de.politican.sim

import kotlin.random.Random

/** Entwurf für den Figureneditor. Verändert weder Szenario noch politische Positionen. */
data class Zufallsprofil(
    val vor: String, val nach: String, val geschlecht: Geschlecht,
    val alter: Int, val gebMonat: Int, val gebTag: Int, val gemeinde: String,
    val beruf: String, val bildung: Int, val attr: List<Int>,
    val zuege: List<String>, val hobbys: List<String>, val werte: List<String>,
    val wohnung: String, val erspartes: Int,
) {
    companion object {
        fun erzeugen(r: Random = Random.Default): Zufallsprofil {
            val geschlecht = Geschlecht.entries.random(r)
            val namen = when (geschlecht) {
                Geschlecht.W -> Inhalt.vorW
                Geschlecht.M -> Inhalt.vorM
                Geschlecht.D -> Inhalt.vorW + Inhalt.vorM
            }
            val alter = r.nextInt(22, 61)
            val beruf = BERUFE.filter { it.id != "studium" || alter < 35 }.random(r)
            val bildung = when (beruf.id) {
                "jura", "wissenschaft", "lehre" -> if (alter >= 30 && r.nextInt(5) == 0) 5 else 4
                "handwerk" -> 3
                "studium" -> 1
                "it", "pflege", "polizei", "verwaltung" -> r.nextInt(2, 5)
                else -> r.nextInt(1, 5)
            }
            val attr = MutableList(Attr.entries.size) { r.nextInt(30, 48) }
            // Verteile die restlichen Punkte ohne eine Kompetenz über die Editorgrenze zu heben.
            repeat(510 - attr.sum()) {
                val frei = attr.indices.filter { attr[it] < 75 }
                val i = if (attr[beruf.plus.ordinal] < 75 && r.nextInt(3) == 0) beruf.plus.ordinal else frei.random(r)
                attr[i]++
            }
            val erspartes = r.nextInt(0, minOf(80, (alter - 20) * 2) + 1) * 1000
            val wohnung = Leben.WOHNUNGEN.filter { it.miete <= beruf.gehalt * 0.40 }.ifEmpty { Leben.WOHNUNGEN.take(1) }.random(r)
            return Zufallsprofil(namen.random(r), Inhalt.nachnamen.random(r), geschlecht, alter,
                r.nextInt(1, 13), r.nextInt(1, 29), Inhalt.gemeinden.random(r).id,
                beruf.id, bildung, attr, CHARAKTERZUEGE.shuffled(r).take(3), HOBBYS.shuffled(r).take(3),
                WERTE.shuffled(r).take(3), wohnung.id, erspartes)
        }
    }
}
