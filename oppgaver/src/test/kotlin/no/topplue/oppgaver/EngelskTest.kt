package no.topplue.oppgaver

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Oversettelser, staving og bøyning er kontrollert mot kildene med verktoy/kontroller_engelsk.py. */
class EngelskTest {
    private fun finnEngelsk(nivaa: Nivaa, type: String, krav: (Oppgave) -> Boolean) = finn(Kategori.ENGELSK, nivaa) { it.type == type && krav(it) }

    private val tabeller = listOf(ENGELSKE_ORD to 4, STAVEORD to 4, UREGELRETT_FLERTALL to 3, A_ELLER_AN to 2, UREGELRETTE_VERB to 5, FALSKE_VENNER to 5)

    @Test
    fun `tabellene er hele, uten gjentakelser`() {
        assertEquals(listOf(81, 40, 22, 30, 38, 26), tabeller.map { it.first.size })
        for ((tabell, bredde) in tabeller) for (rad in tabell) assertTrue(rad.size == bredde && rad.all { it.isNotBlank() && it == it.trim() }, "$rad")
        // Samme ord i to rader ville gitt to riktige svar på samme spørsmål.
        for (kolonner in listOf(
            ENGELSKE_ORD.map { it[1] }, ENGELSKE_ORD.flatMap { it[2].split("/") }, STAVEORD.map { it[0] }, STAVEORD.map { it[1] }, REGELRETT_FLERTALL,
            UREGELRETT_FLERTALL.map { it[0] }, A_ELLER_AN.map { it[0] }, UREGELRETTE_VERB.map { it[0] }, FALSKE_VENNER.map { it[0] }, FALSKE_VENNER.map { it[1] },
        )) assertEquals(kolonner.size, kolonner.toSet().size, "${kolonner.groupBy { it }.filter { it.value.size > 1 }.keys}")
        // Et ord som bøyes uregelrett, må ikke ligge i den regelrette lista.
        assertTrue((REGELRETT_FLERTALL intersect UREGELRETT_FLERTALL.map { it[0] }.toSet()).isEmpty())
    }

    @Test
    fun `setningene har ett hull, og roper ikke svaret`() {
        fun ord(setning: String) = setning.lowercase().split(Regex("[^a-z]+"))
        for ((setning, svar) in ENGELSKE_ORD.map { it[3] to it[2].split("/") } + STAVEORD.map { it[2] to listOf(it[1]) } + UREGELRETTE_VERB.map { it[4] to it.subList(1, 3) }) {
            assertTrue(Regex("[A-Z_][^_]*(___)?[^_]*[.?]").matches(setning) && setning.split("___").size == 2, setning)
            assertTrue(ord(setning).none { it in svar }, setning)
        }
        for ((ord, _, _, _, setning) in FALSKE_VENNER) assertEquals(1, ord(setning).count { it == ord }, setning)
    }

    @Test
    fun `alle radene kan bli en oppgave, og ord som skal skrives, har bare smaa bokstaver`() {
        val sett = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
        hverOppgave(Kategori.ENGELSK) {
            sett.add("${it.type} ${it.sporsmal}")
            (it.form as? Svarform.Tekst)?.let { form ->
                for (ord in form.ogsaaRiktig + it.svar) assertTrue(Regex("[a-z]{1,13}").matches(ord), ord)
                // Hintet viser bare begynnelsen av ordet.
                for (hint in listOf(it.losning.hint1, it.losning.hint2)) for (ord in form.ogsaaRiktig + it.svar) {
                    if (ord != it.sporsmal.substringAfter("one ").substringBefore(",")) assertTrue(!Regex("(?<![a-z])$ord(?![a-z])").containsMatchIn(hint), "$ord: $hint")
                }
            }
        }
        assertEquals(tabeller.sumOf { it.first.size } + ENGELSKE_ORD.size + REGELRETT_FLERTALL.size, sett.size)
    }

