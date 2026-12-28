package de.politican.sim

import kotlin.math.abs
import kotlin.math.exp

object Parteiwesen {
    /** Rückhalt einer Person in der Partei als nachvollziehbare Summe benannter Faktoren. Gilt für Spielfigur und NPCs gleich. */
    fun rueckhalt(s: Spielstand, id: String, ebene: Ebene): List<Faktor> {
        val p = s.personen.getValue(id); val pa = s.parteien[p.partei] ?: return emptyList()
        val naehe = 100 - p.pos.indices.sumOf { abs(p.pos[it] - pa.pos[it]) } / 14.0
        val rang = s.hauptamt(id)?.typ?.rang ?: 0
        val f = mutableListOf(Faktor("Nähe zum Programm", ((naehe - 55) * 0.24).toInt().coerceIn(-10, 10)), Faktor("Ämter und Erfahrung", (rang * 0.17).toInt()))
        if (id == ICH) {
            val i = s.ich; val nach = s.szenario.schwierigkeit.nachsicht
            val bez = s.personen.values.filter { it.partei == pa.id && it.id != ICH && it.beziehung != null && (ebene == Ebene.BUND || it.land == p.land) }.map { it.beziehung!!.gesamt }.sortedDescending().take(12)
            f += Faktor("Ansehen in der Partei", (i.ansehen * 0.26 * nach).toInt())
            f += Faktor("Persönliche Beziehungen", if (bez.isEmpty()) 0 else ((bez.average() - 32) * 0.21 * minOf(1.0, bez.size / 5.0)).toInt())
            f += Faktor("Netzwerk", (i.netzwerk * 0.12).toInt())
            f += Faktor("Bekanntheit", (i.bekannt * (if (ebene == Ebene.BUND) 0.18 else 0.1)).toInt())
            f += Faktor("Auftreten", ((p.attr[Attr.RHETORIK.ordinal] + p.attr[Attr.FUEHRUNG.ordinal] - 90) * 0.12).toInt())
            f += Faktor("Glaubwürdigkeit", ((i.glaub - 50) * 0.16).toInt())
            val jahre = (s.tag - i.eintritt) / 365.0; val soll = when (ebene) { Ebene.KOMMUNE -> 1.0; Ebene.LAND -> 4.0; else -> 8.0 }; if (!pa.eigene && jahre < soll) f += Faktor("Kurze Mitgliedschaft", -((soll - jahre) * (if (ebene == Ebene.KOMMUNE) 5.0 else 3.2)).toInt())
            if (pa.eigene) f += Faktor("Gründungsrolle", 8)
        } else {
            f += Faktor("Führungsstärke", ((p.attr[Attr.FUEHRUNG.ordinal] + p.attr[Attr.STRATEGIE.ordinal]) * 0.13 * s.szenario.schwierigkeit.ki).toInt()); f += Faktor("Bekanntheit", (p.bekannt * 0.16).toInt()); f += Faktor("Loyalität", ((p.loyal - 50) * 0.1).toInt()); f += Faktor("Ehrgeiz", ((p.ambition - 45) * 0.08).toInt())
        }
        return f.filter { it.wert != 0 }
    }

    /** Stimmenanteile einer innerparteilichen Wahl, absteigend sortiert, Summe 100. */
    fun abstimmung(s: Spielstand, k: List<Pair<String, Double>>): List<Pair<String, Double>> {
        val m = k.maxOf { it.second }; val e = k.map { it.first to exp((it.second - m) / 8.5) }; val sum = e.sumOf { it.second }
        return e.map { it.first to (it.second / sum * 100).r1() }.sortedByDescending { it.second }
    }

    class Posten(val typ: AmtTyp, val ebene: Ebene, val beschreibung: String)
    val POSTEN = listOf(
        Posten(AmtTyp.ORTSVORSTAND, Ebene.KOMMUNE, "Organisiert Treffen, Infostände und die Mitgliederarbeit vor Ort."), Posten(AmtTyp.KREISVORSITZ, Ebene.KOMMUNE, "Führt den Kreisverband und hat Gewicht bei Aufstellungen."),
        Posten(AmtTyp.LANDESVORSTAND, Ebene.LAND, "Bereitet Landesparteitage vor und prägt das Landesprogramm."), Posten(AmtTyp.LANDESVORSITZ, Ebene.LAND, "Führt den Landesverband und verhandelt nach Landtagswahlen."),
        Posten(AmtTyp.BUNDESVORSTAND, Ebene.BUND, "Entscheidet über Kampagnen, Finanzen und Leitanträge."), Posten(AmtTyp.PARTEIVORSITZ, Ebene.BUND, "Führt die Bundespartei und Koalitionsverhandlungen."),
    )
    private fun ref(s: Spielstand, typ: AmtTyp) = when (typ) { AmtTyp.ORTSVORSTAND, AmtTyp.KREISVORSITZ -> "${s.spieler.partei}:${s.ich.gemeinde}"; AmtTyp.LANDESVORSTAND, AmtTyp.LANDESVORSITZ -> "${s.spieler.partei}:${s.spieler.land}"; else -> s.spieler.partei ?: "" }

