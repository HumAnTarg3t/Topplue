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
        assertEquals(Vurdering.Riktig(), oppgave.vurder(oppgave.svar))
        assertEquals(Vurdering.Ufullstendig, oppgave.vurder(""))
        when (val form = oppgave.form) {
            is Svarform.Tall -> {
                val verdi = regnUt(oppgave.svar)
                if (form.ekstratast != Ekstratast.MINUS) assertTrue(verdi > verdi(0), "svaret kan ikke skrives uten minustast")
                if (form.ekstratast != Ekstratast.BROK) assertTrue('/' !in oppgave.svar, "svaret kan ikke skrives uten brøktast")
                if (',' in oppgave.svar) assertEquals(Ekstratast.KOMMA, form.ekstratast)
                assertTrue(oppgave.svar.length <= 8, "svaret er for langt til svarfeltet")
            }
            is Svarform.Valg -> {
                assertEquals(4, form.alternativer.toSet().size, form.alternativer.toString())
                assertTrue(oppgave.svar in form.alternativer)
            }
            Svarform.Ulikhet -> {
                assertTrue(Regex("x [<>] −?\\d+").matches(oppgave.svar), oppgave.svar)
                assertIs<Linjeark>(oppgave.ark)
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
                is Svarform.Tall -> {
                    val resultater = Regex("""= (−?\d+(?:[,/]\d+)?)""").findAll(hint).map { it.groupValues[1] }.toList()
                    assertTrue(oppgave.svar !in resultater, hint)
                }
                is Svarform.Valg -> {
                    // Enkeltbokstaver må stå med stor bokstav for å telle, ellers slår ordet «å» ut.
                    val valg = if (oppgave.svar.length > 1) setOf(RegexOption.IGNORE_CASE) else emptySet()
                    val svaret = Regex("(?<![\\p{L}\\d])${Regex.escape(oppgave.svar)}(?![\\p{L}\\d])", valg)
                    assertTrue(!svaret.containsMatchIn(hint), hint)
                }
                is Svarform.Rekkefolge, Svarform.Ulikhet -> assertTrue(oppgave.svar !in hint, hint)
            }
        }
    }

    @Test
    fun `kjente feil er gale, ulike og har forklaring`() = hverOppgave(*alle) { oppgave ->
        val svar = oppgave.kjenteFeil.map { it.svar }
        val verdier = if (oppgave.form is Svarform.Tall) svar.map { regnUt(it) } else svar
        assertEquals(svar.size, verdier.toSet().size)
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
        // I likninger er svaret x, så hver linje skal stemme når vi setter det inn.
        val x = if (oppgave.form is Svarform.Tall) regnUt(oppgave.svar) else null
        for (linje in oppgave.linjer()) if ("=" in linje.regning) {
            val sider = linje.regning.split(" = ")
            assertEquals(2, sider.size, linje.regning)
            assertEquals(regnUt(sider[0], x), regnUt(sider[1], x), linje.regning)
        }
        oppgave.tekster().forEach(::sjekkLikheter)
    }

    @Test
    fun `tekstene bruker norske tegn`() = hverOppgave(*alle) { oppgave ->
        oppgave.tekster().forEach(::sjekkTegn)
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
        for (kategori in listOf(Kategori.MATTE, Kategori.MAANEDER, Kategori.ALFABET)) for (nivaa in Nivaa.entries) {
            val plasser = (0 until 500).flatMap { Runde.ny(kategori, nivaa, Random(it)).oppgaver }
                .mapNotNull { o -> (o.form as? Svarform.Valg)?.alternativer?.indexOf(o.svar) }
            if (plasser.isEmpty()) continue
            for (plass in 0..3) {
                val andel = plasser.count { it == plass } / plasser.size.toDouble()
                assertTrue(andel in 0.17..0.33, "$kategori $nivaa plass $plass: $andel")
            }
        }
    }
}