    @Test
    fun `regelrett flertall foelger reglene`() {
        val fasit = """
            books cars girls boats trees houses apples windows flowers
            days boys keys toys monkeys photos pianos radios
            boxes foxes classes glasses dresses watches churches sandwiches matches beaches dishes brushes wishes potatoes tomatoes heroes
            cities babies countries families parties stories ladies puppies berries cherries
            knives wives lives leaves wolves halves shelves thieves calves
        """.trimIndent().split(Regex("\\s+"))
        assertEquals(fasit, REGELRETT_FLERTALL.map { flertallsregel(it).flertall })
        val by = finnEngelsk(Nivaa.TO, "engelskFlertall") { "city" in it.sporsmal }
        assertEquals("one city, two ___", by.sporsmal)
        assertEquals("Bare «s» er ikke nok her. Etter en konsonant blir y til «ies».", by.forklaringPaa("citys"))
        val mus = finnEngelsk(Nivaa.TRE, "engelskUregelrett") { "one mouse" in it.sporsmal }
        assertEquals("Dette ordet følger ikke hovedregelen. Vokalen inni ordet endrer seg, og ordet får ikke «s».", mus.forklaringPaa("mouses"))
        assertEquals(Vurdering.Riktig("«Persons» er også riktig."), finnEngelsk(Nivaa.TRE, "engelskUregelrett") { it.svar == "people" }.vurder("persons"))
        assertEquals("sheep", finnEngelsk(Nivaa.TRE, "engelskUregelrett") { "sheep" in it.sporsmal }.svar)
    }

    @Test
    fun `lyden avgjoer om det er a eller an`() {
        val vokaler = "aeiou"
        for ((ord, lyd) in A_ELLER_AN) when (lyd) {
            "vokal" -> assertTrue(ord.first() in vokaler, ord)
            "konsonant" -> assertTrue(ord.first() !in vokaler, ord)
            "stum h" -> assertTrue(ord.startsWith("h"), ord)
            "j-lyd" -> assertTrue(ord.lowercase().startsWith("u") || ord.lowercase().startsWith("eu"), ord)
            "w-lyd" -> assertTrue(ord.startsWith("one"), ord)
            else -> error("$ord har ukjent lyd: $lyd")
        }
        assertEquals("an", finnEngelsk(Nivaa.TO, "aEllerAn") { it.sporsmal == "___ hour" }.svar)
        assertEquals("a", finnEngelsk(Nivaa.TO, "aEllerAn") { it.sporsmal == "___ university" }.svar)
    }

    @Test
    fun `andre riktige ord godtas`() {
        val skog = finnEngelsk(Nivaa.EN, "oversettTilEngelsk") { it.sporsmal == "skog" }
        assertEquals(Vurdering.Riktig(), skog.vurder("forest"))
        assertEquals(Vurdering.Riktig("«Woods» er også riktig."), skog.vurder("woods"))
        assertEquals("Det er det norske ordet.", skog.forklaringPaa("skog"))
        assertEquals("Nesten. Etter «for» kommer «e», ikke «i».", skog.forklaringPaa("forist"))
        val far = finnEngelsk(Nivaa.EN, "oversettTilEngelsk") { it.sporsmal == "far" }
        assertEquals("Nesten. Etter «d» kommer «a», ikke «e».", far.forklaringPaa("ded"), "nesten riktig teller for alle ordene som godtas")
        assertEquals(Vurdering.Galt(null), skog.vurder("banana"), "appen gjetter ikke på årsaken")
    }

    @Test
    fun `engelske verb i fortid`() {
        val dra = finnEngelsk(Nivaa.TRE, "engelskFortid") { it.svar == "went" }
        assertEquals("Skriv «go» i fortid", dra.instruks)
        assertEquals("«Go» er uregelrett, så vi kan ikke bare legge til «ed».", dra.forklaringPaa("goed"))
        assertEquals("Den formen bruker vi etter «have». Her står det ikke noe «have».", dra.forklaringPaa("gone"))
        assertEquals("Det er nåtid. Setningen handler om noe som har skjedd.", dra.forklaringPaa("go"))
        for ((verb, fortid) in UREGELRETTE_VERB) assertTrue(verb != fortid, "$verb er likt i fortid, og da sier forklaringen feil")
    }

