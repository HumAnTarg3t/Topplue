package no.topplue.oppgaver

import java.time.LocalDate
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HukommelseTest {
    private val dag = LocalDate.of(2026, 12, 29)

    private fun okt(froe: Int, nivaa: (Kategori, Random) -> Nivaa = { _, r -> Nivaa.entries.random(r) }): Runde {
        val random = Random(froe)
        val h = Kategori.entries.fold(Historikk()) { h, k -> h.medValgtNivaa(k, nivaa(k, random), dag) }
        return dagensOkt(h, dag, random, medTrafikk = froe % 2 == 0)
    }

    private fun Oppgave.erHusk() = oppgavetype.kategori == Kategori.HUKOMMELSE

    /** Regner ut svaret av det som står i oppgaven og tallene fra økta, uten å bruke noe av det appen regnet ut selv. */
    private fun fasit(sporsmal: String, tall: List<Int>): Int {
        fun les(moenster: String) = Regex(moenster).matchEntire(sporsmal)?.groupValues?.drop(1)
        les("""Legg til (\d+)\. Hva får du\?""")?.let { return tall.single() + it[0].toInt() }
        les("""Trekk fra (\d+)\. Hva får du\?""")?.let { return tall.single() - it[0].toInt() }
        les("""Hva er det dobbelte av tallet\?""")?.let { return tall.single() + tall.single() }
        les("""Hvor mye må du legge til for å få (\d+)\?""")?.let {
            val hundre = it[0].toInt()
            assertTrue(hundre % 100 == 0 && hundre - tall.single() in 1..99, "$hundre er ikke neste hundre etter $tall")
            return hundre - tall.single()
        }
        les("""Legg sammen de to tallene\. Hva får du\?""")?.let { return tall.also { t -> assertEquals(2, t.size) }.sum() }
        les("""Gang tallet med (\d), og (legg så til|trekk så fra) (\d)\. Hva får du\?""")?.let { (ganger, hva, b) ->
            return tall.single() * ganger.toInt() + if (hva == "legg så til") b.toInt() else -b.toInt()
        }
        error("Ukjent spørsmål: $sporsmal")
    }

    @Test
    fun `huskeoppgavene i okta bruker svaret paa en oppgave som kom minst fire plasser foer`() {
        val typer = mutableMapOf<String, Int>()
        var lette = 0
        var antall = 0
        for (froe in 1..6000) {
            val oppgaver = okt(froe).oppgaver
            val plasser = oppgaver.indices.filter { oppgaver[it].erHusk() }
            assertEquals(2, plasser.size)
            assertTrue(plasser[1] - plasser[0] > 1, "to huskeoppgaver rett etter hverandre")
            for (plass in plasser) {
                val o = oppgaver[plass]
                assertEquals(o.husker.sorted().distinct(), o.husker)
                assertTrue(o.husker.all { it >= 1 && plass + 1 - it > MINST_IMELLOM }, "oppgave ${plass + 1} trenger ${o.husker}")
                val kilder = o.husker.map { oppgaver[it - 1] }
                assertTrue(kilder.none { it.erHusk() || it.bilde != null || it.ark != null })
                assertEquals(o.svar, "${fasit(o.sporsmal, kilder.map { it.svar.toInt() })}", o.sporsmal)
                // Nummeret eleven får se, må være det riktige, både i spørsmålet og i hintene.
                val numre = o.husker.joinToString(" og ")
                assertEquals(if (kilder.size == 1) "Husker du tallet fra oppgave $numre?" else "Husker du tallene fra oppgave $numre?", o.instruks)
                assertEquals("Hva handlet oppgave $numre om?", o.losning.hint1)
                for ((nr, kilde) in o.husker.zip(kilder)) {
                    assertTrue("Oppgave $nr var: «" in o.losning.hint2 && kilde.sporsmal + "»" in o.losning.hint2, o.losning.hint2)
                    assertTrue(o.losning.linjer.any { it.regning == kilde.svar && it.forklaring == "Dette er tallet fra oppgave $nr." })
                    antall++
                    if (kilde.svar.toInt() <= LETT_AA_HUSKE) lette++
                }
                for (hint in listOf(o.losning.hint1, o.losning.hint2, o.instruks!!)) assertFalse(Regex("(?<!\\d)${o.svar}(?!\\d)").containsMatchIn(hint), "$hint røper ${o.svar}")
                typer.merge(o.type, 1, Int::plus)
            }
        }
        assertEquals(Oppgavetype.alle.filter { it.kategori == Kategori.HUKOMMELSE }.map { it.id }.toSet(), typer.keys)
        assertTrue(typer.values.all { it > 1000 }, "noen typer kommer nesten aldri: $typer")
        assertTrue(lette > antall * 0.9, "for mange store tall: $lette av $antall")
    }

    @Test
    fun `det finnes alltid noe aa huske, ogsaa naar eleven har samme type til repetisjon hver dag`() {
        // Bare tallrekkene gir tall å huske her. Resten er brøk, klokke, skuddår og annet uten et helt tall.
        val uten = listOf("brokUlikNevner", "brokGange", "overslag", "digitalklokke", "stigningIGraf", "skuddaar", "dobling", "huskDobbelt", "huskTilHundre").map { Oppgavetype.med(it)!! }
        var h = Kategori.entries.fold(Historikk()) { h, k -> h.medValgtNivaa(k, Nivaa.TO, dag) }
        for (type in uten) h += Hendelse.Svar(dag, type, Utfall.GALT)
        val igjen = h.repetisjoner().map { it.type }
        for (froe in 1..500) {
            val oppgaver = dagensOkt(h, dag.plusDays(1), Random(froe)).oppgaver
            assertTrue(oppgaver.count { it.oppgavetype in igjen } >= uten.size - 2)
            assertEquals(OPPGAVER_I_OKTA, oppgaver.size)
            assertEquals(2, oppgaver.count { it.erHusk() })
        }
    }

    @Test
    fun `eleven faar beskjed om aa huske akkurat de tallene som trengs, og foerst naar svaret er sjekket`() {
        for (froe in 1..400) {
            var runde = okt(froe)
            val trengs = runde.oppgaver.flatMap { it.husker }.toSet()
            for (nummer in 1..OPPGAVER_I_OKTA) {
                assertNull(runde.huskebeskjed, "beskjeden røper svaret")
                assertNull(runde.visHint().huskebeskjed)
                val riktig = runde.oppgave.svar
                val galt = runde.oppgave.kjenteFeil.firstOrNull()?.svar
                runde = runde.svar(if (galt != null && nummer % 2 == 0) galt else riktig)
                if (nummer in trengs) {
                    // Også når eleven svarte galt, er det det riktige tallet som skal huskes.
                    assertEquals("Husk tallet $riktig fra oppgave $nummer. Du får bruk for det senere i økta.", runde.huskebeskjed)
                    sjekkTegn(runde.huskebeskjed!!)
                } else {
                    assertNull(runde.huskebeskjed)
                }
                runde = runde.neste()
            }
            assertTrue(runde.ferdig)
        }
        val alene = Runde.ny(Kategori.HODEREGNING, Nivaa.EN, Random(1))
        assertNull(alene.svar(alene.oppgave.svar).huskebeskjed)
    }

    @Test
    fun `svaret paa en huskeoppgave skal aldri huskes videre`() {
        // AlleOppgaverTest sjekker at andre oppgaver ikke ber om noe som skal huskes.
        hverOppgave(Kategori.HUKOMMELSE) { assertNull(it.husketall) }
        hverOppgave(Kategori.TALLREKKER) { assertNotNull(it.husketall, "økta regner med at alle tallrekkene kan huskes") }
    }

    @Test
    fun `husk finnes bare i dagens okt`() {
        assertEquals(listOf(Kategori.HUKOMMELSE), Kategori.entries.filter { it.bareIOkta })
        assertEquals(2, oktfordeling(medTrafikk = false, okter = 0)[Kategori.HUKOMMELSE])
        assertTrue(List(2000) { lueoppgave(Historikk(), true, Random(it)) }.none { it.kategori == Kategori.HUKOMMELSE })
    }
}
