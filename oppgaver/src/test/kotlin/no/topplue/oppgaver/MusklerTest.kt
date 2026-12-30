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

    /** Finner musklene også når de andre navnene står i parentes etter. */
    private fun fasit(navn: String) = FASIT.single { it[0] == navn.substringBefore(" (").replaceFirstChar(Char::lowercase) }

    /** Navnene på latin er fra Store medisinske leksikon, og de engelske fra Wiktionary. Bare de som er forskjellige fra det norske navnet, er med. */
    private val ANDRE_NAVN = mapOf(
        "deltamusklene" to "deltoideus, delts", "brystmusklene" to "pectoralis, pecs", "magemusklene" to "rectus abdominis, abs", "kappemusklene" to "trapezius, traps",
        "de brede ryggmusklene" to "latissimus dorsi, lats", "setemusklene" to "gluteus, glutes", "quadriceps" to "quads", "leggmusklene" to "gastrocnemius og soleus, calves",
        "de fremre skinnebeinsmusklene" to "tibialis anterior", "de lange ryggstrekkerne" to "erector spinae",
    )

    @Test
    fun `de latinske og engelske navnene er med i svarene, og loesningen sier hvilket spraak de er paa`() {
        for (del in KROPPSDELER.values) assertEquals(del.navn + ANDRE_NAVN[del.navn]?.let { " ($it)" }.orEmpty(), del.fulltNavn)
        assertEquals("På latin heter de trapezius, og på trening brukes ofte det engelske «traps».", Muskel.KAPPE.andreNavn()?.forklaring)
        assertEquals("På trening brukes ofte det engelske «quads».", Muskel.QUADRICEPS.andreNavn()?.forklaring)
        assertEquals(listOf(Muskel.BICEPS, Muskel.TRICEPS, Muskel.HAMSTRINGS), Muskel.entries.filter { it.andreNavn() == null })
        hverOppgave(Kategori.MUSKLER) { o ->
            // Navnet står likt på alle knappene, så ingen av dem skiller seg ut.
            if (o.type != "muskelFakta") for (svar in o.kjenteFeil.map { it.svar } + o.svar) {
                val del = KROPPSDELER[storForbokstav(svar.substringBefore(" ("))]
                if (del != null) assertEquals(del.fulltNavn, svar) else assertTrue(svar[0].isUpperCase(), svar)
            }
        }
    }

    private fun Bilde.stier(farge: Farge) = tegning.lag.filterIsInstance<Lag.Gruppe>().map { g -> g.lag.filterIsInstance<Lag.Flate>().filter { it.farge == farge }.map { it.sti } }

    @Test
    fun `et galt svar faar bilde av den riktige muskelen i roedt og den eleven svarte, i blaatt`() {
        val utenBilde = ConcurrentHashMap.newKeySet<String>()
        val roede = Muskel.entries.associateWith { it.bilde().stier(Farge.ROED) }
        hverOppgave(Kategori.MUSKLER) { o ->
            for (feil in o.kjenteFeil) {
                assertEquals(feil.bilde, (o.vurder(feil.svar) as Vurdering.Galt).bilde)
                if (o.type == "muskelFakta") {
                    if (feil.bilde == null) utenBilde += o.sporsmal
                    continue
                }
                val (bilde, tekst) = checkNotNull(feil.bilde)
                // Muskelen spørsmålet handler om, og den som hører til svaret eleven ga.
                fun finn(svar: String) = KROPPSDELER.values.singleOrNull { it.fulltNavn == svar || storForbokstav(it.sted) == svar && o.type == "muskelSted" || it is Muskel && storForbokstav(it.jobb) == svar }
                val riktig = checkNotNull(finn(o.svar))
                val valgt = checkNotNull(finn(feil.svar))
                assertEquals(listOf("Rødt: ${riktig.navn}", "Blått: ${valgt.navn}"), tekst)
                assertEquals("En kropp tegnet forfra og bakfra. Det røde er ${riktig.sted}. Det blå er ${valgt.sted}.", bilde.beskrivelse)
                val (roedt, blaatt) = bilde.stier(Farge.ROED) to bilde.stier(Farge.BLAA)
                if (riktig is Muskel) assertEquals(roede[riktig], roedt)
                if (valgt is Muskel) assertEquals(roede[valgt], blaatt)
                assertTrue(roedt.flatten().isNotEmpty() && blaatt.flatten().isNotEmpty())
            }
            assertEquals(null, (o.vurder(o.svar) as Vurdering.Riktig).merknad)
        }
        // Disse handler ikke om et sted på kroppen.
        assertEquals(MUSKELFAKTA.filter { it.viser == null }.map { it.sporsmal }.toSet(), utenBilde)
        assertEquals(listOf("Hjertet", "Mellomgulvet", "Hjertemuskelen", "To hoder", "Tre hoder", "Fire hoder", "Akillessenen"), MUSKELFAKTA.filter { it.viser != null }.map { it.svar })
    }

    @Test
    fun `hjertet, mellomgulvet og de andre som bare vises i forklaringen, er paa riktig plass`() {
        /** Hvilken side av kroppen det er tegnet på, og hvor langt ut det går. */
        fun plass(del: Kroppsdel): Pair<String, List<Pair<Double, Double>>> {
            val (foran, bak) = forklaringsbilde(del, valgt = null).bilde.stier(Farge.ROED)
            assertTrue(foran.isEmpty() != bak.isEmpty(), del.navn)
            val tall = (foran + bak).flatMap { sti -> Regex("-?\\d+\\.\\d+").findAll(sti).map { it.value.toDouble() } }
            return (if (bak.isEmpty()) "foran" else "bak") to tall.chunked(2) { (x, y) -> x to y }
        }
        fun List<Pair<Double, Double>>.hoyder() = minOf { it.second }..maxOf { it.second }
        val (hjerteside, hjertet) = plass(AnnenKroppsdel.HJERTET)
        val (kuppelside, kuppelen) = plass(AnnenKroppsdel.MELLOMGULVET)
        val (_, brystet) = plass(Muskel.BRYST)
        assertEquals("foran" to "foran", hjerteside to kuppelside)
        // Personen ser mot oss, så venstre side av kroppen er til høyre. Spissen er lengst nede og lengst til venstre i kroppen.
        assertTrue(hjertet.map { it.first }.average() > 2 && hjertet.minOf { it.first } < 0)
        assertTrue(hjertet.maxBy { it.second }.first > 5, "spissen")
        assertTrue(hjertet.hoyder().start > brystet.hoyder().start && hjertet.hoyder().endInclusive < brystet.hoyder().endInclusive + 3)
        // Hjertet hviler på mellomgulvet, og den høyre siden av kuppelen er høyest fordi leveren ligger under.
        assertTrue(kuppelen.hoyder().start in brystet.hoyder() && kuppelen.hoyder().endInclusive > hjertet.hoyder().endInclusive)
        assertTrue(kuppelen.filter { it.first < 0 }.minOf { it.second } < kuppelen.filter { it.first > 0 }.minOf { it.second })
        val (leggside, leggen) = plass(Muskel.LEGG)
        val (skinneside, skinnebeinet) = plass(AnnenKroppsdel.SKINNEBEIN)
        val (seneside, senen) = plass(AnnenKroppsdel.AKILLESSENEN)
        assertEquals(listOf("bak", "foran", "bak"), listOf(leggside, skinneside, seneside))
        assertTrue(skinnebeinet.hoyder().start in leggen.hoyder())
        assertTrue(senen.hoyder().start in leggen.hoyder() && senen.hoyder().endInclusive > 165, "fra leggmusklene til hælen")
        val (ryggside, strekkerne) = plass(AnnenKroppsdel.RYGGSTREKKERE)
        val (_, setet) = plass(Muskel.SETE)
        assertTrue(ryggside == "bak" && strekkerne.all { it.first in -6.0..6.0 } && strekkerne.hoyder().start < 25 && strekkerne.hoyder().endInclusive > setet.hoyder().start)
    }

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
${Muskel.entries.joinToString("") { "<div>${it.bilde().tegning.svg()}<br>${it.setning}</div>" }}
${AnnenKroppsdel.entries.zip(listOf(Muskel.LEGG, Muskel.KAPPE, AnnenKroppsdel.MELLOMGULVET, Muskel.MAGE, Muskel.LEGG)).joinToString("") { (del, valgt) -> forklaringsbilde(del, valgt).let { "<div>${it.bilde.tegning.svg()}<br>${it.tekst}<br>${it.bilde.beskrivelse}</div>" } }}""",
        )
    }

    @Test
    fun `svaret stemmer med leksikonet, og ingen av de andre svarene er ogsaa riktige`() {
        val sett = ConcurrentHashMap.newKeySet<String>()
        hverOppgave(Kategori.MUSKLER) { o ->
            val gale = o.kjenteFeil.map { it.svar }
            when (o.type) {
                "muskelNavn" -> assertTrue(fasit(o.svar)[2] in o.bilde!!.beskrivelse, o.bilde.beskrivelse)
                "muskelSted" -> Regex("Hvor sitter (.*)\\?").matchEntire(o.sporsmal)?.let { assertTrue(fasit(it.groupValues[1])[2] in o.svar) }
                    ?: assertTrue(fasit(o.svar)[2] in o.sporsmal, o.sporsmal)
                "muskelJobb" -> {
                    val muskel = fasit(Regex("Hva gjør (.*)\\?").matchEntire(o.sporsmal)?.groupValues?.get(1) ?: o.svar)[0]
                    assertTrue(fasit(muskel)[3].let { it == o.svar.replaceFirstChar(Char::lowercase) || it in o.sporsmal })
                    // Leggmusklene bøyer også kneet, og setemusklene og hamstrings fører begge beinet bakover.
                    val navn = gale.map { g -> FASIT.first { it[0] == g.substringBefore(" (") || it[3] == g.replaceFirstChar(Char::lowercase) }[0] }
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
            val den = o.kjenteFeil.first().svar.substringBefore(" (")
            assertTrue(setOf(den, o.svar.substringBefore(" (")) in par, o.sporsmal)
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