    /** Alle ordene som skal skrives. */
    private val skriveord = (ENGELSKE_ORD.flatMap { it[2].split("/") } + STAVEORD.map { it[1] } + UREGELRETTE_VERB.map { it[1] } + REGELRETT_FLERTALL.map { flertallsregel(it).flertall }).distinct()

    @Test
    fun `forklaringen peker paa bokstaven som er feil`() {
        assertEquals("Nesten. Det mangler en «u» i «house».", stavefeil("hose", "house"))
        assertEquals("Nesten. Du har én «m» for mye.", stavefeil("tommorrow", "tomorrow"))
        assertEquals("Nesten. I «tomorrow» skal «r» stå to ganger etter hverandre.", stavefeil("tomorow", "tomorrow"))
        assertEquals("Nesten. «ie» har byttet plass og blitt «ei».", stavefeil("freind", "friend"))
        assertEquals("Nesten. Ordet begynner på «k», ikke «n».", stavefeil("nnife", "knife"))
        assertEquals("Du har alle de riktige bokstavene, men ikke i riktig rekkefølge.", stavefeil("esuoh", "house"))
        assertNull(stavefeil("home", "mouse"))
        assertNull(stavefeil("house", "house"))

        val hermetegn = Regex("«([^»]*)»")
        for (ord in skriveord) for (i in 0..ord.length) for (c in 'a'..'z') {
            fun sitert(skrevet: String): List<String> = hermetegn.findAll(assertIs<String>(stavefeil(skrevet, ord), "$skrevet for $ord")).map { it.groupValues[1] }.toList()
            // Én for mye: den som nevnes, må kunne strykes.
            (ord.take(i) + c + ord.drop(i)).let { skrevet ->
                val (b) = sitert(skrevet)
                assertTrue(skrevet.indices.any { "${skrevet[it]}" == b && skrevet.removeRange(it, it + 1) == ord }, "$skrevet: $b")
            }
            if (i == ord.length) continue
            // Én feil: står den nevnte bokstaven på riktig plass, er ordet riktig.
            if (ord[i] != c) ord.replaceRange(i, i + 1, "$c").let { skrevet ->
                val sitat = sitert(skrevet)
                if (sitat.size == 3) assertEquals(listOf(ord.take(i), "${ord[i]}", "$c"), sitat, skrevet)
                if (sitat.size == 2 && i == 0) assertEquals(listOf("${ord[0]}", "$c"), sitat, skrevet)
            }
        }
        for (ord in skriveord) for (i in ord.indices) {
            val uten = ord.removeRange(i, i + 1)
            if (uten.isNotEmpty()) assertTrue("«${ord[i]}»" in assertIs<String>(stavefeil(uten, ord)), "$uten for $ord")
        }
    }

    @Test
    fun `falske venner forklarer hva det norske ordet heter`() {
        val kokk = finnEngelsk(Nivaa.TRE, "falskeVenner") { it.sporsmal == "chef" }
        assertEquals("kokk", kokk.svar)
        assertEquals("Ordet ligner, men det norske «sjef» heter «boss» på engelsk.", kokk.forklaringPaa("sjef"))
        repeat(2000) { nr ->
            val oppgave = falskVenn(Random(nr))
            val ligner = FALSKE_VENNER.single { it[0] == oppgave.sporsmal }[2]
            assertTrue(ligner in (oppgave.form as Svarform.Valg).alternativer && ligner != oppgave.svar, oppgave.sporsmal)
        }
    }

    private fun falskVenn(random: Random) = Oppgavetype.med("falskeVenner")!!.lager(random)
}
