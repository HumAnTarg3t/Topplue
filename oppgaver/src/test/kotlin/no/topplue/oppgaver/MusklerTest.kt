package no.topplue.oppgaver

import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MusklerTest {
    /** Skrevet av fra Store medisinske leksikon, uten å se på koden: navn, side av kroppen, sted og bevegelse. */
    private val FASIT = """
        biceps | foran | overarmen | bøyer albuen
        triceps | bak | overarmen | strekker albuen
        deltamusklene | begge | skulderen | løfter armen ut til siden
        brystmusklene | foran | brystkassa | fører armen inn foran kroppen
        magemusklene | foran | magen | bøyer overkroppen framover
        kappemusklene | begge | nakken | trekker skulderen opp
        de brede ryggmusklene | bak | ryggen | trekker armen ned og bakover
        setemusklene | bak | rumpa | fører beinet bakover
        quadriceps | foran | låret | strekker kneet
        hamstrings | bak | låret | bøyer kneet
        leggmusklene | bak | leggen | løfter deg opp på tå
    """.trimIndent().lines().map { linje -> linje.split(" | ") }

    private fun fasit(navn: String) = FASIT.single { it[0] == navn }

    @Test
    fun `musklene sitter og jobber der leksikonet sier`() {
        assertEquals(FASIT.map { it[0] }, Muskel.entries.map { it.navn })
        for (m in Muskel.entries) {
            val (_, side, sted, jobb) = fasit(m.navn)
            assertEquals(jobb, m.jobb)
            assertTrue(sted in m.sted, m.sted)
            if (side != "begge" && m != Muskel.RYGG && m != Muskel.SETE) assertTrue(m.sted.startsWith(side), m.sted)
        }
    }

    /** Skriver tegningene til `build/muskler.html`, så de kan ses på. */
    @Test
    fun `det er roedt paa riktig side av kroppen, og beskrivelsen roper ikke navnet`() {
        for (m in Muskel.entries) {
            val bilde = m.bilde()
            assertTrue(m.navn !in bilde.beskrivelse && m.sted in bilde.beskrivelse, bilde.beskrivelse)
            val (foran, bak) = bilde.tegning.lag.filterIsInstance<Lag.Gruppe>().map { g -> g.lag.count { (it as Lag.Flate).farge == Farge.ROED } }
            when (fasit(m.navn)[1]) {
                "foran" -> assertTrue(foran >= 2 && bak == 0, m.navn)
                "bak" -> assertTrue(foran == 0 && bak == 2, m.navn)
                else -> assertTrue(foran == 2 && bak == 2, m.navn)
            }
        }
        // Tegningene er like bortsett fra fargen, så ingenting annet røper svaret.
        assertEquals(1, Muskel.entries.map { m -> m.bilde().tegning.lag.filterIsInstance<Lag.Gruppe>().map { g -> g.lag.map { (it as Lag.Flate).sti } } }.toSet().size)
        File("build/muskler.html").writeText(
            """<!doctype html><meta charset="utf-8"><style>body{background:#cfd8dc;display:flex;flex-wrap:wrap;gap:8px;font:12px sans-serif;margin:6px}div{width:300px}</style>
${Muskel.entries.joinToString("") { "<div>${it.bilde().tegning.svg()}<br>${it.setning}</div>" }}""",
        )
    }

    @Test
    fun `svaret stemmer med leksikonet, og ingen av de andre svarene er ogsaa riktige`() {
        val sett = ConcurrentHashMap.newKeySet<String>()
        hverOppgave(Kategori.MUSKLER) { o ->
            val gale = o.kjenteFeil.map { it.svar }
            when (o.type) {
                "muskelNavn" -> assertTrue(fasit(o.svar)[2] in o.bilde!!.beskrivelse, o.bilde!!.beskrivelse)
                "muskelSted" -> Regex("Hvor sitter (.*)\\?").matchEntire(o.sporsmal)?.let { assertTrue(fasit(it.groupValues[1])[2] in o.svar) }
                    ?: assertTrue(fasit(o.svar)[2] in o.sporsmal, o.sporsmal)
                "muskelJobb" -> {
                    val muskel = Regex("Hva gjør (.*)\\?").matchEntire(o.sporsmal)?.groupValues?.get(1) ?: o.svar
                    assertTrue(fasit(muskel)[3].let { it == o.svar.replaceFirstChar(Char::lowercase) || it in o.sporsmal })
                    // Leggmusklene bøyer også kneet, og setemusklene og hamstrings fører begge beinet bakover.
                    val navn = gale.map { g -> FASIT.first { it[0] == g || it[3] == g.replaceFirstChar(Char::lowercase) }[0] }
                    for ((a, b) in listOf("hamstrings" to "leggmusklene", "hamstrings" to "setemusklene", "brystmusklene" to "de brede ryggmusklene", "deltamusklene" to "kappemusklene")) {
                        assertTrue(!(muskel == a && b in navn) && !(muskel == b && a in navn), "$muskel og $navn")
                    }
                }
            }
            sett += o.sporsmal + o.svar
        }
        assertTrue(sett.size > 80, "${sett.size}")
    }

    @Test
    fun `makkeren trekker andre veien i det samme leddet`() {
        val par = setOf(
            setOf("biceps", "triceps"), setOf("hamstrings", "quadriceps"), setOf("leggmusklene", "de fremre skinnebeinsmusklene"),
            setOf("magemusklene", "de lange ryggstrekkerne"), setOf("deltamusklene", "de brede ryggmusklene"),
        )
        assertEquals(par, MUSKELPAR.map { (a, b) -> setOf(a.navn, b.navn) }.toSet())
        val random = Random(3)
        val type = checkNotNull(Oppgavetype.med("muskelMakker"))
        val ulike = List(4000) { type.lager(random) }.onEach { o ->
            val den = o.kjenteFeil.first().svar
            assertTrue(setOf(den, o.svar) in par, o.sporsmal)
            assertTrue(den in o.sporsmal.replaceFirstChar(Char::lowercase), o.sporsmal)
        }.map { it.noekkel }.toSet()
        assertEquals(20, ulike.size)
    }

    @Test
    fun `musklene i bruk har tre andre svar som ikke er med paa det samme`() {
        val naere = mutableListOf<Pair<Muskel, Muskel>>()
        for (b in I_BRUK) {
            assertEquals(3, (b.gale.toSet() - b.muskel).size, b.sporsmal)
            for (galt in b.gale) if (ligner(galt, b.muskel)) naere += b.muskel to galt
        }
        // Disse gjør noe av det samme, men ikke her: å føre armene inn, skyve seg opp fra gulvet og gå opp på tå. Lest gjennom for hånd.
        val lestGjennom = listOf(Muskel.BRYST to Muskel.TRICEPS, Muskel.BRYST to Muskel.KAPPE, Muskel.BRYST to Muskel.BICEPS, Muskel.LEGG to Muskel.HAMSTRINGS)
        assertEquals(lestGjennom, naere)
        assertEquals(I_BRUK.size, I_BRUK.map { it.sporsmal }.toSet().size)
        assertEquals(Muskel.entries.toSet(), I_BRUK.map { it.muskel }.toSet(), "alle musklene er i bruk")
    }
}
