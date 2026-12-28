package no.topplue.oppgaver

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class RundeTest {
    private val start = Runde.ny(Kategori.HODEREGNING, Nivaa.EN, Random(1))

    private fun Runde.svarRiktig() = svar(oppgave.svar)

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
        assertEquals(Vurdering.Ufullstendig, runde.vurdering)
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
    fun `alle kategorier og nivaaer kan spilles til slutten`() {
        for (kategori in Kategori.entries) for (nivaa in Nivaa.entries) {
            var runde = Runde.ny(kategori, nivaa, Random(2))
            repeat(OPPGAVER_PER_RUNDE) {
                assertFalse(runde.ferdig)
                runde = runde.svarRiktig().neste()
            }
            assertTrue(runde.ferdig)
            assertEquals(List(OPPGAVER_PER_RUNDE) { Utfall.RIKTIG }, runde.utfall)
        }
    }

    @Test
    fun `oppgaven kan vises med svaret`() {
        assertEquals("46 + 29 = 75", finn(Kategori.HODEREGNING, Nivaa.EN) { it.sporsmal == "46 + 29" }.medSvar().regning)
        assertEquals("1, 4, 9, 16, 25", finn(Kategori.TALLREKKER, Nivaa.TRE) { it.sporsmal == "1, 4, 9, 16, ?" }.medSvar().regning)
        assertEquals(
            Linje("april", "Hvilken måned kommer rett etter mars?"),
            finn(Kategori.MAANEDER, Nivaa.EN) { it.sporsmal == "Hvilken måned kommer rett etter mars?" }.medSvar(),
        )
    }
}
