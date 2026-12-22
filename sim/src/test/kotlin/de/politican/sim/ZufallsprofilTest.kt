package de.politican.sim

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ZufallsprofilTest {
    @Test fun entwuerfeSindGueltigUndVielfaeltig() {
        val profiles = (0..199).map { Zufallsprofil.erzeugen(Random(it)) }
        profiles.forEach { p ->
            assertTrue(p.vor.isNotBlank() && p.nach.isNotBlank())
            assertTrue(p.alter in 22..60)
            assertTrue(p.gebMonat in 1..12 && p.gebTag in 1..28)
            assertTrue(Inhalt.gemeinden.any { it.id == p.gemeinde })
            assertTrue(BERUFE.any { it.id == p.beruf })
            assertTrue(p.bildung in BILDUNGSWEGE.indices)
            assertEquals(510, p.attr.sum())
            assertTrue(p.attr.all { it in 25..75 })
            assertEquals(Attr.entries.size, p.attr.size)
            assertEquals(3, p.hobbys.toSet().size)
            assertEquals(3, p.werte.toSet().size)
            assertEquals(3, p.zuege.toSet().size)
            assertTrue(p.erspartes in 0..80000)
            assertTrue(Leben.WOHNUNGEN.any { it.id == p.wohnung })
        }
        assertTrue(profiles.map { it.vor to it.nach }.toSet().size > 150)
        assertTrue(profiles.map { it.gemeinde }.distinct().size > 20)
        assertEquals(Zufallsprofil.erzeugen(Random(2024)), Zufallsprofil.erzeugen(Random(2024)))
    }
}
