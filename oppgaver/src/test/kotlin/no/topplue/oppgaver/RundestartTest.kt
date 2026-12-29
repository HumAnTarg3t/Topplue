package no.topplue.oppgaver

import java.time.LocalDateTime
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Android kan lukke appen når som helst. Da skal eleven komme tilbake til den samme oppgaven, med alt som var skrevet. */
class RundestartTest {
    private val naa = LocalDateTime.of(2026, 12, 29, 21, 30)

    /** Spiller som [RundeViewModel] gjør, og «lukker appen» etter hver handling. */
    private inner class Spill(kategori: Kategori?, nivaa: Nivaa?, medTrafikk: Boolean, val random: Random, var historikk: Historikk) {
        val start = Rundestart(naa, random.nextLong(), kategori, nivaa, medTrafikk, historikk.hendelser.size)
        var runde = start.lag(historikk)
        var inndata = ""
        val lagretStart = start.tilTekst(runde)

        fun fortsett(tid: LocalDateTime = naa) = Rundestart.fortsett(lagretStart, runde.tilTekst(inndata), historikk, tid)

        fun kontroller(pause: Boolean = false) {
            val igjen = assertNotNull(fortsett(), "${runde.oppgave.sporsmal} «$inndata»")
            assertEquals(start, igjen.start)
            assertEquals(runde.oppgaver.map { it.noekkel to it.form }, igjen.runde.oppgaver.map { it.noekkel to it.form })
            assertEquals(runde.utfall, igjen.runde.utfall)
            assertEquals(runde.antallHint, igjen.runde.antallHint)
            assertEquals(runde.vurdering, igjen.runde.vurdering, runde.oppgave.sporsmal)
            assertEquals(runde.utregning?.tilTekst(), igjen.runde.utregning?.tilTekst())
            assertEquals(runde.utregning?.svar, igjen.runde.utregning?.svar)
            assertEquals(inndata, igjen.inndata)
            assertEquals(pause, igjen.pause)
        }

        fun svar(tekst: String) {
            inndata = tekst
            runde = runde.svar(tekst)
            // Appen kan bli lukket rett før svaret er lagret i historikken. Da får man svare på nytt.
            assertEquals(runde.utfall.size - 1, assertNotNull(fortsett()).runde.utfall.size)
            historikk = historikk.medSvar(runde, naa)
        }

        fun spillOppgaven() {
            if (runde.oppgave.ark == null) {
                repeat(random.nextInt(ANTALL_HINT + 1)) { runde = runde.visHint(); kontroller() }
                inndata = runde.oppgave.svar.dropLast(1)
                kontroller()
            } else {
                repeat(random.nextInt(12)) {
                    runde = runde.regn { it.trykkPaaMaafaa() }
                    inndata = runde.utregning!!.svar
                    kontroller()
                }
            }
            svar(if (random.nextBoolean()) runde.oppgave.svar else runde.oppgave.kjenteFeil.randomOrNull(random)?.svar ?: "feil")
            kontroller()
        }

        private fun Utregning.trykkPaaMaafaa(): Utregning = when (random.nextInt(8)) {
            0 -> slett()
            1 -> visHint()
            2 -> if (this is Arkutregning) trykk((ark.navn.keys + ark.strykbare.keys).random(random)) else (this as Linjeutregning).nyLinje()
            3 -> if (this is Linjeutregning) velg(linjer.indices.random(random)) else this
            else -> tast((if (this is Arkutregning) "0123456789" else "0123456789x=+$MINUS/,·<").random(random))
        }
    }