    fun kannBewerben(s: Spielstand, typ: AmtTyp): String? {
        val pa = s.meinePartei ?: return "Dafür musst du Parteimitglied sein."
        if (s.ich.parteistatus != "mitglied") return "Deine Mitgliedschaft ist noch nicht bestätigt."
        if (s.hat(typ, ref(s, typ))) return "Dieses Amt hast du bereits."
        if (s.kandidaturen.any { it.art == "P:$typ" && it.status == "angemeldet" }) return "Deine Bewerbung läuft bereits."
        val dabei = s.tag - s.ich.eintritt; val a = s.aemterVon(ICH).map { it.typ }.toSet()
        val exp = s.ich.werdegang.any { it.art == "Amt" }
        return when (typ) {
            AmtTyp.ORTSVORSTAND -> if (dabei < 30 && !pa.eigene) "Dafür musst du mindestens 30 Tage Mitglied sein." else null
            AmtTyp.KREISVORSITZ -> if (AmtTyp.ORTSVORSTAND !in a && AmtTyp.GEMEINDERAT !in a && !exp) "Üblich ist Erfahrung im Ortsvorstand oder im Rat." else if (dabei < 365 && !pa.eigene) "Dafür musst du ein Jahr Mitglied sein." else null
            AmtTyp.LANDESVORSTAND -> if (a.isEmpty() && !exp) "Der Landesparteitag wählt nur Personen mit Vorstands- oder Mandatserfahrung." else if (dabei < 730 && !pa.eigene) "Dafür musst du zwei Jahre Mitglied sein." else null
            AmtTyp.LANDESVORSITZ -> if (a.none { it in setOf(AmtTyp.LANDESVORSTAND, AmtTyp.MDL, AmtTyp.MDB, AmtTyp.LANDESMINISTER, AmtTyp.MINISTER, AmtTyp.MP, AmtTyp.KANZLER, AmtTyp.BUNDESVORSTAND) }) "Dafür brauchst du einen Sitz im Landesvorstand oder ein Parlamentsmandat." else if (dabei < 1460 && !pa.eigene) "Der Landesverband erwartet mindestens vier Jahre Mitgliedschaft." else null
            AmtTyp.BUNDESVORSTAND -> if (a.none { it.rang >= 30 }) "Dafür brauchst du ein Amt oder Mandat auf Landesebene." else if (dabei < 1460 && !pa.eigene) "Üblich sind mindestens vier Jahre Mitgliedschaft." else null
            AmtTyp.PARTEIVORSITZ -> if (a.none { it.rang >= 45 }) "Dafür brauchst du Landesvorsitz, Bundesvorstand oder ein Bundestagsmandat." else if (dabei < 2550 && !pa.eigene) "Für den Bundesvorsitz erwarten die Delegierten lange Parteierfahrung (sieben Jahre)." else if (!pa.eigene && s.aemterVon(ICH).none { it.typ.rang >= 45 && s.tag - it.seit >= 540 }) "Die Delegierten erwarten mindestens anderthalb Jahre Bewährung in einem Spitzenamt oder Bundestagsmandat." else null
            else -> "Dieses Amt wird nicht durch Wahl vergeben."
        }
    }

    fun wahltag(s: Spielstand, typ: AmtTyp): Tag = when (typ) {
        AmtTyp.ORTSVORSTAND, AmtTyp.KREISVORSITZ -> naechsterMonat(s.tag + 12, if (typ == AmtTyp.ORTSVORSTAND) listOf(2, 5, 9, 11) else listOf(3, 6, 10))
        AmtTyp.LANDESVORSTAND, AmtTyp.LANDESVORSITZ -> naechsterMonat(s.tag + 20, listOf(5, 11))
        else -> s.meinePartei?.naechsterParteitag?.takeIf { it > s.tag + 14 } ?: (s.tag + 200)
    }
    private fun naechsterMonat(ab: Tag, monate: List<Int>): Tag { var t = ab; while (t.datum.monthValue !in monate || t.wochentag != 5) t++; return t }

    fun bewerben(s: Spielstand, typ: AmtTyp): Kandidatur {
        val t = wahltag(s, typ); val k = Kandidatur(s.neu("k"), "P:$typ", ref(s, typ), "", s.tag, t); s.kandidaturen.add(0, k)
        s.termine += Termin(s.neu("t"), t, 1, "Wahl: ${typ.titel}", if (typ.rang >= 50) "Bundesparteitag" else if (typ.rang >= 30) "Landesparteitag" else "Mitgliederversammlung", "parteiwahl", pflicht = true, ref = k.id)
        return k
    }

    fun entscheide(s: Spielstand, k: Kandidatur) {
        val typ = AmtTyp.valueOf(k.art.drop(2)); val pa = s.meinePartei
        if (pa == null || !k.ref.startsWith(pa.id)) { k.status = "zurückgezogen"; return }
        val ebene = POSTEN.first { it.typ == typ }.ebene
        val f = rueckhalt(s, ICH, ebene).toMutableList(); if (k.werbung > 0) f += Faktor("Gespräche mit Delegierten", k.werbung.coerceAtMost(16))
        val schwelle = when (typ) { AmtTyp.ORTSVORSTAND -> 14; AmtTyp.KREISVORSITZ -> 27; AmtTyp.LANDESVORSTAND -> 35; AmtTyp.LANDESVORSITZ -> 47; AmtTyp.BUNDESVORSTAND -> 46; else -> 63 } * (if (pa.eigene) 0.5 else 1.0) * s.szenario.schwierigkeit.ki
        val amt = s.aemter.firstOrNull { it.typ == typ && it.ref == k.ref && it.person != ICH }
        val gegner = ArrayList<Pair<String, Double>>()
        val einzel = typ == AmtTyp.KREISVORSITZ || typ == AmtTyp.LANDESVORSITZ || typ == AmtTyp.PARTEIVORSITZ
        if (amt != null && einzel) { val zieht = s.personen.getValue(amt.person).let { it.alter(s.tag) > 66 || it.loyal < 25 }; if (!zieht) gegner += amt.person to schwelle + 7 + s.normal() * 5 }
        repeat(if (einzel) 1 else 2) { val g = s.personen.values.filter { it.partei == pa.id && !it.real && it.id != ICH && it.aktiv && (ebene == Ebene.BUND || it.land == s.spieler.land) && gegner.none { x -> x.first == it.id } }.maxByOrNull { it.ambition + s.zufall(40) } ?: Personal.fiktiv(s, pa.id, s.spieler.land); gegner += g.id to schwelle + s.normal() * 6 }
        val kraft = f.sumOf { it.wert } + s.normal() * 3.0
        val erg = abstimmung(s, listOf(ICH to kraft) + gegner)
        val gewaehlt = if (einzel) erg.first().first == ICH else erg.indexOfFirst { it.first == ICH } <= 1 && erg.first { it.first == ICH }.second > 24
        k.status = if (gewaehlt) "gewählt" else "nicht gewählt"
        val txt = erg.joinToString(", ") { "${s.personen[it.first]?.name}: ${it.second.zahl()} %" }
        if (gewaehlt) { if (einzel) s.aemter.removeAll { it.typ == typ && it.ref == k.ref }; Karriere.erhalte(s, typ, k.ref); s.ich.ansehen = (s.ich.ansehen + 4).coerceAtMost(100.0) }
        else { s.ich.ansehen = (s.ich.ansehen + 1).coerceAtMost(100.0); erg.first().first.let { g -> s.personen[g]?.let { p -> Personal.kenne(s, p).let { b -> b.rivalitaet = (b.rivalitaet + 12).coerceAtMost(100) }; p.merke(s.tag, "Hat sich gegen dich bei der Wahl durchgesetzt: ${typ.titel}", 5) } } }
        s.chronik.add(0, Chronik(s.tag, "Partei", (if (gewaehlt) "Gewählt: " else "Nicht gewählt: ") + typ.titel, txt, f))
        if (typ.rang >= 30) Medien.partei(s, if (gewaehlt) "${s.spieler.nach} gewinnt Wahl: ${typ.titel}" else "${typ.titel}: ${s.personen[erg.first().first]?.nach} setzt sich durch", txt)
    }

