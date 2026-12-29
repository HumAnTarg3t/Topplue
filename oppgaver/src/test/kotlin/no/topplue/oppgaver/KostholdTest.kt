package no.topplue.oppgaver

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.concurrent.ConcurrentHashMap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class KostholdTest {
    private val KOLONNER = listOf("fett", "mettede fettsyrer", "karbohydrat", "sukkerarter", "kostfiber", "protein", "salt", "vann")

    /** Lest rett fra sidene i Matvaretabellen med et skript, og ikke skrevet av fra koden. */
    private val TABELL: Map<String, Map<String, BigDecimal>> = checkNotNull(javaClass.getResource("/matvarer.txt")).readText().lines().filter { it.isNotBlank() && !it.startsWith("#") }
        .map { it.split("; ") }.associate { felt -> felt[0] to KOLONNER.zip(felt.drop(1).map { BigDecimal(it.replace(',', '.')) }).toMap() }

    private fun fasit(mat: Matvare) = TABELL.getValue(mat.kilde.adresse.removeSuffix("/").substringAfterLast('/'))
    private fun mat(navn: String) = MATVARER.single { it.navn.equals(navn, ignoreCase = true) }

    @Test
    fun `tallene er de samme som i Matvaretabellen`() {
        assertEquals(TABELL.size, MATVARER.size)
        for (m in MATVARER) {
            val vaare = listOf(m.fett, m.mettet, m.karbohydrat, m.sukkerarter, m.fiber, m.protein, m.salt, m.vann).map { BigDecimal.valueOf(it.toLong(), 1) }
            for ((navn, tall) in KOLONNER.zip(vaare)) {
                val riktig = fasit(m).getValue(navn)
                // Noen få verdier har to desimaler, og vi har én.
                assertEquals(0, riktig.setScale(1, RoundingMode.HALF_UP).compareTo(tall), "${m.navn}: $navn er $riktig")
            }
            assertTrue(m.mettet <= m.fett && m.sukkerarter <= m.karbohydrat, m.navn)
        }
    }

    @Test
    fun `det riktige svaret har minst dobbelt saa mye som de andre`() {
        val ulike = ConcurrentHashMap.newKeySet<String>()
        hverOppgave(Kategori.KOSTHOLD) { o ->
            if (o.type == "matMedMest") {
                val stoff = o.sporsmal.removePrefix("Hva har mest ").removeSuffix(" i 100 gram?")
                val mest = fasit(mat(o.svar)).getValue(stoff)
                for (galt in o.kjenteFeil) assertTrue(fasit(mat(galt.svar)).getValue(stoff) * BigDecimal(2) <= mest, "${galt.svar} og ${o.svar}")
                ulike += stoff
            }
        }
        assertEquals(setOf("protein", "fett", "karbohydrat", "kostfiber"), ulike)
    }

    /** På pakka: hele gram fra 10 og oppover, og en desimal under. */
    private fun etikett(tall: BigDecimal) = if (tall < BigDecimal.TEN) tall.setScale(1, RoundingMode.HALF_UP) else tall.setScale(0, RoundingMode.HALF_UP)

    @Test
    fun `regnestykkene stemmer med tabellen paa bildet`() {
        val mengder = ConcurrentHashMap.newKeySet<Int>()
        hverOppgave(Kategori.KOSTHOLD) { o ->
            if (o.type != "naeringstabell") return@hverOppgave
            val svar = BigDecimal(o.svar.replace(',', '.'))
            val tekster = assertNotNull(o.bilde).tegning.lag.filterIsInstance<Lag.Skrift>().map { it.tekst }
            val iTabellen = tekster.drop(2).chunked(2).associate { (navn, tall) -> navn.removePrefix("hvorav ").lowercase() to BigDecimal(tall.removeSuffix(" g").replace(',', '.')) }
            val mat = mat(tekster[0])
            assertEquals(KOLONNER - "vann", iTabellen.keys.toList(), "samme rekkefølge som på pakka")
            for ((navn, tall) in iTabellen) {
                assertEquals(0, etikett(fasit(mat).getValue(navn)).compareTo(tall), "${mat.navn}: $navn")
                assertTrue("$navn ${tall.norsk()} g" in o.bilde!!.beskrivelse, o.bilde!!.beskrivelse)
            }
            val porsjon = Regex("Hvor mange gram (.*) er det i (\\d+) g (.*)\\?").matchEntire(o.sporsmal)
            if (porsjon != null) {
                val (stoff, gram, navn) = porsjon.destructured
                assertEquals(mat.navn, navn)
                assertEquals(0, (iTabellen.getValue(stoff) * BigDecimal(gram)).movePointLeft(2).compareTo(svar), o.sporsmal)
                mengder += gram.toInt()
            } else {
                assertEquals("Hvor mange gram av karbohydratet i 100 g ${mat.navn} er ikke sukkerarter?", o.sporsmal)
                assertEquals(0, (iTabellen.getValue("karbohydrat") - iTabellen.getValue("sukkerarter")).compareTo(svar))
                mengder += 100
            }
            // Det skal gå i hodet.
            assertTrue(svar.stripTrailingZeros().scale() <= 1, o.svar)
        }
        assertEquals(setOf(10, 50, 100, 200, 300), mengder)
    }

    /** Tallene i teksten til spørsmålene med fast svar, sjekket mot tabellen eller siden det lenkes til. */
    @Test
    fun `tallene i forklaringene er de samme som i tabellen`() {
        val alle = NAERING + VITAMINER_OG_MINERALER + NAERING_VIDERE + MATMERKING
        fun forklaring(start: String) = alle.single { it.sporsmal.startsWith(start) }.let { it.forklaring + " " + it.gale.joinToString(" ") { g -> g.second } }
        assertTrue("${TABELL.getValue("rapsolje").getValue("fett").norsk()} gram fett" in forklaring("Hvilket næringsstoff er det nesten bare av i matolje?"))
        assertTrue("${TABELL.getValue("smor").getValue("mettede fettsyrer").norsk()} gram mettet fett, og i rapsolje er det ${TABELL.getValue("rapsolje").getValue("mettede fettsyrer").norsk()}" in forklaring("Smør er hardt"))
        assertTrue("har ${TABELL.getValue("brod-ekstra-grovt-75-100-kjopt").getValue("kostfiber").norsk()} gram, grovt 6, halvgrovt 5 og loff ${TABELL.getValue("loff-fint-brod-0-25-kjopt").getValue("kostfiber").norsk()}" in forklaring("Hvilket brød"))
        assertTrue("${TABELL.getValue("agurk-norsk-ra").getValue("vann").norsk()} prosent vann" in forklaring("Hvilken mat har mye protein"))
    }

    @Test
    fun `det staar ikke noe om kalorier, kroppsvekt eller slanking`() = hverOppgave(Kategori.KOSTHOLD, Kategori.MUSKLER) { o ->
        // Barn bruker appen. Den forklarer hva maten er, og sier ikke at noen bør spise mindre.
        val forbudt = Regex("kalori|slank|overvekt|undervekt|tynn(?!e )|tjukk|feit(?! fisk)|usunn|du bør spise|spis mindre|diett", RegexOption.IGNORE_CASE)
        for (t in o.tekster() + (o.form as? Svarform.Valg)?.alternativer.orEmpty()) assertTrue(!forbudt.containsMatchIn(t), t)
    }

    @Test
    fun `spoersmaalene er ulike og har tre gale svar`() {
        for (liste in listOf(NAERING, VITAMINER_OG_MINERALER, NAERING_VIDERE, MATMERKING, MUSKELFAKTA)) {
            assertEquals(liste.size, liste.map { it.sporsmal }.toSet().size)
            for (f in liste) assertEquals(4, (f.gale.map { it.first } + f.svar).toSet().size, f.sporsmal)
        }
    }
}
