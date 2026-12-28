package no.topplue.oppgaver

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Krav som gjelder alle oppgaver, uansett kategori. */
class AlleOppgaverTest {
    private val alle = Kategori.entries.toTypedArray()

    @Test
    fun `riktig svar godtas, og formen passer`() = hverOppgave(*alle) { oppgave ->
        assertEquals(Vurdering.Riktig, oppgave.vurder(oppgave.svar))
        assertEquals(Vurdering.Ufullstendig, oppgave.vurder(""))
        when (val form = oppgave.form) {
            Svarform.Tall -> assertTrue(lesTall(oppgave.svar)!!.signum() > 0)
            is Svarform.Valg -> {
                assertEquals(4, form.alternativer.toSet().size, form.alternativer.toString())
                assertTrue(oppgave.svar in form.alternativer)
            }
            is Svarform.Rekkefolge -> {
                assertEquals(form.ord.size, form.ord.toSet().size)
                assertEquals(form.ord.sorted(), oppgave.svar.split(SKILLETEGN).sorted())
                assertNotEquals(oppgave.svar, form.ord.joinToString(SKILLETEGN), "ordene står allerede riktig")
                assertEquals(Vurdering.Ufullstendig, oppgave.vurder(form.ord.first()))
            }
        }
    }

    @Test
    fun `hint 1 er et sporsmaal, og hint 1 og 2 roper ikke svaret`() = hverOppgave(*alle) { oppgave ->
        for (losning in oppgave.losninger()) {
            assertTrue(losning.hint1.endsWith("?"), losning.hint1)
            assertTrue(losning.hint2.isNotBlank())
            for (hint in listOf(losning.hint1, losning.hint2)) when (oppgave.form) {
                Svarform.Tall -> {
                    val resultater = Regex("""= (\d+(,\d+)?)""").findAll(hint).map { it.groupValues[1] }.toList()
                    assertTrue(oppgave.svar !in resultater, hint)
                }
                is Svarform.Valg -> assertTrue(hint.split(Regex("""[^\p{L}]+""")).none { it.equals(oppgave.svar) || (oppgave.svar.length > 1 && it.equals(oppgave.svar, ignoreCase = true)) }, hint)
                is Svarform.Rekkefolge -> assertTrue(oppgave.svar !in hint, hint)
            }
        }
    }

    @Test
    fun `kjente feil er gale, ulike og har forklaring`() = hverOppgave(*alle) { oppgave ->
        val svar = oppgave.kjenteFeil.map { it.svar }
        assertEquals(svar.size, svar.toSet().size)
        assertTrue(svar.isNotEmpty(), "ingen kjente feil")
        for (feil in oppgave.kjenteFeil) {
            assertNotEquals(oppgave.svar, feil.svar)
            assertEquals(feil.forklaring, assertIs<Vurdering.Galt>(oppgave.vurder(feil.svar)).forklaring)
            assertTrue(feil.forklaring.isNotBlank())
        }
        // Når svaret velges fra en liste, skal hvert galt valg ha en forklaring.
        (oppgave.form as? Svarform.Valg)?.let { assertEquals((it.alternativer - oppgave.svar).toSet(), svar.toSet()) }
    }

    @Test
    fun `alle likheter i losninger, hint og forklaringer stemmer`() = hverOppgave(*alle) { oppgave ->
        for (linje in oppgave.linjer()) if ("=" in linje.regning) {
            val sider = linje.regning.split(" = ")
            assertEquals(2, sider.size, linje.regning)
            assertEquals(0, regnUt(sider[0]).compareTo(regnUt(sider[1])), linje.regning)
        }
        for (tekst in oppgave.tekster()) for (treff in likhet.findAll(tekst)) {
            val (venstre, hoyre) = treff.value.split(" = ")
            assertEquals(0, regnUt(venstre).compareTo(regnUt(hoyre)), treff.value)
        }
    }

    private val likhet = """\d+(?:,\d+)?""".let { tall -> Regex("""$tall(?: [+−·:] $tall)+ = $tall(?: [+−·:] $tall)*""") }

    private val feilTegn = Regex("""[×÷*/]|\d\.\d|\d%| - |-\d| {2}|null""")

    @Test
    fun `tekstene bruker norske tegn`() = hverOppgave(*alle) { oppgave ->
        for (tekst in oppgave.tekster()) assertTrue(!feilTegn.containsMatchIn(tekst), tekst)
    }

    @Test
    fun `en runde har ti ulike oppgaver og alle typene paa nivaaet`() {
        for (kategori in Kategori.entries) for (nivaa in Nivaa.entries) repeat(200) { fro ->
            val runde = Runde.ny(kategori, nivaa, Random(fro)).oppgaver
            assertEquals(OPPGAVER_PER_RUNDE, runde.map { it.noekkel }.toSet().size)
            assertEquals(kategori.lagere(nivaa).size, runde.map { it.type }.toSet().size)
            assertTrue(runde.all { it.nivaa == nivaa })
        }
    }

    @Test
    fun `plassen i lista roper ikke hvilket valg som er riktig`() {
        for (kategori in listOf(Kategori.MAANEDER, Kategori.ALFABET)) for (nivaa in Nivaa.entries) {
            val plasser = (0 until 500).flatMap { Runde.ny(kategori, nivaa, Random(it)).oppgaver }
                .mapNotNull { o -> (o.form as? Svarform.Valg)?.alternativer?.indexOf(o.svar) }
            for (plass in 0..3) {
                val andel = plasser.count { it == plass } / plasser.size.toDouble()
                assertTrue(andel in 0.2..0.3, "$kategori $nivaa plass $plass: $andel")
            }
        }
    }
}
