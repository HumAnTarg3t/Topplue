package no.topplue.oppgaver

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class TallrekkerTest {
    /**
     * Prøver flere vanlige regler på rekka uten å vite hvilken generatoren brukte. Gir reglene ulike
     * svar, er oppgaven tvetydig.
     */
    private fun muligeSvar(t: List<Int>): Set<Int> = buildSet {
        val hopp = t.zipWithNext { a, b -> b - a }
        if (hopp.toSet().size == 1) add(t.last() + hopp.last())
        val vekst = hopp.zipWithNext { a, b -> b - a }
        if (vekst.toSet().size == 1) add(t.last() + hopp.last() + vekst.last())
        faktor(t.zipWithNext())?.let { add(t.last() * it) }
        faktor(hopp.zipWithNext())?.let { add(t.last() + hopp.last() * it) }
        if ((2 until t.size).all { t[it] == t[it - 1] + t[it - 2] }) add(t.last() + t[t.size - 2])
        if (t.size >= 5) {
            val foerste = listOf(t[0] to t[1], t[2] to t[3])
            val andre = listOf(t[1] to t[2], t[3] to t[4])
            val andrePasser = andre.map { (a, b) -> b - a }.toSet().size == 1 || faktor(andre) != null
            if (andrePasser) {
                foerste.map { (a, b) -> b - a }.toSet().singleOrNull()?.let { add(t[4] + it) }
                faktor(foerste)?.let { add(t[4] * it) }
            }
        }
    }

    private fun faktor(par: List<Pair<Int, Int>>): Int? =
        if (par.all { (a, b) -> a != 0 && b % a == 0 }) par.map { (a, b) -> b / a }.toSet().singleOrNull() else null

    @Test
    fun `hver rekke har bare ett rimelig svar`() = hverOppgave(Kategori.TALLREKKER) { oppgave ->
        val tall = oppgave.sporsmal.removeSuffix(", ?").split(", ").map(String::toInt)
        assertEquals(setOf(oppgave.svar.toInt()), muligeSvar(tall))
    }

    @Test
    fun `kontrollen finner tvetydige rekker`() {
        assertEquals(setOf(12, 13), muligeSvar(listOf(2, 3, 5, 8)))
    }

    @Test
    fun `losningen ender med svaret, og regelen stemmer for alle tallene`() = hverOppgave(Kategori.TALLREKKER) { oppgave ->
        assertEquals(oppgave.svar, oppgave.losning.linjer.last().regning.substringAfter(" = "))
        val regel = Regex("""tall nummer n er (.+?)\.""").find(oppgave.sjekk!!.forklaring!!)?.groupValues?.get(1)
        if (oppgave.type.startsWith("fastHopp")) {
            val tall = oppgave.sporsmal.removeSuffix("?").split(", ").filter { it.isNotEmpty() } + oppgave.svar
            tall.forEachIndexed { i, t -> assertEquals(t, regnUt(regel!!.replace("n", "${i + 1}")).t.toString()) }
        }
    }

    @Test
    fun `kjenner igjen typiske feil`() {
        val voksende = finn(Kategori.TALLREKKER, Nivaa.TO) { it.sporsmal == "1, 2, 4, 7, ?" }
        assertEquals("11", voksende.svar)
        assertContains(voksende.forklaringPaa("10"), "samme hopp som sist")
        assertContains(voksende.forklaringPaa("4"), "legge det til 7")
        val kvadrat = finn(Kategori.TALLREKKER, Nivaa.TRE) { it.sporsmal == "1, 4, 9, 16, ?" }
        assertContains(kvadrat.forklaringPaa("23"), "øker med 2")
        assertContains(kvadrat.forklaringPaa("36"), "hoppet over 5 · 5")
    }
}
