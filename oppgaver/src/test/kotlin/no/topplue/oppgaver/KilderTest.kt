package no.topplue.oppgaver

import java.io.File
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KilderTest {
    private val ORDTYPER = setOf(
        "enkelEllerDobbel", "ettEllerToOrd", "kjEllerSj", "etEllerEn", "toBetydninger", "nyeOrd", "oversettTilEngelsk", "oversettTilNorsk",
        "passerIkke", "fellesNavn", "motsattOrd", "nestenSamme", "ordpar", "beggePlasser",
        "engelskStaving", "engelskFlertall", "aEllerAn", "engelskUregelrett", "engelskFortid", "falskeVenner",
    )

    @Test
    fun `alle oppgavetyper og oevelser har minst en kilde`() {
        for (type in Oppgavetype.alle) assertTrue(type.kilder.isNotEmpty(), type.id)
        for (type in Ovelsestype.entries) assertTrue(type.kilder.isNotEmpty(), type.name)
        assertTrue(sudokukilder.isNotEmpty())
    }

    @Test
    fun `lista har alle delene av appen, og ingen kilde to ganger i samme gruppe`() {
        assertEquals(Kategori.entries.map { it.navn } + listOf("Sudoku", "Bevegelse", "Ordlister vi har kontrollert ordene mot"), kildeliste.map { it.navn })
        for ((navn, kilder) in kildeliste) {
            assertTrue(kilder.isNotEmpty(), navn)
            assertEquals(kilder.size, kilder.map { it.adresse }.toSet().size, navn)
        }
        // Samme side skal hete det samme overalt.
        val navnPerAdresse = kildeliste.flatMap { it.kilder }.groupBy({ it.adresse }, { it.navn })
        for ((adresse, navn) in navnPerAdresse) assertEquals(1, navn.toSet().size, adresse)
    }

    /** Skriver også alle adressene til `build/kilder.txt`, som `verktoy/kontroller_lenker.py` prøver på nettet. */
    @Test
    fun `alle oppgaver har gyldige kilder, og ordoppgaver lenker til ordet`() {
        val alle = ConcurrentHashMap<String, String>()
        (kildeliste + LISENSER).flatMap { it.kilder }.forEach { alle[it.adresse] = it.navn }
        hverOppgave(*Kategori.entries.toTypedArray()) { oppgave ->
            assertTrue(oppgave.kilder.isNotEmpty())
            assertEquals(oppgave.kilder.size, oppgave.kilder.toSet().size)
            val oppslag = oppgave.oppslag
            if (oppgave.oppgavetype.kategori == Kategori.TRAFIKK) {
                // Trafikkoppgavene lenker til paragrafen, og den er nevnt i løsningen.
                assertEquals(checkNotNull(oppslag), oppgave.kilder.first())
                val paragraf = oppslag.navn.substringBefore(":")
                assertTrue(oppgave.tekster().any { it.startsWith(paragraf) } || oppgave.svar == INGEN_VIKER || oppgave.type == "vikepliktTre", "$paragraf er ikke nevnt")
                assertTrue(oppgave.kilder.none { it.navn.startsWith("Lovdata: ") }, "hele regelverket trengs ikke når vi lenker til paragrafen")
                alle[oppslag.adresse] = oppslag.navn
            } else if (oppgave.oppgavetype.kategori in listOf(Kategori.MUSKLER, Kategori.KOSTHOLD)) {
                // Hvert svar har siden det står på, og den kommer først.
                assertEquals(checkNotNull(oppslag), oppgave.kilder.first())
                assertEquals(oppslag.navn, alle.getOrPut(oppslag.adresse) { oppslag.navn }, "samme side heter det samme overalt")
            } else if (oppgave.type !in ORDTYPER) {
                assertNull(oppslag)
            } else if (oppslag != null) {
                assertEquals(oppslag, oppgave.kilder.first())
                val ord = oppslag.navn.substringAfter(": ")
                assertTrue(oppgave.tekster().any { ord in it } || ord == oppgave.svar, "oppslaget $ord hører ikke til oppgaven")
                // Oppslaget erstatter forsiden til ordboka.
                assertTrue(oppgave.kilder.none { it.adresse == "https://ordbokene.no/" || it.adresse == "https://en.wiktionary.org/" })
                alle[oppslag.adresse] = oppslag.navn
            } else {
                assertTrue(UTEN_OPPSLAG.any { it == oppgave.svar || it == oppgave.sporsmal }, "ordet mangler et oppslag")
            }
        }
        for (adresse in alle.keys) {
            val uri = URI(adresse)
            assertEquals("https", uri.scheme)
            // Nettleseren skal få en adresse der æ, ø, å og mellomrom er kodet.
            assertTrue(adresse.all { it in '!'..'~' }, adresse)
        }
        File("build/kilder.txt").writeText(alle.entries.map { "${it.key} | ${it.value}" }.sorted().joinToString("\n", postfix = "\n"))
    }

    @Test
    fun `adressen vises med norske bokstaver, men mellomrom staar som i lenken`() {
        assertEquals("ordbokene.no/nob/bm/blåbær", bokmaalsordboka("blåbær")!!.lesbarAdresse)
        assertEquals("https://ordbokene.no/nob/bm/bl%C3%A5b%C3%A6r", bokmaalsordboka("blåbær")!!.adresse)
        assertEquals("ordbokene.no/nob/bm/i%20dag", bokmaalsordboka("i dag")!!.lesbarAdresse)
        assertEquals("en.wiktionary.org/wiki/house#English", wiktionary("house").lesbarAdresse)
    }

    @Test
    fun `ord uten oppslag gir de andre kildene`() {
        assertNull(bokmaalsordboka("serr"))
        assertContains(checkNotNull(Oppgavetype.med("nyeOrd")).kilder.map { it.navn }, "Store norske leksikon: Slang")
    }
}
