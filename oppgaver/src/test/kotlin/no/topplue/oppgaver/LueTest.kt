package no.topplue.oppgaver

import java.time.LocalDateTime
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LueTest {
    private val naa = LocalDateTime.of(2026, 12, 29, 14, 0)
    private val dag = naa.toLocalDate()

    @Test
    fun `oppgaven er paa nivaaet eleven har i kategorien, og alle typene paa nivaaet kan komme`() {
        for (froe in 1..4) for (medTrafikk in listOf(false, true)) {
            val random = Random(froe)
            val h = Kategori.entries.fold(Historikk()) { h, k -> h.medValgtNivaa(k, Nivaa.entries.random(random), dag) }
            val typer = List(1500) {
                val runde = lueoppgave(h, medTrafikk, random)
                val type = runde.oppgaver.single().oppgavetype
                assertEquals(h.nivaa(type.kategori), type.nivaa)
                assertEquals(type.kategori to type.nivaa, runde.kategori to runde.nivaa)
                type
            }.toSet()
            assertEquals((oktfordeling(medTrafikk).keys - Kategori.HUKOMMELSE).flatMap { Oppgavetype.typer(it, h.nivaa(it)) }.toSet(), typer)
            assertEquals(medTrafikk, typer.any { it.kategori == Kategori.TRAFIKK })
        }
        assertTrue(List(200) { lueoppgave(Historikk(), false, Random(it)) }.all { it.nivaa == Nivaa.EN }, "Alle begynner på nivå 1.")
    }

    @Test
    fun `svaret teller, men oppgaven er verken en runde eller dagens okt`() {
        for (froe in 1..300) {
            val runde = lueoppgave(Historikk(), true, Random(froe)).let { if (froe % 3 == 0) it.visHint() else it }
            val besvart = runde.svar(if (froe % 2 == 0) runde.oppgave.svar else runde.oppgave.kjenteFeil.firstOrNull()?.svar ?: continue)
            val h = Historikk().medSvar(besvart, naa)
            val svar = h.hendelser.filter { it !is Hendelse.Gjort }.single() as Hendelse.Svar
            assertEquals(besvart.utfall.single() to runde.oppgave.kjennemerke, svar.utfall to svar.oppgave)
            assertFalse(h.oktFerdig(dag))
            assertTrue(besvart.neste().ferdig)
        }
    }

    @Test
    fun `oppgaver eleven ikke har lost, kommer foerst`() {
        // Alle månedsoppgavene på nivå 1 er løst, unntatt én. Den skal komme når typen blir trukket.
        val type = Oppgavetype.typer(Kategori.MAANEDER, Nivaa.EN).first()
        val alle = List(4000) { type.lager(Random(it)).kjennemerke }.distinct()
        val h = Historikk(alle.drop(1).map { Hendelse.Svar(dag, type, Utfall.RIKTIG, it) })
        val trukket = List(400) { lueoppgave(h, false, Random(it)).oppgaver.single() }.filter { it.oppgavetype == type }
        assertTrue(trukket.size > 10)
        assertEquals(setOf(alle.first()), trukket.map { it.kjennemerke }.toSet())
    }
}