    fun ansprechpartner(s: Spielstand): Person {
        val orts = s.personen.values.filter { it.partei == s.spieler.partei && it.id != ICH && it.gemeinde == s.ich.gemeinde && it.aktiv && !it.real }
        return orts.maxByOrNull { it.beziehung?.gesamt ?: 0 } ?: Personal.fiktiv(s, s.spieler.partei, s.spieler.land, gemeinde = s.ich.gemeinde).also { Personal.kenne(s, it) }
    }

    fun ortsverband(s: Spielstand) {
        val pid = s.spieler.partei ?: return
        if (s.personen.values.count { it.partei == pid && it.gemeinde == s.ich.gemeinde && !it.real } >= 8) return
        val g = s.ich.gemeinde
        repeat(11) { i ->
            val p = Personal.fiktiv(s, pid, s.spieler.land, 21..72, guete = 34 + i * 2, gemeinde = g); if (i < 6) Personal.kenne(s, p, 42 + i, 36 + i)
            when (i) { 10 -> { s.aemter.removeAll { it.typ == AmtTyp.KREISVORSITZ && it.ref == "$pid:$g" }; s.aemter += Amt(AmtTyp.KREISVORSITZ, "$pid:$g", p.id, s.tag); Personal.kenne(s, p, 40, 36) }; 9, 8, 7 -> s.aemter += Amt(AmtTyp.ORTSVORSTAND, "$pid:$g", p.id, s.tag); 6 -> s.aemter += Amt(AmtTyp.GEMEINDERAT, g, p.id, s.tag) }
        }
    }

    // -------------------------------------------------------------- Mitgliedschaft
    fun beitreten(s: Spielstand, id: String): String {
        val pa = s.parteien[id] ?: return "Diese Partei gibt es nicht."
        if (!pa.aktiv || id == "son") return "Diese Partei nimmt derzeit keine Mitglieder auf."
        if (s.spieler.partei == id) return "Du bist dort bereits Mitglied."
        if (!Waehler.tritAn(pa, s.spieler.land)) return "Diese Partei hat an deinem Wohnort keinen Landesverband."
        if (s.ich.antragsziel == id) return "Dein Antrag wird bereits geprüft."
        if (s.spieler.partei != null) austreten(s)
        s.ich.antragsziel = id; s.ich.antragsfrist = s.tag + s.zwischen(9, 18); s.ich.parteistatus = "antrag"
        return "Mitgliedsantrag gestellt. Der Vorstand vor Ort entscheidet bis zum ${s.ich.antragsfrist.kurz()}."
    }
    fun antragEntscheiden(s: Spielstand) {
        val id = s.ich.antragsziel; val pa = s.parteien.getValue(id); s.ich.antragsziel = ""
        val abst = 100 - s.spieler.pos.indices.sumOf { abs(s.spieler.pos[it] - pa.pos[it]) } / 14.0
        val wechsel = s.ich.statistik["austritte"] ?: 0
        if (abst < 30 || wechsel >= 3 && s.chance(0.6)) { s.ich.parteistatus = "keine"; s.chronik.add(0, Chronik(s.tag, "Partei", "Antrag abgelehnt: ${pa.kurz}", if (abst < 30) "Der Vorstand sieht zu große Unterschiede zu den Grundsätzen der Partei." else "Mehrere Parteiwechsel haben Zweifel geweckt.")); return }
        s.spieler.partei = id; s.ich.parteistatus = "mitglied"; s.ich.eintritt = s.tag; s.ich.ansehen = (12.0 - wechsel * 3 + s.ich.bekannt / 5).coerceAtLeast(3.0); pa.mitglieder++; Netzwerk.parteiwechsel(s, null, id)
        s.ich.werdegang += Chronik(s.tag, "Partei", "Eintritt: ${pa.name}"); s.chronik.add(0, Chronik(s.tag, "Partei", "Aufgenommen: ${pa.kurz}", "Willkommen im Ortsverband ${s.gemeinden[s.ich.gemeinde]?.name}."))
        ortsverband(s); val a = ansprechpartner(s)
        s.termine += Termin(s.neu("t"), (s.tag + 5).naechster(2), 2, "Ortsversammlung", s.gemeinden[s.ich.gemeinde]?.name ?: "", "versammlung", listOf(a.id), serie = 14)
        Kontakte.nachrichtVon(s, a, "Willkommen! Schön, dass du dabei bist. Beim nächsten Treffen stelle ich dich vor.")
    }
    fun austreten(s: Spielstand, ausschluss: Boolean = false) {
        val pa = s.meinePartei ?: return
        pa.mitglieder = (pa.mitglieder - 1).coerceAtLeast(0)
        s.aemter.filter { it.person == ICH && it.typ.art in setOf("partei", "fraktion") }.forEach { Karriere.verliere(s, it, if (ausschluss) "Parteiausschluss" else "Parteiaustritt") }
        Netzwerk.parteiwechsel(s, pa.id, null); s.personen.values.forEach { p -> if (p.partei == pa.id && p.beziehung != null) p.merke(s.tag, "Hat die Partei verlassen", if (Netzwerk.stufe(p) == Netzwerk.FREUND) -7 else -20) }
        s.kandidaturen.filter { it.status in setOf("angemeldet", "aufgestellt") }.forEach { it.status = "zurückgezogen" }
        s.termine.removeAll { it.status == "offen" && it.tag >= s.tag && it.art in setOf("versammlung", "parteiwahl", "aufstellung") }
        if (s.kampagne != null) { pa.kasse += s.kampagne!!.budget; s.kampagne = null }
        s.spieler.partei = null; s.ich.parteistatus = "keine"; s.ich.ansehen = 5.0; s.ich.statistik.merge("austritte", 1, Int::plus); s.ich.glaub = (s.ich.glaub - 4).coerceAtLeast(0.0)
        s.ich.werdegang += Chronik(s.tag, "Partei", (if (ausschluss) "Ausschluss: " else "Austritt: ") + pa.name)
        if (pa.eigene) nachfolge(s, pa)
    }

