package no.topplue.oppgaver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ToneTest {
    private val runde = Runde(Kategori.MATTE, Nivaa.EN, emptyList())

    private fun slutt(riktige: Int, antallSvar: Int) = runde.copy(utfall = List(10) { if (it < riktige) Utfall.RIKTIG else Utfall.GALT }).sluttkommentar(antallSvar)

    @Test
    fun `appen er serioes foerst, og loesner etter hvert`() {
        for (utfall in Utfall.entries) {
            assertTrue((0..9).all { kommentar(utfall, it) == null })
            val foerst = (10..99).mapNotNull { kommentar(utfall, it) }
            val senere = (100..999).mapNotNull { kommentar(utfall, it) }
            assertEquals(18, foerst.size, "hvert femte svar")
            assertEquals(300, senere.size, "hvert tredje svar")
            assertTrue(senere.toSet().size > foerst.toSet().size && senere.toSet().containsAll(foerst.toSet()))
            // Den samme skal ikke komme to ganger på rad.
            assertTrue((foerst + senere).zipWithNext().none { (a, b) -> a == b })
        }
        assertTrue((0..9).all { hintinnledning(it) == null })
        assertNull(hintinnledning(13))
        assertEquals(4, (10..60).mapNotNull(::hintinnledning).toSet().size)
    }

    @Test
    fun `replikkene er korte, og peker ikke paa den som svarte`() {
        val kommentarer = Utfall.entries.flatMap { u -> (0..999).mapNotNull { kommentar(u, it) } }.toSet()
        val sluttkommentarer = (0..10).flatMap { riktige -> (0..100).map { slutt(riktige, it) } }.toSet()
        assertEquals(8, sluttkommentarer.size)
        val nivaakommentarer = listOf(true, false).map { opp -> (0..100).map { nivaakommentar(opp, it) }.toSet() }
        assertEquals(listOf(4, 4), nivaakommentarer.map { it.size })
        for (tekst in kommentarer + sluttkommentarer + nivaakommentarer.flatten()) {
            sjekkTegn(tekst)
            assertTrue(tekst.endsWith(".") && tekst.first().isUpperCase() && tekst.length <= 85, tekst)
        }
        for (tekst in (0..100).mapNotNull(::hintinnledning).toSet()) assertTrue(tekst.endsWith(":") && tekst.length <= 40, tekst)
        // Når svaret er galt, skal ingen føle seg dum.
        val galt = (0..999).mapNotNull { kommentar(Utfall.GALT, it) }.toSet() + (0..3).flatMap { r -> (0..100).map { slutt(r, it) } } + nivaakommentarer[1]
        for (tekst in galt) assertTrue(listOf("dum", "lett", "burde", "enkel", "feilen din", "du kan ikke").none { it in tekst.lowercase() }, tekst)
    }

    @Test
    fun `sluttkommentaren passer til resultatet`() {
        assertTrue("Alt riktig" in slutt(10, 0) || "Ingen feil" in slutt(10, 0))
        assertTrue(slutt(9, 0) == slutt(7, 0) && slutt(6, 0) == slutt(4, 0) && slutt(3, 0) == slutt(0, 0))
        assertEquals(4, listOf(10, 9, 6, 3).map { slutt(it, 10) }.toSet().size)
    }
}