    @Test
    fun `runden fortsetter der man slapp, uansett naar appen blir lukket`() {
        val random = Random(1)
        val gammel = Spill(Kategori.MATTE, Nivaa.EN, false, random, Historikk()).apply { while (!runde.ferdig) { spillOppgaven(); runde = runde.neste() } }.historikk
        val valg = Kategori.entries.filterNot { it.bareIOkta }.flatMap { k -> Nivaa.entries.map { k to it } } + List(8) { null to null }
        for ((nr, v) in valg.withIndex()) {
            val spill = Spill(v.first, v.second, medTrafikk = nr % 2 == 0, random, gammel)
            while (true) {
                val pause = v.first == null && spill.runde.utfall.size == PAUSE_ETTER
                spill.kontroller(pause)
                if (pause) spill.historikk += Hendelse.Ovelsesvar(naa.toLocalDate(), Ovelsestype.KNEBOY, Nivaa.EN, false)
                spill.spillOppgaven()
                spill.runde = spill.runde.neste()
                spill.inndata = ""
                if (spill.runde.ferdig) break
            }
            assertNull(spill.fortsett(), "Er alt besvart, er det ingenting å fortsette på.")
        }
    }

    @Test
    fun `pausen kommer ikke tilbake naar den er besvart`() {
        val spill = Spill(null, null, false, Random(2), Historikk())
        repeat(PAUSE_ETTER) {
            spill.spillOppgaven()
            assertEquals(false, spill.fortsett()!!.pause, "Forklaringen skal vises før pausen.")
            spill.runde = spill.runde.neste()
            spill.inndata = ""
        }
        assertEquals(true, spill.fortsett()!!.pause)
        spill.historikk += Hendelse.Ovelsesvar(naa.toLocalDate(), Ovelsestype.KNEBOY, Nivaa.EN, true)
        assertEquals(false, spill.fortsett()!!.pause)
    }

    @Test
    fun `gamle og skadde runder blir borte uten bråk`() {
        val spill = Spill(Kategori.HODEREGNING, Nivaa.TO, false, Random(3), Historikk())
        spill.spillOppgaven()
        assertNotNull(spill.fortsett(naa.plusHours(11)))
        assertNull(spill.fortsett(naa.plusHours(12)))
        assertNull(spill.fortsett(naa.minusDays(1)), "Klokka på telefonen er stilt tilbake.")
        val oppgave = spill.runde.tilTekst(spill.inndata)
        fun les(start: String, tekst: String = oppgave, h: Historikk = spill.historikk) = Rundestart.fortsett(start, tekst, h, naa)
        for (start in listOf("", "tull", spill.lagretStart.dropLast(3), spill.lagretStart.replace("HODEREGNING", "ANAGRAM"), spill.lagretStart.replace("TO", "EN"))) assertNull(les(start), start)
        assertNull(les(spill.lagretStart, h = Historikk(listOf(Hendelse.Svar(naa.toLocalDate(), Oppgavetype.med("potens")!!, Utfall.GALT, "abc")))), "Svaret hører ikke til runden.")
        // Er bare oppgaven skadet, fortsetter runden på den neste.
        for (tekst in listOf("", "tull", "7\n0\n\n", oppgave.replace("0\n", "x\n"))) {
            val igjen = assertNotNull(les(spill.lagretStart, tekst), tekst)
            assertTrue(igjen.runde.vurdering == null && igjen.runde.utfall.size == 1 && igjen.inndata == "")
        }
    }

    @Test
    fun `ovelsene fortsetter der man slapp`() {
        var h = Historikk(listOf(Hendelse.Ovelsesvar(naa.toLocalDate(), Ovelsestype.UTFALL, Nivaa.EN, true)))
        val start = Nivaa.TO.ovelsesstart(h, naa)
        assertEquals(Bevegelsesrunde(Nivaa.TO), fortsettBevegelse(start, h, naa))
        for ((nr, type) in Ovelsestype.entries.withIndex()) {
            h += Hendelse.Ovelsesvar(naa.toLocalDate(), type, Nivaa.TO, gjort = nr != 1)
            val igjen = fortsettBevegelse(start, h, naa.plusHours(1))
            if (nr == Ovelsestype.entries.lastIndex) assertNull(igjen) else assertEquals(nr + 2 to nr + (if (nr < 1) 1 else 0), igjen!!.nummer to igjen.gjorte.size)
        }
        assertNull(fortsettBevegelse(start, Historikk(h.hendelser.take(1)), naa.plusDays(1)))
        assertNull(fortsettBevegelse("tull", h, naa))
    }
}
