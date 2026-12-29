package no.topplue.oppgaver

import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MerkeTest {
    private val dag = LocalDate.of(2026, 12, 28)

    private fun merke(id: String) = Merke.med(id)!!

    private fun type(id: String) = Oppgavetype.med(id)!!

    private fun Historikk.antall(id: String) = fremgang().single { it.merke.id == id }.antall

    private fun Historikk.faatt() = fremgang().filter { it.faatt }.map { it.merke.id }.toSet()

    /** R er riktig, H er riktig med hjelp og G er galt. */
    private fun svar(id: String, utfall: String, den: LocalDate = dag) = utfall.map {
        Hendelse.Svar(den, type(id), when (it) { 'R' -> Utfall.RIKTIG; 'H' -> Utfall.RIKTIG_MED_HJELP; else -> Utfall.GALT })
    }

    private fun ovelse(type: Ovelsestype, gjort: Boolean = true) = Hendelse.Ovelsesvar(dag, type, Nivaa.EN, gjort)

    @Test
    fun `merkene er komplette, og id-ene er de som ligger lagret paa telefonen`() {
        assertEquals(
            "forsteOppgave forsteOkt littAvAlt oppgaver50 oppgaver250 oppgaver1000 laertAvFeil olaNordmann feilfriRunde " +
                "MATTE-TO MATTE-TRE HODEREGNING-TO HODEREGNING-TRE TALLREKKER-TO TALLREKKER-TRE FUNKSJONER-TO FUNKSJONER-TRE MAAL-TO MAAL-TRE NORSK-TO NORSK-TRE ORDLOGIKK-TO ORDLOGIKK-TRE ENGELSK-TO ENGELSK-TRE MAANEDER-TO MAANEDER-TRE KALENDER-TO KALENDER-TRE ALFABET-TO ALFABET-TRE MUSKLER-TO MUSKLER-TRE KOSTHOLD-TO KOSTHOLD-TRE HUKOMMELSE-TO HUKOMMELSE-TRE TRAFIKK-TO TRAFIKK-TRE " +
                "plussSkriftlig minusSkriftlig gangeSkriftlig deleSkriftlig sudoku4 sudoku6 sudoku9 ovelser10 ovelser50 alleOvelser " +
                "morgenfugl matpakke helgekos ekstranummer takkForHjelpen gaIkkeOpp uteAvSyne kleinStillhet fastInventar " +
                "nysgjerrig svaret42 sofagris piDagen syttendeMai nyttaar",
            Merke.alle.joinToString(" "), "en id må aldri endres eller fjernes",
        )
        assertEquals(64, Merke.alle.map { it.navn }.toSet().size)
        for (m in Merke.alle) {
            for (tekst in listOfNotNull(m.gruppe, m.navn, m.krav, m.ledetraad) + m.symbol.lines()) sjekkTegn(tekst)
            assertTrue(m.krav.endsWith(".") && m.krav.first().isUpperCase() && !m.navn.endsWith("."), m.krav)
            assertTrue(m.symbol.lines().size <= 2 && m.symbol.lines().all { it.length <= 6 }, m.symbol)
            // Ledetråden må ikke røpe hvilket merke det er.
            assertTrue(m.ledetraad?.let { m.navn !in it && it.endsWith(".") } != false && (m.ledetraad != null) == (m.gruppe == "Hemmelige"), "${m.ledetraad}")
            assertTrue(m.maal > 0)
        }
        assertEquals(Fremgang(Merke.alle[0], 0), Historikk().fremgang()[0])
        assertTrue(Historikk().faatt().isEmpty())
    }

    /** Alt som skal til for merket, i den rekkefølgen det skjer. Uten den siste hendelsen er merket ikke fått. */
    private fun akkuratNok(id: String): List<Hendelse> = when (id) {
        "forsteOppgave" -> svar("dobling", "GGH")
        "forsteOkt" -> svar("dobling", "RRRRRRRRRR") + Hendelse.Oktferdig(dag)
        "littAvAlt" -> Kategori.entries.flatMap { svar(Oppgavetype.typer(it, Nivaa.EN)[0].id, "G") } + ovelse(Ovelsestype.UTFALL) + Hendelse.Sudokulost(dag, Sudokustorrelse.SEKS, 40)
        "oppgaver50" -> svar("dobling", "G".repeat(9) + "RH".repeat(25))
        "oppgaver250" -> svar("dobling", "G".repeat(9) + "RH".repeat(125))
        "oppgaver1000" -> svar("dobling", "G".repeat(9) + "RH".repeat(500))
        // Oppgavene uten slutt teller ikke, og ikke den samme oppgaven to ganger eller med galt svar.
        "olaNordmann" -> Oppgavetype.alle.flatMap { t -> List(t.antallUlike ?: 3) { Hendelse.Svar(dag, t, if (it % 2 == 0) Utfall.RIKTIG else Utfall.RIKTIG_MED_HJELP, "$it") } }.sortedBy { it.type.id == "gangetabellen" }.let {
            it.dropLast(1) + it.first() + it.last().copy(utfall = Utfall.GALT) + it.last()
        }
        "laertAvFeil" -> svar("dobling", "GRR") + svar("dobling", "R", dag.plusDays(1)) + svar("dobling", "RR", dag.plusDays(2)) + svar("dobling", "R", dag.plusDays(4))
        "feilfriRunde" -> svar("dobling", "GRRRRRRRRRR") + Hendelse.Rundeferdig(dag)
        "sudoku4" -> listOf(Hendelse.Sudokulost(dag, Sudokustorrelse.SEKS, 0), Hendelse.Sudokulost(dag, Sudokustorrelse.FIRE, 9))
        "sudoku6" -> listOf(Hendelse.Sudokulost(dag, Sudokustorrelse.NI, 0), Hendelse.Sudokulost(dag, Sudokustorrelse.SEKS, 9))
        "sudoku9" -> listOf(Hendelse.Sudokulost(dag, Sudokustorrelse.FIRE, 0), Hendelse.Sudokulost(dag, Sudokustorrelse.NI, 9))
        "ovelser10" -> List(9) { ovelse(Ovelsestype.KNEBOY) } + ovelse(Ovelsestype.UTFALL, gjort = false) + ovelse(Ovelsestype.KNEBOY)
        "ovelser50" -> List(49) { ovelse(Ovelsestype.KNEBOY) } + ovelse(Ovelsestype.UTFALL, gjort = false) + ovelse(Ovelsestype.KNEBOY)
        "alleOvelser" -> Ovelsestype.entries.map { ovelse(it, gjort = it != Ovelsestype.ARMHEVINGER) } + ovelse(Ovelsestype.ARMHEVINGER)
        in listOf("plussSkriftlig", "minusSkriftlig", "gangeSkriftlig", "deleSkriftlig") ->
            svar(id, "R") + Hendelse.PaaArk(dag, type("brokGange")) + Hendelse.PaaArk(dag, type(id))
        "morgenfugl" -> svar("dobling", "R") + Hendelse.Gjort(dag, Paafunn.MATPAKKE) + Hendelse.Gjort(dag, Paafunn.MORGENFUGL)
        "matpakke" -> svar("dobling", "R") + Hendelse.Gjort(dag, Paafunn.MORGENFUGL) + Hendelse.Gjort(dag, Paafunn.MATPAKKE)
        "nysgjerrig" -> svar("dobling", "R") + Hendelse.Gjort(dag, Paafunn.SVARET_42) + Hendelse.Gjort(dag, Paafunn.NYSGJERRIG)
        "svaret42" -> svar("dobling", "R") + Hendelse.Gjort(dag, Paafunn.NYSGJERRIG) + Hendelse.Gjort(dag, Paafunn.SVARET_42)
        // Søndag 3. og lørdag 9. januar 2027 er ikke samme helg. Å velge nivå er ikke å bruke appen.
        "helgekos" -> svar("dobling", "G", LocalDate.of(2027, 1, 3)) + svar("dobling", "G", LocalDate.of(2027, 1, 9)) +
            Hendelse.NyttNivaa(LocalDate.of(2027, 1, 10), Kategori.MATTE, Nivaa.TO) + Hendelse.Sudokulost(LocalDate.of(2027, 1, 10), Sudokustorrelse.FIRE, 0)
        "ekstranummer" -> listOf(Hendelse.Oktferdig(dag), Hendelse.Oktferdig(dag.plusDays(1)), Hendelse.Rundeferdig(dag.plusDays(1)), Hendelse.Oktferdig(dag.plusDays(1)))
        "takkForHjelpen" -> svar("dobling", "HR".repeat(24) + "GH")
        "gaIkkeOpp" -> svar("dobling", "GGGG" + "RRRRRGGGGG") + Hendelse.Rundeferdig(dag)
        // Seks dager fri er ikke nok. Fra 7. til 15. er det sju dager imellom.
        "uteAvSyne" -> svar("dobling", "R") + svar("dobling", "R", dag.plusDays(7)) + svar("dobling", "R", dag.plusDays(15))
        "kleinStillhet" -> svar("dobling", "R") + svar("dobling", "R", dag.plusDays(31))
        "fastInventar" -> (0L until 12).flatMap { svar("dobling", "R", dag.plusMonths(it * 5)) }
        "sofagris" -> List(4) { ovelse(Ovelsestype.UTFALL, gjort = false) } + ovelse(Ovelsestype.UTFALL) + List(5) { ovelse(Ovelsestype.UTFALL, gjort = false) }
        "piDagen" -> svar("potens", "R", LocalDate.of(2027, 3, 13)) + svar("dobling", "R", LocalDate.of(2027, 3, 14)) + svar("potens", "G", LocalDate.of(2027, 3, 14))
        "syttendeMai" -> svar("potens", "R", LocalDate.of(2027, 5, 16)) + svar("dobling", "G", LocalDate.of(2027, 5, 17))
        "nyttaar" -> svar("potens", "R", LocalDate.of(2026, 12, 31)) + svar("dobling", "G", LocalDate.of(2027, 1, 1))
        else -> {
            val (kategori, nivaa) = id.split("-").let { (k, n) -> Kategori.valueOf(k) to Nivaa.valueOf(n) }
            val (riktige, blant) = if (kategori in setOf(Kategori.MAAL, Kategori.NORSK, Kategori.ORDLOGIKK, Kategori.MAANEDER, Kategori.KALENDER, Kategori.MUSKLER, Kategori.KOSTHOLD, Kategori.TRAFIKK)) 18 to 20 else 4 to 5
            // Svar på lavere nivåer teller ikke, og det gjør heller ikke nok riktige spredt på for mange svar.
            val annet = Oppgavetype.typer(kategori, Nivaa.EN)[0].id
            val her = Oppgavetype.typer(kategori, nivaa).last().id
            svar(annet, "R".repeat(20)) + svar(her, "R".repeat(riktige - 1) + "H".repeat(blant - riktige + 1)) + svar(annet, "G") + svar(her, "G" + "R".repeat(riktige))
        }
    }

    @Test
    fun `hvert merke kommer akkurat naar kravet er naadd`() {
        for (m in Merke.alle) {
            val nok = akkuratNok(m.id)
            assertFalse(m.id in Historikk(nok.dropLast(1)).faatt(), "$m kom for tidlig")
            assertTrue(m.id in Historikk(nok).faatt(), "$m kom ikke")
            assertEquals(m.maal, Historikk(nok + nok).antall(m.id), "$m teller ikke forbi målet")
        }
    }

    @Test
    fun `framgangen viser hvor langt man er kommet`() {
        assertEquals(37, Historikk(svar("dobling", "R".repeat(30) + "GGG" + "H".repeat(7))).antall("oppgaver50"))
        assertEquals(3, Historikk(svar("dobling", "RRR")).antall("TALLREKKER-TO"))
        assertEquals(0, Historikk(svar("dobling", "RRR")).antall("TALLREKKER-TRE"))
        assertEquals(3, Historikk(svar("dobling", "R") + svar("toRegler", "RR")).antall("TALLREKKER-TO"), "nivå 3 teller også på nivå 2")
        assertEquals(12, Historikk(svar("ogEllerAa", "R".repeat(12))).antall("NORSK-TRE"))
        assertEquals("Klar 18 av 20 på rad uten hjelp.", merke("MAANEDER-TRE").krav)
        assertTrue(Historikk().fremgang().filter { it.hemmelig }.all { it.merke.gruppe == "Hemmelige" })
        assertFalse(Historikk(akkuratNok("sofagris")).fremgang().single { it.merke.id == "sofagris" }.hemmelig, "et merke man har fått, er ikke hemmelig")
        assertEquals(3, Historikk(svar("deling", "G") + svar("potens", "G") + ovelse(Ovelsestype.TAAHEV)).antall("littAvAlt"))
        // Seks riktige i den første runden og fire i den andre er ikke ti i samme runde.
        val toRunder = svar("dobling", "GGGGRRRRRR") + Hendelse.Rundeferdig(dag) + svar("dobling", "RRRRGGGGGG") + Hendelse.Rundeferdig(dag)
        assertEquals(6, Historikk(toRunder).antall("feilfriRunde"))
        // Økta har femten oppgaver, og alle må være riktige. Økter fra før versjon 0.4.0 hadde ti og ingen huskeoppgaver.
        fun okt(svar: String) = svar("huskSum", svar.take(1)) + svar("dobling", svar.drop(1)) + Hendelse.Oktferdig(dag)
        assertEquals(10, Historikk(svar("dobling", "G") + okt("R".repeat(15))).antall("feilfriRunde"))
        assertEquals(9, Historikk(okt("RRRRR" + "R".repeat(9) + "G")).antall("feilfriRunde"))
        assertEquals(9, Historikk(okt("RH" + "R".repeat(13))).antall("feilfriRunde"))
        assertEquals(0, Historikk(okt("G".repeat(15))).antall("feilfriRunde"))
        assertEquals(10, Historikk(svar("dobling", "GGGGG" + "R".repeat(10)) + Hendelse.Oktferdig(dag)).antall("feilfriRunde"))
        assertEquals(5, Historikk(okt("RGGGGG" + "R".repeat(9))).antall("gaIkkeOpp"))
        assertEquals(4, Historikk(svar("dobling", "GGG" + "GGGG" + "R".repeat(6)) + Hendelse.Oktferdig(dag)).antall("gaIkkeOpp"))
        // En runde som ble avbrutt, teller ikke.
        assertEquals(0, Historikk(svar("dobling", "RRRRRRRRR")).antall("feilfriRunde"))
    }

    private fun tilfeldig(random: Random): Hendelse = when (random.nextInt(13)) {
        0 -> ovelse(Ovelsestype.entries.random(random), random.nextBoolean())
        1 -> Hendelse.Sudokulost(dag, Sudokustorrelse.entries.random(random), random.nextInt(5))
        2 -> if (random.nextBoolean()) Hendelse.Oktferdig(dag) else Hendelse.Rundeferdig(dag)
        3 -> Hendelse.NyttNivaa(dag, Kategori.entries.random(random), Nivaa.entries.random(random))
        4 -> Hendelse.PaaArk(dag, Oppgavetype.alle.random(random))
        5 -> Hendelse.Gjort(dag, Paafunn.entries.random(random))
        else -> Hendelse.Svar(dag.plusDays(random.nextLong(40)), Oppgavetype.alle.random(random), Utfall.entries.random(random))
    }

    @Test
    fun `ingen merker gaar bakover, uansett hva som skjer`() {
        for (froe in 1..25) {
            val random = Random(froe)
            var h = Historikk()
            var foer = h.fremgang()
            repeat(300) {
                h += tilfeldig(random)
                val naa = h.fremgang()
                for ((a, b) in foer.zip(naa)) assertTrue(b.antall >= a.antall, "${a.merke}: ${a.antall} ble ${b.antall} etter ${h.hendelser.last()}")
                foer = naa
            }
        }
    }

    @Test
    fun `man faar beskjed om hvert merke en gang, og mister det aldri`() {
        fun nye(foer: Historikk, etter: Historikk) = etter.hendelser.drop(foer.hendelser.size).map { (it as Hendelse.NyttMerke).merke.id }
        // Runden ble avbrutt, så eleven har ikke fått beskjed ennå. Merket er fått likevel.
        val avbrutt = Historikk(svar("dobling", "RRRR"))
        assertEquals(setOf("forsteOppgave", "TALLREKKER-TO"), avbrutt.faatt())
        val meldt = avbrutt.medNyeMerker(dag)
        assertEquals(listOf("forsteOppgave", "TALLREKKER-TO"), nye(avbrutt, meldt))
        assertEquals(meldt, meldt.medNyeMerker(dag))
        val senere = meldt + ovelse(Ovelsestype.KNEBOY) + Hendelse.Sudokulost(dag, Sudokustorrelse.FIRE, 0)
        assertEquals(listOf("sudoku4"), nye(senere, senere.medNyeMerker(dag)))
        // Skulle reglene bli endret i en ny utgave av appen, beholder man det man har fått.
        val bare = Historikk() + Hendelse.NyttMerke(dag, merke("oppgaver1000"))
        assertEquals(1000, bare.antall("oppgaver1000"))
        assertEquals(setOf("oppgaver1000"), bare.faatt())
        // Beskjeden om et merke påvirker ikke nivå og repetisjon.
        assertEquals(avbrutt.medNyeNivaaer(dag).nivaa(Kategori.TALLREKKER), meldt.medNyeNivaaer(dag).nivaa(Kategori.TALLREKKER))
    }

    private fun Historikk.spill(start: Runde, den: LocalDate, time: Int = 15, svar: Runde.() -> Runde): Historikk {
        var h = this
        var runde = start
        while (!runde.ferdig) {
            runde = runde.svar()
            h = h.medSvar(runde, den.atTime(time, 30))
            runde = runde.neste()
        }
        return h.medNyeNivaaer(den).medNyeMerker(den)
    }

    @Test
    fun `alle merkene kan faas ved aa bruke appen, og de er der etter omstart`() {
        var h = Historikk()
        val random = Random(4)
        val dager = List(105) { dag.plusDays(it.toLong()) } + LocalDate.of(2027, 5, 17) + (6L..11).map { LocalDate.of(2027, 1, 20).plusMonths(it - 1) }
        for ((nr, den) in dager.withIndex()) {
            // Den aller første økta går dårlig, og noen økter går med mye hjelp.
            h = h.spill(dagensOkt(h, den, random), den, time = if (nr % 2 == 0) 7 else 11) {
                when (nr) { 0 -> svar(oppgave.kjenteFeil.first().svar); in 20..23 -> visHint().svarRiktigPaaArk(); else -> svarRiktigPaaArk() }
            }
            h += Hendelse.Ovelsesvar(den, h.nesteOvelse().type, Nivaa.EN, gjort = nr !in 60..64)
            if (nr < 3) {
                h += Hendelse.Sudokulost(den, Sudokustorrelse.entries[nr], 0)
                h = h.spill(Runde.ny(Kategori.MATTE, Nivaa.entries[nr], random), den) { svarRiktigPaaArk() }
                for (kategori in Kategori.entries - oktkategorier(medTrafikk = false)) h = h.spill(Runde.ny(kategori, Nivaa.TRE, random), den) { svarRiktigPaaArk() }
            }
        }
        h = h.spill(dagensOkt(h, dager.last(), random), dager.last()) { svarRiktigPaaArk() }
        h = h.medPaafunn(Paafunn.NYSGJERRIG, dager.last()).medNyeMerker(dager.last())
        // «Ola Nordmann» krever alle oppgavene, og prøves i OppgavetellingTest.
        assertEquals(listOf("olaNordmann"), h.fremgang().filter { !it.faatt }.map { it.merke.id })
        assertEquals(Merke.alle.size - 1, h.hendelser.count { it is Hendelse.NyttMerke })
        assertEquals(Paafunn.entries.size, h.hendelser.count { it is Hendelse.Gjort }, "hvert påfunn lagres bare én gang")
        val fil = File.createTempFile("merker", ".txt")
        try {
            Historikkfil(fil).leggTil(h.hendelser)
            assertEquals(h, Historikkfil(fil).les())
            assertEquals(h.fremgang(), Historikkfil(fil).les().fremgang())
        } finally {
            fil.delete()
        }
    }

    // Det som lagres etter hvert svar

    @Test
    fun `klokka og svaret gir merker bare naar det stemmer`() {
        fun paafunn(time: Int, minutt: Int, svar: Runde.() -> Runde = { svar(oppgave.svar) }) =
            Historikk().medSvar(runde("negativeTall").svar(), LocalDateTime.of(2026, 12, 28, time, minutt)).hendelser.filterIsInstance<Hendelse.Gjort>().map { it.paafunn } - Paafunn.SVARET_42
        assertEquals(emptyList(), paafunn(4, 59))
        assertEquals(listOf(Paafunn.MORGENFUGL), paafunn(5, 0))
        assertEquals(listOf(Paafunn.MORGENFUGL), paafunn(7, 59) { svar("999") })
        assertEquals(emptyList(), paafunn(8, 0))
        assertEquals(emptyList(), paafunn(10, 59))
        assertEquals(listOf(Paafunn.MATPAKKE), paafunn(11, 0))
        assertEquals(emptyList(), paafunn(12, 0))

        val seksGangerSju = generateSequence(0) { it + 1 }.map { type("gangetabellen").lager(Random(it)) }.first { it.svar == "42" }
        val start = Runde(Kategori.HODEREGNING, Nivaa.EN, listOf(seksGangerSju))
        assertTrue(Historikk().medSvar(start.svar("42"), dag.atTime(15, 0)).harGjort(Paafunn.SVARET_42))
        assertFalse(Historikk().medSvar(start.svar("41"), dag.atTime(15, 0)).harGjort(Paafunn.SVARET_42), "galt svar teller ikke")
    }

    private fun runde(id: String, antall: Int = 2, kategori: Kategori? = Kategori.MATTE) =
        Runde(kategori, Nivaa.EN, List(antall) { type(id).lager(Random(it)) })

    @Test
    fun `svaret lagres, og den siste oppgaven gjoer runden eller okta ferdig`() {
        val foerste = runde("negativeTall").let { it.svar(it.oppgave.svar) }
        assertEquals(listOf<Hendelse>(Hendelse.Svar(dag, type("negativeTall"), Utfall.RIKTIG, foerste.oppgave.kjennemerke)), foerste.hendelser(dag))
        val andre = foerste.neste().visHint().let { it.svar(it.oppgave.svar) }
        assertEquals(listOf(Hendelse.Svar(dag, type("negativeTall"), Utfall.RIKTIG_MED_HJELP, andre.oppgave.kjennemerke), Hendelse.Rundeferdig(dag)), andre.hendelser(dag))
        val okt = runde("negativeTall", antall = 1, kategori = null).svar("999")
        assertEquals(listOf(Hendelse.Svar(dag, type("negativeTall"), Utfall.GALT, okt.oppgave.kjennemerke), Hendelse.Oktferdig(dag)), okt.hendelser(dag))
    }

    @Test
    fun `utregningen teller bare naar den er riktig og viser mellomregning`() {
        for (id in listOf("plussSkriftlig", "minusSkriftlig", "gangeSkriftlig", "deleSkriftlig")) {
            val start = runde(id)
            val fasit = start.oppgave.svar.filter { it.isDigit() }
            fun Runde.paaArk() = hendelser(dag).any { it == Hendelse.PaaArk(dag, type(id)) }
            assertTrue(start.svarRiktigPaaArk().paaArk(), id)
            assertTrue(start.visHint().svarRiktigPaaArk().paaArk(), "$id med hint")
            val svarrute = start.oppgave.ruteark!!.svarruter.let { if (start.oppgave.ruteark!!.motVenstre) it[it.size - fasit.length] else it[0] }
            val bareSvaret = start.regnRuter { it.skriv(svarrute, fasit) }
            assertEquals(fasit, bareSvaret.utregning!!.svar)
            assertTrue(bareSvaret.svar(fasit).let { it.utfall == listOf(Utfall.RIKTIG) && !it.paaArk() }, "$id med bare svaret")
            // Riktig svar, men en feil på veien dit. I minus er vekslingen en huskelapp som ikke rettes.
            val feilrute = start.regnRuter { it.fyllUt() }.let { r -> (r.utregning as Arkutregning).skrevet.keys.firstOrNull { it !in r.oppgave.ruteark!!.svarruter } } ?: continue
            val medFeil = start.regnRuter { u -> u.fyllUt().let { it.copy(skrevet = it.skrevet + (feilrute to if (it.skrevet[feilrute] == "7") "8" else "7")) } }
            assertTrue(medFeil.utregning!!.feil != null && !medFeil.svar(fasit).paaArk(), "$id med feil")
            assertFalse(start.regnRuter { it.fyllUt() }.svar("1").paaArk(), "$id med galt svar")
        }
        assertFalse(runde("negativeTall").svarRiktigPaaArk().regnetPaaArk)
    }
}
