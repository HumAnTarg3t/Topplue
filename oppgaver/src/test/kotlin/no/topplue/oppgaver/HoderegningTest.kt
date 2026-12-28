package no.topplue.oppgaver

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class HoderegningTest {
    private val antallPerNivaa = 10_000

    private fun hverOppgave(sjekk: (Oppgave) -> Unit) {
        for (nivaa in Nivaa.entries) {
            val lagere = Hoderegning.typer(nivaa)
            val random = Random(nivaa.nummer)
            repeat(antallPerNivaa) { nr ->
                val oppgave = lagere[nr % lagere.size](random)
                try {
                    sjekk(oppgave)
                } catch (e: Throwable) {
                    throw AssertionError("${oppgave.type}: ${oppgave.sporsmal} = ${oppgave.svar.norsk()}: ${e.message}", e)
                }
            }
        }
    }

    private fun Oppgave.losninger() = listOf(losning) + andreMaater

    private fun Oppgave.tekster() = buildList {
        add(sporsmal)
        for (l in losninger()) {
            add(l.navn); add(l.hint1); add(l.hint2)
            l.linjer.forEach { add(it.regning); it.forklaring?.let(::add) }
        }
        add(sjekk.regning); sjekk.forklaring?.let(::add)
        kjenteFeil.forEach { add(it.forklaring) }
    }

    @Test
    fun `svaret stemmer med en uavhengig utregning`() = hverOppgave {
        assertEquals(0, regnUt(it.sporsmal).compareTo(it.svar))
        assertTrue(it.svar.signum() > 0)
    }

    @Test
    fun `hver linje er en sann likhet, og siste linje gir svaret`() = hverOppgave { oppgave ->
        for (losning in oppgave.losninger()) {
            for (linje in losning.linjer) {
                val sider = linje.regning.split(" = ")
                assertEquals(2, sider.size, linje.regning)
                assertEquals(0, regnUt(sider[0]).compareTo(regnUt(sider[1])), linje.regning)
            }
            assertEquals(oppgave.svar.norsk(), losning.linjer.last().regning.substringAfter(" = "), losning.navn)
        }
        val (venstre, hoyre) = oppgave.sjekk.regning.split(" = ")
        assertEquals(0, regnUt(venstre).compareTo(regnUt(hoyre)), oppgave.sjekk.regning)
    }

    @Test
    fun `hint 1 er et sporsmaal, og hint 1 og 2 roper ikke svaret`() = hverOppgave { oppgave ->
        for (losning in oppgave.losninger()) {
            assertTrue(losning.hint1.endsWith("?"), losning.hint1)
            assertTrue(losning.hint2.isNotBlank())
            for (hint in listOf(losning.hint1, losning.hint2)) {
                val resultater = Regex("""= (\d+(,\d+)?)""").findAll(hint).map { it.groupValues[1] }.toList()
                assertTrue(oppgave.svar.norsk() !in resultater, hint)
            }
        }
    }

    @Test
    fun `kjente feil er gale, ulike og har forklaring`() = hverOppgave { oppgave ->
        val svar = oppgave.kjenteFeil.map { it.svar.stripTrailingZeros() }
        assertEquals(svar.size, svar.toSet().size)
        assertTrue(oppgave.kjenteFeil.isNotEmpty(), "ingen kjente feil")
        for (feil in oppgave.kjenteFeil) {
            assertNotEquals(0, feil.svar.compareTo(oppgave.svar))
            assertTrue(feil.forklaring.isNotBlank())
        }
    }

    @Test
    fun `regnestykker inne i forklaringer og hint stemmer`() = hverOppgave { oppgave ->
        val tall = """\d+(?:,\d+)?"""
        val likhet = Regex("""$tall(?: [+−·:] $tall)+ = $tall(?: [+−·:] $tall)*""")
        for (tekst in oppgave.tekster()) for (treff in likhet.findAll(tekst)) {
            val (venstre, hoyre) = treff.value.split(" = ")
            assertEquals(0, regnUt(venstre).compareTo(regnUt(hoyre)), treff.value)
        }
    }

    @Test
    fun `tekstene bruker norske tegn`() = hverOppgave { oppgave ->
        for (tekst in oppgave.tekster()) {
            assertTrue(tekst.none { it in "×÷*/" }, tekst)
            assertTrue(!Regex("""\d\.\d""").containsMatchIn(tekst), "desimalpunktum: $tekst")
            assertTrue(!Regex("""\d%""").containsMatchIn(tekst), "prosent uten mellomrom: $tekst")
            assertTrue(!Regex(""" - |-\d""").containsMatchIn(tekst), "bindestrek som minus: $tekst")
            assertTrue("  " !in tekst, "dobbelt mellomrom: $tekst")
        }
    }

    @Test
    fun `en runde har ti ulike oppgaver og alle typene paa nivaaet`() {
        for (nivaa in Nivaa.entries) repeat(200) { fro ->
            val runde = Hoderegning.lagRunde(nivaa, OPPGAVER_PER_RUNDE, Random(fro))
            assertEquals(OPPGAVER_PER_RUNDE, runde.map { it.sporsmal }.toSet().size)
            assertEquals(Hoderegning.typer(nivaa).size, runde.map { it.type }.toSet().size)
        }
    }

    // Typiske feil, med forklaringen eleven skal få.

    private fun finn(nivaa: Nivaa, sporsmal: String): Oppgave {
        val random = Random(1)
        return assertNotNull(
            generateSequence { Hoderegning.typer(nivaa).random(random)(random) }.take(500_000).firstOrNull { it.sporsmal == sporsmal },
            "Fant ikke $sporsmal",
        )
    }

    private fun forklaring(nivaa: Nivaa, sporsmal: String, svar: String): String =
        assertNotNull(assertIs<Vurdering.Galt>(finn(nivaa, sporsmal).vurder(svar)).forklaring, "$sporsmal = $svar")

    @Test
    fun `kjenner igjen typiske feil`() {
        assertContains(forklaring(Nivaa.EN, "46 + 29", "76"), "glemte å trekke fra 1")
        assertContains(forklaring(Nivaa.EN, "47 + 25", "62"), "mistet en tier")
        assertContains(forklaring(Nivaa.EN, "73 − 45", "32"), "5 − 3")
        assertContains(forklaring(Nivaa.EN, "7 · 8", "48"), "mangler det én åtter")
        assertContains(forklaring(Nivaa.TO, "6 · 39", "239"), "6 · 1 = 6")
        assertContains(forklaring(Nivaa.TO, "96 : 6", "15"), "Det mangler 6")
        assertContains(forklaring(Nivaa.TRE, "3,8 + 2,5", "5,13"), "13 tideler er det samme som 1 hel og 3 tideler")
        assertContains(forklaring(Nivaa.TRE, "17 · 98", "1698"), "17 · 2 = 34")
        assertContains(forklaring(Nivaa.TRE, "0,25 · 36", "18"), "halvparten")
    }

    @Test
    fun `gjetter ikke paa ukjente feil`() {
        assertEquals(Vurdering.Galt(null), finn(Nivaa.EN, "46 + 29").vurder("12"))
    }

    @Test
    fun `velger strategien fra metodeguiden`() {
        assertEquals("Rund av og juster", finn(Nivaa.EN, "46 + 29").losning.navn)
        assertEquals("Fyll opp til en hel tier", finn(Nivaa.EN, "47 + 8").losning.navn)
        assertEquals("Tell oppover på tallinja", finn(Nivaa.TO, "403 − 296").losning.navn)
        assertEquals("Endre begge tallene likt", finn(Nivaa.EN, "73 − 28").losning.navn)
        assertEquals("Gå via et rundt tall", finn(Nivaa.TO, "5 · 39").losning.navn)
        assertEquals("Halver to ganger", finn(Nivaa.TO, "92 : 4").losning.navn)
    }
}
