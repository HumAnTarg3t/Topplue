package no.topplue.oppgaver

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class RundeTest {
    private val start = Runde.hoderegning(Nivaa.EN, Random(1))

    private fun Runde.svarRiktig() = svar(oppgave.svar.norsk())

    @Test
    fun `riktig svar teller, og neste gir en ny oppgave`() {
        val besvart = start.svarRiktig()
        assertEquals(Vurdering.Riktig, besvart.vurdering)
        assertEquals(listOf(Utfall.RIKTIG), besvart.utfall)
        assertEquals(start.oppgave, besvart.oppgave)
        val neste = besvart.neste()
        assertEquals(start.oppgaver[1], neste.oppgave)
        assertEquals(null, neste.vurdering)
    }

    @Test
    fun `hint stopper paa tre, merkes i utfallet og nullstilles`() {
        var runde = start
        repeat(5) { runde = runde.visHint() }
        assertEquals(ANTALL_HINT, runde.antallHint)
        runde = runde.svarRiktig()
        assertEquals(listOf(Utfall.RIKTIG_MED_HINT), runde.utfall)
        assertEquals(0, runde.neste().antallHint)
    }

    @Test
    fun `tomt svar bruker ikke opp oppgaven`() {
        val runde = start.svar("")
        assertEquals(Vurdering.IkkeEtTall, runde.vurdering)
        assertFalse(runde.besvart)
        assertTrue(runde.utfall.isEmpty())
        assertTrue(runde.svarRiktig().besvart)
    }

    @Test
    fun `oppgaven kan bare besvares en gang`() {
        val galt = start.svar("9999")
        assertIs<Vurdering.Galt>(galt.vurdering)
        assertEquals(galt, galt.svarRiktig())
        assertEquals(galt, galt.visHint())
    }

    @Test
    fun `runden er ferdig etter siste oppgave`() {
        var runde = start
        repeat(OPPGAVER_PER_RUNDE) {
            assertFalse(runde.ferdig)
            runde = runde.svarRiktig().neste()
        }
        assertTrue(runde.ferdig)
        assertEquals(OPPGAVER_PER_RUNDE, runde.utfall.size)
    }
}