    // -------------------------------------------------------------- Eigene Partei
    fun gruenden(s: Spielstand, e: ParteiEntwurf, start: Boolean = false): Partei {
        if (s.spieler.partei != null) austreten(s)
        s.ich.antragsziel = ""
        var id = "p_" + e.kurz.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "neu" }; while (id in s.parteien) id += "x"
        val p = Partei(id, e.kurz.trim().take(10), e.name.trim(), e.farbe, s.tag, 9, 4500.0, e.pos.copyOf(), e.profil.ifBlank { "Neu gegründete Partei mit eigenem Programm." }, listOf("Gründungskreis", "Neumitglieder"), eigene = true, logo = e.logo, slogan = e.slogan,
            prioritaeten = e.prioritaeten.toMutableList(), hauptsitz = e.hauptsitz, beitrag = e.beitrag, satzung = e.satzung, aktiv = false, wappen = e.wappen, geschlossen = 78, naechsterParteitag = s.tag + 330)
        for (l in Waehler.laender) { p.basis[l] = -8.0; p.orga[l] = if (l == s.spieler.land) 6 else 0 }
        s.parteien[id] = p; s.spieler.partei = id; s.ich.parteistatus = "mitglied"; s.ich.eintritt = s.tag; s.ich.ansehen = 55.0
        s.story.marken.remove("partei_anerkannt")
        val namen = e.gruenderteam.filter { it.isNotBlank() }
        repeat(8) { i -> val x = Personal.fiktiv(s, id, s.spieler.land, 23..68, guete = 42, gemeinde = s.ich.gemeinde); namen.getOrNull(i)?.trim()?.split(" ", limit = 2)?.let { n -> x.vor = n[0]; if (n.size > 1) x.nach = n[1] }; Personal.kenne(s, x, 58, 54); x.loyal = 74 }
        val t = s.tag + (if (start) 6 else 14)
        s.termine += Termin(s.neu("t"), t, 2, "Gründungsversammlung ${p.kurz}", e.hauptsitz.ifBlank { "Bürgerhaus" }, "gruendung", s.personen.values.filter { it.partei == id && it.id != ICH }.map { it.id }.take(8), pflicht = true, ref = id)
        s.ich.werdegang += Chronik(s.tag, "Partei", "Initiative zur Gründung: ${p.name}")
        return p
    }
    fun gruendungsversammlung(s: Spielstand, id: String) {
        val p = s.parteien[id] ?: return; if (p.aktiv) return
        p.aktiv = true; s.aemter += Amt(AmtTyp.ORTSVORSTAND, "$id:${s.ich.gemeinde}", s.personen.values.first { it.partei == id && it.id != ICH }.id, s.tag)
        val team = s.personen.values.filter { it.partei == id && it.id != ICH }.sortedByDescending { it.ambition }
        val f = rueckhalt(s, ICH, Ebene.BUND); val erg = abstimmung(s, listOf(ICH to f.sumOf { it.wert } + 14.0, team[0].id to 16.0 + s.normal() * 6))
        if (erg[0].first == ICH) Karriere.erhalte(s, AmtTyp.PARTEIVORSITZ, id) else { s.aemter += Amt(AmtTyp.PARTEIVORSITZ, id, team[0].id, s.tag); Karriere.erhalte(s, AmtTyp.BUNDESVORSTAND, id) }
        s.aemter += Amt(AmtTyp.GENERALSEKRETAER, id, team[1].id, s.tag); team.drop(2).take(3).forEach { s.aemter += Amt(AmtTyp.BUNDESVORSTAND, id, it.id, s.tag) }
        aktualisiereBasis(s, p); Waehler.aktualisiere(s)
        s.chronik.add(0, Chronik(s.tag, "Partei", "${p.name} gegründet", "Vorstandswahl: " + erg.joinToString(", ") { "${s.personen[it.first]?.name} ${it.second.zahl()} %" }, f))
        Medien.partei(s, "Neue Partei gegründet: ${p.name}", "In ${s.gemeinden[s.ich.gemeinde]?.name} hat sich die Partei ${p.name} (${p.kurz}) gegründet. ${p.slogan}".trim())
        s.termine += Termin(s.neu("t"), (s.tag + 9).naechster(2), 2, "Treffen der Aktiven", s.gemeinden[s.ich.gemeinde]?.name ?: "", "versammlung", team.take(3).map { it.id }, serie = 14)
    }
    /** Wählbarkeit neuer Parteien: Organisation, Bekanntheit und Programmpassung ersetzen fehlende Tradition. */
    fun aktualisiereBasis(s: Spielstand, p: Partei) {
        val chef = s.inhaber(AmtTyp.PARTEIVORSITZ, p.id); val bek = if (chef?.id == ICH) s.ich.bekannt else (chef?.bekannt ?: 5).toDouble()
        val glaub = if (chef?.id == ICH) s.ich.glaub else 50.0
        for (l in Waehler.laender) {
            val anteil = s.stand[l]?.get(p.id) ?: 0.0
            val ziel = -7.4 + (p.orga[l] ?: 0) * 0.024 + bek * 0.026 + (glaub - 50) * 0.008 + kotlin.math.ln(1 + p.mitglieder / 150.0) * 0.17 - (anteil - 9).coerceAtLeast(0.0) * 0.10
            p.basis[l] = if (p.basis[l] == null || p.basis.getValue(l) < -7.9) ziel else p.basis.getValue(l) + (ziel - p.basis.getValue(l)) * 0.07
        }
    }
    fun unterschriftenbedarf(s: Spielstand, land: String): Int = minOf(2000, (Waehler.merkmale.getValue(land).wb / 1000).toInt())

    private fun nachfolge(s: Spielstand, pa: Partei) {
        if (s.inhaber(AmtTyp.PARTEIVORSITZ, pa.id) == null) { val n = s.personen.values.filter { it.partei == pa.id && it.id != ICH && it.aktiv }.maxByOrNull { it.ambition + it.attr[Attr.FUEHRUNG.ordinal] } ?: Personal.fiktiv(s, pa.id, "BE", guete = 52); s.aemter += Amt(AmtTyp.PARTEIVORSITZ, pa.id, n.id, s.tag) }
    }

    // -------------------------------------------------------------- Monatliche Entwicklung aller Parteien
    fun monat(s: Spielstand) {
        for (p in s.parteien.values.toList()) {
            if (p.id == "son" || !p.aktiv) continue
            val st = s.stand["BT"]?.get(p.id) ?: 0.0
            val ziel = if (p.eigene) (st * 2600 + (p.orga.values.sum() * 3)).coerceAtLeast(12.0) else p.mitglieder * (1 + (p.dyn * 0.04)).coerceIn(0.97, 1.03)
            p.mitglieder = (p.mitglieder + ((ziel - p.mitglieder) * (if (p.eigene) 0.035 else 0.3)).toInt() + if (p.eigene) 1 else 0).coerceAtLeast(7)
            val foerder = if (berechtigt(s, p)) st / 100 * 46e6 * 1.0 / 12 else 0.0
            val einn = p.mitglieder * p.beitrag * (if (p.eigene) 1.0 else 0.9) + foerder + (if (p.eigene) s.ich.netzwerk * 12 else 0.0)
            val kosten = if (p.eigene) p.personalstellen * 4300.0 + p.orga.values.sum() * 45.0 + 150 + p.mitglieder * 0.9 + (p.kasse - 150000).coerceAtLeast(0.0) * 0.05 + foerder * 0.5 else einn * 0.94
            p.kasse = (p.kasse + einn - kosten).coerceAtLeast(-50000.0)
            if (p.eigene) {
                for (l in p.orga.keys.toList()) { val o = p.orga.getValue(l); val x = p.personalstellen * 0.35 + p.mitglieder / 4000.0; if (o > 0) p.orga[l] = (o + (if (s.zufall() < x) 1 else 0) - (if (o > 25 && p.kasse < 0) 1 else 0)).coerceIn(0, 95) }
                if (p.kasse < 0 && p.personalstellen > 0) { p.personalstellen--; s.chronik.add(0, Chronik(s.tag, "Partei", "Stelle gestrichen", "Die Parteikasse ist leer. Eine hauptamtliche Stelle fällt weg.")) }
                for (l in Waehler.laender) if (l !in p.zugelassen && s.story.marken["partei_anerkannt"] != null && (p.orga[l] ?: 0) >= 5) { p.unterschriften[l] = (p.unterschriften[l] ?: 0) + (p.orga.getValue(l) * 5 + p.mitglieder / 25); pruefeZulassung(s, p, l) }
                aktualisiereBasis(s, p)
            } else {
                // Programmatische Entwicklung: langsam in Richtung der eigenen Wählerschaft und der Parteispitze.
                val chef = s.inhaber(AmtTyp.PARTEIVORSITZ, p.id)
                if (chef != null && !chef.real) { val i = s.zufall(14); p.pos[i] = (p.pos[i] + (chef.pos[i] - p.pos[i]) * 0.06).toInt().coerceIn(-100, 100) }
                for (l in p.orga.keys.toList()) if (s.chance(0.1)) p.orga[l] = (p.orga.getValue(l) + (if (p.dyn > 0) 1 else -1)).coerceIn(4, 96)
            }
            p.geschlossen = (p.geschlossen + ((62 + p.dyn * 14 - p.geschlossen) * 0.08 + s.normal() * 1.5).toInt()).coerceIn(15, 95)
            p.trend.add(0, p.mitglieder); if (p.trend.size > 60) p.trend.removeAt(60)
            // Langfristige Neubindung: Stimmung geht teilweise in Stammwählerschaft über. Gedämpft wird nur, was über den Ausgangswert hinauswächst, sonst verlöre jede starke Partei allein durch Zeitablauf.
            for (l in p.basis.keys.toList()) { val a = s.stand[l]?.get(p.id) ?: 0.0; var b = p.basis.getValue(l) + p.dyn * 0.022 + (p.dynLand[l] ?: 0.0) * 0.02 + s.normal() * 0.011; if (a > 24 && b > (p.anker[l] ?: -99.0)) b -= (a - 24) * 0.0022; if (a < 2.5 && !p.eigene && basisgross(p.id)) b += 0.02; p.anker[l]?.let { b += (it - b) * 0.005 }; p.basis[l] = b }
            p.dyn *= 0.93; for (l in p.dynLand.keys.toList()) p.dynLand[l] = p.dynLand.getValue(l) * 0.9
            if (p.naechsterParteitag <= s.tag + 30 && p.naechsterParteitag > s.tag) Unit
        }
        for (m in s.einflussfaktoren.values) { for (k in m.keys.toList()) m[k] = m.getValue(k) * 0.82; m.entries.removeAll { abs(it.value) < 0.35 } }
        rivalen(s); spaltung(s)
    }

    /**
     * Anhaltender Streit kann eine Partei teilen. Die Regel gilt für alle größeren Parteien gleich, entsteht allein aus dem Spielverlauf
     * und führt zu einer erfundenen neuen Partei mit erfundenem Personal.
     */
    private val SPALTNAMEN = listOf("Bündnis Aufbruch" to "BA", "Neue Verantwortung" to "NV", "Offene Mitte" to "OM", "Gemeinsam Gestalten" to "GG", "Forum Zukunft" to "FZ", "Unabhängige Liste" to "UL")
    /** Geringe Geschlossenheit und anhaltend schlechte Stimmung zusammen; Werte über 5,5 sind selten (rund 2 % aller Parteimonate). */
    private fun konflikt(p: Partei) = (60 - p.geschlossen) - p.dyn * 30
    private fun spaltung(s: Spielstand) {
        if (s.tag - s.szenario.start < 1200 || s.tag - (s.story.marken["spaltung"] ?: -99999) < 3000) return
        val p = s.parteien.values.filter { it.aktiv && !it.eigene && it.id != "son" && konflikt(it) > 5.5 && (s.stand["BT"]?.get(it.id) ?: 0.0) > 9 && it.id !in setOf("csu", "avu") }.maxByOrNull { konflikt(it) } ?: return
        if (!s.chance(0.05)) return; val (name, kurz) = SPALTNAMEN.firstOrNull { (n, _) -> s.parteien.values.none { it.name == n } } ?: return; s.story.marken["spaltung"] = s.tag
        val id = "x_" + kurz.lowercase(); val pos = IntArray(FELDER) { (p.pos[it] * 0.55 + s.normal() * 22).toInt().coerceIn(-90, 90) }; val m = (p.mitglieder * 0.09).toInt().coerceAtLeast(400)
        val n = Partei(id, kurz, name, listOf(0xFF7A5BA6, 0xFF2F7F79, 0xFFB0752C, 0xFF5C6F8C)[s.zufall(4)], s.tag, m, p.kasse * 0.06, pos, "Fiktive Abspaltung, entstanden im Spielverlauf am ${s.tag.kurz()}.", listOf("Gründungskreis", "Pragmatiker"), naechsterParteitag = (s.tag + 200).naechster(5)); s.parteien[id] = n
        for (l in Waehler.laender) if (Waehler.tritAn(p, l)) { val b = p.basis[l] ?: -3.0; n.basis[l] = b - 1.5; n.anker[l] = b - 2.4; p.basis[l] = b - 0.22; n.orga[l] = ((p.orga[l] ?: 20) * 0.4).toInt().coerceAtLeast(5); n.zugelassen += l } else { n.basis[l] = -5.0; n.anker[l] = -5.0; n.orga[l] = 5; n.zugelassen += l }
        n.ausschluss += p.ausschluss; for (x in s.parteien.values) if (p.id in x.ausschluss) x.ausschluss += id; p.mitglieder -= m; p.geschlossen = 60
        for (pl in s.parlamente.values) { val k = pl.sitze[p.id] ?: continue; val ab = (k * 0.07).toInt(); if (ab > 0 && pl.id != "EP") { pl.sitze[p.id] = k - ab; pl.sitze.merge(id, ab, Int::plus) } }
        s.aemter += Amt(AmtTyp.PARTEIVORSITZ, id, Personal.fiktiv(s, id, "BE", 40..58, guete = 58).id, s.tag); s.aemter += Amt(AmtTyp.GENERALSEKRETAER, id, Personal.fiktiv(s, id, "NW", 32..50, guete = 54).id, s.tag); for (l in Waehler.laender) s.aemter += Amt(AmtTyp.LANDESVORSITZ, "$id:$l", Personal.fiktiv(s, id, l, 32..60, guete = 47).id, s.tag)
        Waehler.aktualisiere(s); Medien.partei(s, "$name gründet sich", "Nach langem Streit verlässt ein Teil der ${p.kurz} die Partei. Ein Teil der Abgeordneten wechselt mit."); s.chronik.add(0, Chronik(s.tag, "Partei", "Abspaltung: $name", "Aus der ${p.kurz} entsteht eine neue Partei."))
    }
    private fun basisgross(id: String) = Wahlen.basisId(id) in setOf("cdu", "csu", "spd", "gru", "fdp", "afd", "lin")
    /** Staatliche Teilfinanzierung erst nach einem Wahlerfolg: 0,5 % bundesweit oder 1 % in einem Land. */
    fun berechtigt(s: Spielstand, p: Partei): Boolean = !p.eigene || s.wahlen.any { !it.real && ((it.parlament == "BT" || it.parlament == "EP") && (it.prozent[p.id] ?: 0.0) >= 0.5 || it.parlament.startsWith("LT-") && (it.prozent[p.id] ?: 0.0) >= 1.0) }
    fun pruefeZulassung(s: Spielstand, p: Partei, l: String) { if ((p.unterschriften[l] ?: 0) >= unterschriftenbedarf(s, l) && p.zugelassen.add(l)) { s.chronik.add(0, Chronik(s.tag, "Partei", "Landesliste zugelassen: ${landname(l)}", "Die nötigen Unterstützungsunterschriften liegen vor.")); s.story.marken["zugelassen"] = p.zugelassen.size } }

    /** Parteitag: Führung bestätigen oder ablösen, Programm fortschreiben. */
    fun parteitag(s: Spielstand, p: Partei) {
        p.naechsterParteitag = (s.tag + 360 + s.zufall(30)).naechster(5); Arbeitsplatz.entscheideAntrag(s, p)
        val amtsz = s.tag.datum.year % p.satzung.amtszeitJahre == 0 || p.dyn < -0.5
        if (!amtsz) return
        for (a in s.aemter.filter { it.typ == AmtTyp.PARTEIVORSITZ && it.ref == p.id }) {
            if (a.person == ICH) {
                val f = rueckhalt(s, ICH, Ebene.BUND); val k = f.sumOf { it.wert } + (p.dyn * 16).toInt()
                val g = s.personen.values.filter { it.partei == p.id && it.id != ICH && it.aktiv && !it.real }.maxByOrNull { it.ambition + it.attr[Attr.FUEHRUNG.ordinal] }
                val erg = abstimmung(s, listOf(ICH to k.toDouble(), (g?.id ?: ICH + "x") to (if (p.eigene) 24.0 else 40.0) * s.szenario.schwierigkeit.ki + s.normal() * 5))
                if (erg[0].first != ICH && g != null) { Karriere.verliere(s, a, "Vom Parteitag abgewählt"); s.aemter += Amt(AmtTyp.PARTEIVORSITZ, p.id, g.id, s.tag); Medien.partei(s, "${p.kurz}: ${g.name} übernimmt den Parteivorsitz", "Kampfabstimmung auf dem Parteitag: " + erg.joinToString { "${s.personen[it.first]?.nach} ${it.second.zahl()} %" }) }
                else s.chronik.add(0, Chronik(s.tag, "Partei", "Im Vorsitz bestätigt", erg.joinToString { "${s.personen[it.first]?.name}: ${it.second.zahl()} %" }, f))
                continue
            }
            val alt = s.personen[a.person]; val halten = (alt?.alter(s.tag) ?: 70) < 67 && (p.dyn > -0.35 || s.chance(0.45)) && s.chance(0.86)
            if (!halten) {
                val n = s.personen.values.filter { it.partei == p.id && it.id != ICH && it.aktiv && it.id != a.person && it.alter(s.tag) < 64 && s.aemter.none { x -> x.person == it.id && x.typ == AmtTyp.PARTEIVORSITZ } }.maxByOrNull { rueckhalt(s, it.id, Ebene.BUND).sumOf { f -> f.wert } + s.zufall(14) } ?: Personal.fiktiv(s, p.id, "BE", guete = 58)
                s.aemter.remove(a); s.aemter += Amt(AmtTyp.PARTEIVORSITZ, p.id, n.id, s.tag); Waehler.impuls(s, p.id, 0.03 + s.normal() * 0.04, "Neue Parteispitze")
                Medien.partei(s, "${p.kurz}: Parteitag wählt ${n.name} an die Spitze", "Der Bundesparteitag hat die Führung neu bestimmt.")
            }
        }
        s.aemter.filter { it.typ == AmtTyp.GENERALSEKRETAER && it.ref == p.id }.forEach { a -> if (a.person != ICH && s.chance(0.35)) { s.aemter.remove(a); val v = s.inhaber(AmtTyp.PARTEIVORSITZ, p.id)
            if (s.spieler.partei == p.id && v?.id != ICH && (s.ich.ansehen + s.ich.bekannt) > 85 && (v?.beziehung?.gesamt ?: 0) > 45) s.entscheidungen += Entscheidung(s.neu("d"), "generalsekretaer", "Angebot: Generalsekretariat", "Der Parteivorsitz möchte dich als Generalsekretär/in vorschlagen. Das Amt bringt Einfluss, aber auch dichte Termine.", listOf(Option("Annehmen"), Option("Ablehnen")), s.tag + 7, true, ref = p.id, vorgabe = 1, seit = s.tag)
            s.aemter += Amt(AmtTyp.GENERALSEKRETAER, p.id, (s.personen.values.filter { it.partei == p.id && it.id != ICH && it.aktiv && !it.real }.maxByOrNull { it.attr[Attr.MEDIEN.ordinal] + s.zufall(20) } ?: Personal.fiktiv(s, p.id, "BE", guete = 54)).id, s.tag) } }
    }

    /** Landesverbände und Vorstände ohne Spielerbeteiligung erneuern. */
    private fun rivalen(s: Spielstand) {
        for (a in s.aemter.filter { it.person != ICH && it.typ in setOf(AmtTyp.LANDESVORSITZ, AmtTyp.BUNDESVORSTAND, AmtTyp.KREISVORSITZ, AmtTyp.ORTSVORSTAND) }) {
            val p = s.personen[a.person]; val alt = p?.alter(s.tag) ?: 80
            if (p == null || !p.aktiv || alt > 68 && s.chance(0.12) || s.chance(0.006)) { s.aemter.remove(a); val teile = a.ref.split(":"); val l = teile.getOrNull(1)?.take(2) ?: p?.land ?: "BE"; if (s.parteien[teile[0]] != null) s.aemter += Amt(a.typ, a.ref, Personal.fiktiv(s, teile[0], if (l in Waehler.laender) l else s.spieler.land, 30..58, guete = 48, gemeinde = if (a.typ.rang < 25) teile.getOrNull(1) else null).id, s.tag) }
        }
    }

    fun fusion(s: Spielstand, ziel: String): String {
        val p = s.meinePartei ?: return "Du hast keine Partei."; val z = s.parteien[ziel] ?: return "Unbekannte Partei."
        if (!p.eigene || !s.darf(Recht.PARTEI_FUEHREN)) return Recht.PARTEI_FUEHREN.begruendung
        val nah = 100 - p.pos.indices.sumOf { abs(p.pos[it] - z.pos[it]) } / 14.0
        if (nah < 62) return "Die Programme liegen zu weit auseinander (Nähe ${nah.toInt()} von 100)."
        val zustimmung = nah * 0.6 + s.ich.ansehen * 0.3 + s.normal() * 6
        if (zustimmung < 58) return "Die Mitglieder lehnen den Zusammenschluss ab (${(zustimmung * 0.8).toInt()} % Zustimmung, nötig sind zwei Drittel)."
        s.personen.values.filter { it.partei == p.id }.forEach { it.partei = ziel }; z.mitglieder += p.mitglieder; z.kasse += p.kasse; Waehler.impuls(s, ziel, 0.05, "Zusammenschluss mit ${p.kurz}")
        s.aemter.filter { it.ref == p.id || it.ref.startsWith(p.id + ":") }.forEach { if (it.person == ICH) Karriere.verliere(s, it, "Zusammenschluss") else s.aemter.remove(it) }
        for (pl in s.parlamente.values) pl.sitze.remove(p.id)?.let { n -> pl.sitze.merge(ziel, n, Int::plus) }
        p.aktiv = false; s.ich.eintritt = s.tag - 800; s.ich.ansehen = 45.0; ortsverband(s); Karriere.erhalte(s, AmtTyp.BUNDESVORSTAND, ziel)
        Waehler.aktualisiere(s); Medien.partei(s, "${p.kurz} schließt sich ${z.kurz} an", "Beide Parteien haben den Zusammenschluss beschlossen."); return "Zusammenschluss beschlossen. Du gehörst dem Bundesvorstand der ${z.kurz} an."
    }
}

