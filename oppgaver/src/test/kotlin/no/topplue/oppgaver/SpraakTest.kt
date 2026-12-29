package no.topplue.oppgaver

import java.util.concurrent.ConcurrentHashMap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SpraakTest {
    private fun Oppgave.engelsk(tekst: String) = engelskeDeler(tekst).map { tekst.substring(it) }

    private fun Oppgave.tekster() = with(losning) { listOf(hint1, hint2) + linjer.flatMap { listOfNotNull(it.regning, it.forklaring) } } +
        kjenteFeil.map { it.forklaring } + listOfNotNull(instruks)

    @Test
    fun `det engelske i en oppgave er merket, og det norske er ikke det`() {
        val hus = finn(Kategori.ENGELSK, Nivaa.EN) { it.type == "oversettTilEngelsk" && it.sporsmal == "hus" }
        assertEquals(emptyList(), hus.engelsk(hus.sporsmal))
        assertEquals(listOf("We live in a small ___."), hus.engelsk(hus.losning.hint1))
        assertEquals(listOf("house"), hus.engelsk("hus → house"))
        assertEquals(listOf("house"), hus.engelsk("Ikke helt. Riktig svar er «house»."))
        val by = finn(Kategori.ENGELSK, Nivaa.TO) { it.sporsmal == "one city, two ___" }
        assertEquals(listOf(by.sporsmal), by.engelsk(by.sporsmal))
        assertEquals(listOf("one city", "two cities"), by.engelsk(by.losning.linjer.single().regning))
        assertEquals(emptyList(), by.engelsk("Etter en konsonant blir y til «ies»."))
        // «Gift» er både et norsk og et engelsk ord.
        val gave = finn(Kategori.ENGELSK, Nivaa.TRE) { it.type == "falskeVenner" && it.sporsmal == "gift" }
        assertEquals(listOf("gift"), gave.engelsk(gave.sporsmal))
        assertEquals(listOf("poison"), gave.engelsk(gave.forklaringPaa("gift")))
        assertEquals(emptyList(), gave.engelsk("Du svarte «gift»."))
        assertEquals(emptyList(), gave.engelsk(gave.losning.hint2))
        assertEquals(listOf("gift"), gave.engelsk("gift → gave"))
    }

    @Test
    fun `spraaket roeper ikke hvilket svar som er riktig`() {
        val typer = ConcurrentHashMap<String, Boolean>()
        hverOppgave(Kategori.ENGELSK) { o ->
            val forrige = typer.put(o.type, o.svarPaaEngelsk)
            assertTrue(forrige == null || forrige == o.svarPaaEngelsk, o.type)
            // Spørsmålet er merket enten helt eller ikke i det hele tatt, likt for alle oppgavene i typen.
            val norsk = o.type in setOf("oversettTilEngelsk", "engelskStaving")
            assertEquals(if (norsk) emptyList() else listOf(o.sporsmal), o.engelsk(o.sporsmal), o.type)
        }
        assertEquals(setOf("oversettTilNorsk", "falskeVenner"), typer.filterValues { !it }.keys)
        assertEquals(8, typer.size)
    }

    @Test
    fun `alle engelske setninger er merket`() {
        val setninger = (ENGELSKE_ORD.map { it[3] to it[2].substringBefore("/") } + STAVEORD.map { it[2] to it[1] } + UREGELRETTE_VERB.map { it[4] to it[1] })
            .flatMap { (setning, svar) -> listOf(setning, setning.replace("___", svar)) }.toSet() + FALSKE_VENNER.map { it[4] }
        hverOppgave(Kategori.ENGELSK) { o ->
            for (tekst in o.tekster()) for (m in Regex("«([^»]+)»").findAll(tekst)) {
                assertTrue(m.groupValues[1] !in setninger || m.groupValues[1] in o.engelsk(tekst), tekst)
            }
        }
        val nevnt = hverHuskeregel("breakfast", "weather", "yesterday")
        assertEquals(listOf(listOf("break", "fast"), listOf("Whether"), listOf("day")), nevnt)
    }

    private fun hverHuskeregel(vararg ord: String) = ord.map { svar ->
        val o = finn(Kategori.ENGELSK, Nivaa.TO) { it.type == "engelskStaving" && it.svar == svar }
        o.engelsk(o.losning.linjer.single().forklaring!!)
    }

    @Test
    fun `utenfor engelsk er ingenting merket`() {
        hverOppgave(*(Kategori.entries - Kategori.ENGELSK).toTypedArray()) { o ->
            assertTrue(!o.svarPaaEngelsk && (o.tekster() + o.sporsmal).all { o.engelskeDeler(it).isEmpty() }, o.sporsmal)
        }
    }
}
