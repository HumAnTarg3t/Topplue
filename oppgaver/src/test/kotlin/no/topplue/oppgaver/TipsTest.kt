package no.topplue.oppgaver

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class TipsTest {
    /** Kategoriene der alt handler om regning. */
    private val regning = listOf(Kategori.MATTE, Kategori.HODEREGNING, Kategori.TALLREKKER, Kategori.FUNKSJONER, Kategori.MAAL)
    private val medTips = Oppgavetype.alle.filter { it.kategori in regning || it.id == "naeringstabell" }

    private fun Oppgavetype.oppgaver(antall: Int) = Random(id.hashCode()).let { random -> List(antall) { lager(random) } }

    @Test
    fun `alle oppgaver med regning har tips, og ingen andre`() {
        for (type in Oppgavetype.alle) if (type.kategori != Kategori.HUKOMMELSE) assertEquals(type in medTips, type.oppgaver(1).single().tips != null, type.id)
        assertEquals(65, medTips.size)
        assertEquals(medTips.size, medTips.map { it.oppgaver(1).single().tips }.distinct().size)
    }

    @Test
    fun `tipsene er korte, og tegn og regnestykker er riktige`() {
        for (type in medTips) {
            val tips = type.oppgaver(1).single().tips!!
            assertTrue(tips.tittel.endsWith("?"), tips.tittel)
            assertTrue(tips.forklaring.size in 2..4, "${type.id}: ${tips.forklaring.size} avsnitt")
            assertTrue(tips.forklaring.sumOf { it.length } <= 800, "${type.id}: ${tips.forklaring.sumOf { it.length }} tegn")
            for (avsnitt in tips.forklaring) {
                assertTrue(avsnitt.length <= 290, "${type.id}: ${avsnitt.length} tegn i «$avsnitt»")
                assertTrue(avsnitt.first().let { it.isUpperCase() || it.isDigit() || it in "«xabf" } && avsnitt.last() == '.', avsnitt)
                sjekkTegn(avsnitt)
                sjekkLikheter(avsnitt)
            }
        }
    }

    /** [sjekkLikheter] hopper over brøk, parenteser og regnestykker på begge sider av likhetstegnet, og dem er det flere av her. */
    @Test
    fun `alle likheter i tipsene stemmer`() {
        val enheter = mapOf("mm" to 1, "cm" to 10, "dm" to 100, "m" to 1000, "km" to 1_000_000, "mil" to 10_000_000, "g" to 1, "hg" to 100, "kg" to 1000, "ml" to 1, "cl" to 10, "dl" to 100, "l" to 1000)
        val ledd = """(?:\(−\d+\)|[−√]?\d*x|−?\d+(?:[,/]\d+)?)(?: (?:%|mil|[kdcm]?m|[kh]?g|[dcm]?l)(?!\p{L}))?"""
        val uttrykk = "$ledd(?: [+−·:] $ledd)*"
        val likhet = Regex("$uttrykk(?: = $uttrykk)+")
        var antall = 0
        for (type in medTips) for (avsnitt in type.oppgaver(1).single().tips!!.forklaring) for (treff in likhet.findAll(avsnitt)) {
            val verdier = treff.value.split(" = ").map { side ->
                regnUt(Regex("(\\S+) (mil|[kdcm]?m|[kh]?g|[dcm]?l)(?!\\p{L})").replace(side) { "${it.groupValues[1]} · ${enheter.getValue(it.groupValues[2])}" }.replace(" %", ""), verdi(7))
            }
            assertEquals(1, verdier.distinct().size, "${type.id}: ${treff.value}")
            antall++
        }
        assertTrue(antall >= 40, "fant bare $antall")
    }

    @Test
    fun `eksemplene i tipset er ikke oppgaver eleven kan faa`() = medTips.parallelStream().forEach { type ->
        val tall = Regex("\\d+(?:,\\d+)?")
        val reglene = setOf("1", "10", "100", "1000")
        for (oppgave in type.oppgaver(4000)) for (avsnitt in oppgave.tips!!.forklaring) {
            val stykke = oppgave.sporsmal.removeSuffix(", ?")
            assertTrue(stykke !in avsnitt || Regex("(?<![\\d,/·+−:] ?)${Regex.escape(stykke)}(?![\\d,/])").find(avsnitt) == null, "${type.id}: $stykke")
            // «20 m = 2000 cm» er svaret på «Hvor mange centimeter er 20 meter?». At 1 m er 100 cm, må man få vite.
            if (type.kategori == Kategori.MAAL && oppgave.form is Svarform.Tall) {
                val iOppgaven = tall.findAll(oppgave.sporsmal + " " + oppgave.svar).map { it.value }.toSet()
                assertTrue(reglene.containsAll(iOppgaven) || !tall.findAll(avsnitt).map { it.value }.toSet().containsAll(iOppgaven), "${type.id}: $stykke ${oppgave.svar}")
            }
        }
    }

    @Test
    fun `eksemplet er en annen oppgave av samme type, med et annet svar og nesten alltid samme metode`() = medTips.parallelStream().forEach { type ->
        val oppgaver = type.oppgaver(300)
        val sammeMetode = oppgaver.count { oppgave ->
            val eksempel = oppgave.eksempel(1)
            assertEquals(oppgave.type, eksempel.type)
            assertNotEquals(oppgave.svar, eksempel.svar)
            assertEquals(eksempel.kjennemerke, oppgave.eksempel(1).kjennemerke)
            eksempel.losning.navn == oppgave.losning.navn
        }
        assertTrue(sammeMetode >= 285, "${type.id}: $sammeMetode av 300")
    }

    @Test
    fun `det finnes flere eksempler til hver oppgave`() {
        for (type in medTips) for (oppgave in type.oppgaver(3)) assertTrue((0..5).map { oppgave.eksempel(it).kjennemerke }.distinct().size >= 2, type.id)
    }
}