object Karriere {
    /** Reichweite und Ansehen wachsen mit der politischen Ebene; darüber hinaus verblasst Aufmerksamkeit wieder. */
    fun grenzeBekannt(s: Spielstand): Double = doubleArrayOf(5.0, 9.0, 18.0, 31.0, 50.0, 78.0, 98.0)[s.rangstufe()] + (if (s.hat(AmtTyp.PARTEIVORSITZ) && s.meinePartei?.eigene == true) 4 + (s.stand["BT"]?.get(s.spieler.partei) ?: 0.0).coerceAtMost(12.0) * 1.8 else 0.0)
    fun grenzeAnsehen(s: Spielstand): Double = doubleArrayOf(18.0, 33.0, 46.0, 60.0, 74.0, 86.0, 94.0)[s.rangstufe()] + (if (s.meinePartei?.eigene == true) 25 else 0)
    fun woche(s: Spielstand) { val i = s.ich; val gb = grenzeBekannt(s).coerceAtMost(100.0); val ga = grenzeAnsehen(s).coerceAtMost(100.0); if (i.bekannt > gb) i.bekannt -= (i.bekannt - gb) * 0.05; if (i.ansehen > ga) i.ansehen -= (i.ansehen - ga) * 0.08; val gn = 34.0 + s.rangstufe() * 11; if (i.netzwerk > gn) i.netzwerk -= (i.netzwerk - gn) * 0.06 }
    fun erhalte(s: Spielstand, typ: AmtTyp, ref: String) {
        if (s.hat(typ, ref)) return
        // Regierungsämter verschiedener Ebenen sind unvereinbar; Kanzleramt und Ministerium schließen sich im Modell aus.
        val exekutive = setOf(AmtTyp.KANZLER, AmtTyp.MINISTER, AmtTyp.MP, AmtTyp.LANDESMINISTER, AmtTyp.BUERGERMEISTER, AmtTyp.STAATSSEKRETAER, AmtTyp.BTPRAESIDENT, AmtTyp.BUNDESPRAESIDENT)
        if (typ in exekutive) for (a in s.aemter.filter { it.person == ICH && it.typ in exekutive || it.person == ICH && it.typ == AmtTyp.VIZEKANZLER && typ != AmtTyp.MINISTER }.toList()) { verliere(s, a, "Unvereinbar mit neuem Amt"); if (a.typ == AmtTyp.MP) Regieren.starteBildung(s, "LT-${a.ref}") }
        if (typ in setOf(AmtTyp.KANZLER, AmtTyp.MINISTER, AmtTyp.MP)) s.aemter.filter { it.person == ICH && it.typ in setOf(AmtTyp.AUSSCHUSSVORSITZ, AmtTyp.SPRECHER, AmtTyp.FRAKTIONSVORSTAND, AmtTyp.FRAKTIONSVORSITZ, AmtTyp.PGF) }.toList().forEach { verliere(s, it, "Wechsel in die Regierung") }
        val a = Amt(typ, ref, ICH, s.tag); s.aemter += a; val t = s.amtstitel(a)
        s.ich.werdegang += Chronik(s.tag, "Amt", t, "Amtsantritt"); s.chronik.add(0, Chronik(s.tag, "Karriere", t, "Du trittst das Amt an."))
        s.ich.statistik.merge("aemter", 1, Int::plus); s.ich.bekannt = (s.ich.bekannt + typ.rang / 14.0).coerceAtMost(100.0); s.ich.netzwerk = (s.ich.netzwerk + typ.rang / 10.0).coerceAtMost(100.0)
        if (typ.rang >= 40 && typ.art in setOf("mandat", "regierung", "staat") && s.ich.beruf != "politik") { s.ich.werdegang += Chronik(s.tag, "Beruf", "Bisheriger Beruf ruht", BERUFE.firstOrNull { it.id == s.ich.beruf }?.titel ?: ""); s.ich.statistik["altberuf"] = BERUFE.indexOfFirst { it.id == s.ich.beruf }; s.ich.beruf = "politik"; s.ich.arbeitszeit = 1 }
        s.personen.values.filter { it.kreis == Kreis.PRIVAT || it.kreis == Kreis.FAMILIE }.sortedByDescending { it.beziehung?.gesamt ?: 0 }.take(1).forEach { Kontakte.nachrichtVon(s, it, "Glückwunsch! ${t.substringBefore(" ·")} – das hast du dir verdient.") }
        if (typ.rang >= 55 && s.ich.stab.isEmpty()) Leben.stabEinstellen(s, 2)
    }
    fun verliere(s: Spielstand, a: Amt, grund: String) {
        val t = s.amtstitel(a); s.aemter.remove(a); s.ich.werdegang += Chronik(s.tag, "Amt", "Ende: $t", grund); s.chronik.add(0, Chronik(s.tag, "Karriere", "Amt beendet: $t", grund))
        if (s.ich.beruf == "politik" && s.aemterVon(ICH).none { it.typ.rang >= 40 && it.typ.art in setOf("mandat", "regierung", "staat") }) {
            val b = BERUFE.getOrNull(s.ich.statistik["altberuf"] ?: -1) ?: BERUFE.first { it.id == "verwaltung" }
            s.ich.beruf = b.id; s.ich.arbeitszeit = b.stunden; s.ich.gehalt = b.gehalt; s.ich.werdegang += Chronik(s.tag, "Beruf", "Rückkehr in den Beruf", b.titel); s.ich.konto += 12000.0
        }
    }
}
