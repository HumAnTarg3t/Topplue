package no.topplue.oppgaver

import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.hypot
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import no.topplue.oppgaver.Sving.HOYRE
import no.topplue.oppgaver.Sving.RETT_FRAM
import no.topplue.oppgaver.Sving.VENSTRE

class TrafikkTest {
    private val alleVeger = Arm.entries.toSet()

    private fun kryss(din: Sving, fra: Arm, andres: Sving, vikeskilt: Set<Arm> = emptySet()) =
        Kryss(alleVeger, listOf(Trafikant(Hvem.A, Arm.NEDE, din), Trafikant(Hvem.B, fra, andres)), vikeskilt)

    private fun Kryss.hvemViker() = trafikanter.filter { vikerFor(it) != null }.map { it.hvem }

    // Hvem som skal vike

    /** Fasiten er ført for hånd etter trafikkreglene § 7 nr. 2 og § 6 nr. 4. «-» betyr at sporene ikke møtes. */
    @Test
    fun `to kjoretoy uten skilt viker som i trafikkreglene`() {
        val fasit = mapOf(
            // Fra høyre: A viker hver gang sporene møtes. Svinger A til høyre, møter den ingen derfra.
            Arm.HOYRE to mapOf(HOYRE to "- - -", RETT_FRAM to "A A A", VENSTRE to "- A A"),
            // Fra venstre: B har A på høyre side.
            Arm.VENSTRE to mapOf(HOYRE to "- B -", RETT_FRAM to "- B B", VENSTRE to "- B B"),
            // Imot: Bare den som svinger til venstre foran den andre, viker.
            Arm.OVER to mapOf(HOYRE to "- - B", RETT_FRAM to "- - B", VENSTRE to "A A -"),
        )
        for ((fra, rader) in fasit) for ((din, rad) in rader) for ((andres, ventet) in listOf(HOYRE, RETT_FRAM, VENSTRE).zip(rad.split(" "))) {
            assertEquals(if (ventet == "-") emptyList() else listOf(Hvem.valueOf(ventet)), kryss(din, fra, andres).hvemViker(), "A $din, B fra $fra $andres")
        }
    }

    @Test
    fun `skilt gjelder foran regelen om hoyre`() {
        val side = setOf(Arm.NEDE, Arm.OVER)
        assertEquals(listOf(Hvem.A), kryss(RETT_FRAM, Arm.VENSTRE, RETT_FRAM, side).hvemViker())
        assertEquals(listOf(Hvem.A), kryss(RETT_FRAM, Arm.HOYRE, RETT_FRAM, side).hvemViker())
        val tvers = setOf(Arm.HOYRE, Arm.VENSTRE)
        assertEquals(listOf(Hvem.B), kryss(RETT_FRAM, Arm.HOYRE, RETT_FRAM, tvers).hvemViker())
        assertEquals(listOf(Hvem.B), kryss(VENSTRE, Arm.HOYRE, RETT_FRAM, tvers).hvemViker())
        // Har begge det samme skiltet, avgjør svingen som ellers.
        for (skilt in listOf(side, tvers)) assertEquals(listOf(Hvem.A), kryss(VENSTRE, Arm.OVER, RETT_FRAM, skilt).hvemViker())
    }

    @Test
    fun `i et kryss med tre veger har ikke vegen rett fram forrang`() {
        val t = Kryss(alleVeger - Arm.OVER, listOf(Trafikant(Hvem.A, Arm.NEDE, VENSTRE), Trafikant(Hvem.B, Arm.VENSTRE, RETT_FRAM), Trafikant(Hvem.C, Arm.HOYRE, RETT_FRAM)))
        assertEquals(listOf(listOf(Hvem.C), listOf(Hvem.A), listOf(Hvem.B)), assertNotNull(t.rekkefolge()).map { sammen -> sammen.map { it.hvem } })
    }

    @Test
    fun `naar alle venter paa hverandre, finnes det ingen rekkefolge`() {
        // A venter på C fra høyre, C venter på B, og B svinger til venstre foran A.
        val laast = Kryss(alleVeger, listOf(Trafikant(Hvem.A, Arm.NEDE, RETT_FRAM), Trafikant(Hvem.C, Arm.HOYRE, RETT_FRAM), Trafikant(Hvem.B, Arm.OVER, VENSTRE)))
        assertNull(laast.rekkefolge())
    }

    @Test
    fun `hvert skilt staar ved sin egen veg og er vendt mot den som kommer der`() {
        val side = setOf(Arm.NEDE, Arm.OVER)
        for (vikeskilt in listOf(side, alleVeger - side)) {
            val lag = kryss(RETT_FRAM, Arm.VENSTRE, RETT_FRAM, vikeskilt).bilde().tegning.lag
            for (arm in Arm.entries) {
                val skilt = if (arm in vikeskilt) Skilt.VIKEPLIKT else Skilt.FORKJORSVEG
                // Skiltet ligger inne i en gruppe som er dreid slik som vegen, så det er vendt mot den som kommer der.
                val dreid = lag.filterIsInstance<Lag.Gruppe>().single { g -> g.grader == arm.grader && g.lag.any { it is Lag.Gruppe && it.lag == skilt.bilde().tegning.lag } }
                val plata = dreid.lag.filterIsInstance<Lag.Gruppe>().single()
                assertEquals(0.0, plata.grader)
                val (x, y) = plass(arm, plata.x + 50 * plata.skala, plata.y + 50 * plata.skala)
                // Nærmest den som kommer på denne vegen, og godt til side for alle de andre.
                val avstand = Arm.entries.associateWith { a -> plass(a, VEGFELT, 62.0).let { (u, v) -> hypot(x - u, y - v) } }
                assertEquals(arm, avstand.minBy { it.value }.key)
                assertTrue(avstand.filterKeys { it != arm }.values.min() > 1.9 * avstand.getValue(arm), "$arm: $avstand")
            }
        }
    }

    /** Punkter langs sporet, lest ut av pila som blir tegnet. */
    private fun spor(t: Trafikant): List<Pair<Double, Double>> {
        val sti = (svingpil(t.sving, Farge.FORSTE).first() as Lag.Strek).sti
        var x = 0.0
        var y = 0.0
        return Regex("([MVHLQ])([^MVHLQ]*)").findAll(sti).flatMap { del ->
            val (x0, y0) = x to y
            val tall = del.groupValues[2].trim().split(" ").map { it.toDouble() }
            when (del.groupValues[1]) { "V" -> y = tall[0]; "H" -> x = tall[0]; else -> { x = tall[tall.size - 2]; y = tall.last() } }
            when (del.groupValues[1]) {
                "M" -> emptyList()
                "Q" -> (0..30).map { it / 30.0 }.map { s -> (1 - s) * (1 - s) * x0 + 2 * s * (1 - s) * tall[0] + s * s * x to (1 - s) * (1 - s) * y0 + 2 * s * (1 - s) * tall[1] + s * s * y }
                else -> (0..60).map { x0 + (x - x0) * it / 60 to y0 + (y - y0) * it / 60 }
            }
        }.map { (px, py) -> plass(t.fra, px, py) }.toList()
    }

    @Test
    fun `sporene paa tegningen moetes akkurat naar utregningen sier det`() {
        for (fra in Arm.entries - Arm.NEDE) for (din in Sving.entries) for (andres in Sving.entries) {
            val k = kryss(din, fra, andres)
            val (du, a) = k.trafikanter
            val naermest = spor(du).minOf { (x, y) -> spor(a).minOf { (u, v) -> hypot(x - u, y - v) } }
            assertEquals(k.krysser(du, a), naermest < 3, "A $din, B fra $fra $andres: $naermest")
            assertEquals(k.krysser(du, a), k.krysser(a, du))
        }
    }

    @Test
    fun `kryssoppgavene er tydelige og har ett svar`() {
        for (type in listOf("vikepliktTo", "vikepliktAndre", "vikepliktTre")) {
            val lager = checkNotNull(Oppgavetype.med(type)).lager
            val random = Random(5)
            val svar = List(6000) { lager(random) }.groupingBy { it.svar }.eachCount()
            // Ingen svar skal komme så ofte at det lønner seg å gjette.
            assertTrue(svar.values.max() < 6000 * 0.6, "$type: $svar")
            assertTrue(SIST_FRAM !in svar && FORST_FRAM !in svar)
            assertTrue(svar.size >= 3, "$type: $svar")
        }
    }

    // Buss, områder og hinder

    @Test
    fun `bil A viker for bussen bare naar fartsgrensen er 60 eller lavere`() {
        val sett = ConcurrentHashMap<Int, String>()
        hverOppgave(Kategori.TRAFIKK) { o ->
            if ("Bussen skal vike" in (o.form as Svarform.Valg).alternativer) sett[Regex("\\d+").find(o.instruks!!)!!.value.toInt()] = o.svar
        }
        assertEquals(mapOf(30 to true, 40 to true, 50 to true, 60 to true, 70 to false, 80 to false), sett.mapValues { it.value == "Bil A skal vike" }.toSortedMap().toMap())
    }

    @Test
    fun `den som kommer fra et omraade eller har sperringen, viker`() = hverOppgave(Kategori.TRAFIKK) { o ->
        val beskjed = o.instruks.orEmpty()
        when {
            beskjed.startsWith("Bil A kjører ut fra") || beskjed.startsWith("Bil A skal ut fra") || "siden til bil A" in beskjed || "gangfeltet" in beskjed || "vegskulderen" in beskjed -> assertEquals("Bil A skal vike", o.svar)
            beskjed.startsWith("Bil A kjører rett fram") || "siden til bil B" in beskjed -> assertEquals("Bil B skal vike", o.svar)
        }
    }

    // Regler og skilt

    @Test
    fun `alle reglene kan komme, og hver har tre gale svar med forklaring`() {
        val sett = ConcurrentHashMap.newKeySet<String>()
        hverOppgave(Kategori.TRAFIKK) { sett.add(it.sporsmal) }
        for (regel in ENKLE_REGLER + VIDERE_REGLER + FORBI_REGLER + SKILTREGLER) {
            assertTrue(regel.sporsmal in sett, regel.sporsmal)
            assertEquals(3, regel.gale.map { it.first }.toSet().size, regel.sporsmal)
            assertTrue(regel.sporsmal.endsWith("?"), regel.sporsmal)
            for (tekst in listOf(regel.regel, regel.hint2) + regel.gale.map { it.second }) assertTrue(tekst.last() in ".?", tekst)
            assertEquals(regel in SKILTREGLER, regel.bilde != null)
        }
        for (liste in listOf(ENKLE_REGLER, VIDERE_REGLER, FORBI_REGLER)) assertEquals(liste.size, liste.map { it.sporsmal }.toSet().size)
    }

    /** Det riktige svaret skal ikke skille seg ut ved å være lengst eller kortest. */
    @Test
    fun `lengden roper ikke svaret`() {
        for (liste in listOf(ENKLE_REGLER, VIDERE_REGLER, FORBI_REGLER, SKILTREGLER)) {
            val lengst = liste.count { r -> r.gale.all { it.first.length < r.svar.length } }
            val kortest = liste.count { r -> r.gale.all { it.first.length > r.svar.length } }
            assertTrue(lengst <= liste.size * 0.5 && kortest <= liste.size * 0.5, "lengst: $lengst, kortest: $kortest av ${liste.size}")
        }
    }

    @Test
    fun `parkeringstidene er lest riktig av underskiltet`() {
        var antall = 0
        hverOppgave(Kategori.TRAFIKK) { o ->
            val (dag, klokka) = Regex("Det er (\\S+), og klokka er (\\d+)\\. Kan du parkere her\\?").matchEntire(o.sporsmal)?.destructured ?: return@hverOppgave
            val skilt = checkNotNull(o.bilde).beskrivelse.substringAfter("teksten: ")
            val linjer = skilt.removeSuffix(".").split(", ")
            val linje = when (dag) {
                "lørdag" -> linjer.single { it.startsWith("(") }
                "søndag" -> linjer.singleOrNull { it.endsWith("med rødt") }
                else -> linjer.first()
            }
            val tider = linje?.let { Regex("\\d\\d").findAll(it).map { tall -> tall.value.toInt() }.toList() }
            val forbudt = tider != null && klokka.toInt() in tider[0] until tider[1]
            assertEquals(if (forbudt) "Nei, forbudet gjelder nå" else "Ja, forbudet gjelder ikke nå", o.svar, skilt)
            synchronized(this) { antall++ }
        }
        assertTrue(antall > 500)
    }

    @Test
    fun `ingen av de vanlige skiltene betyr det samme`() {
        assertEquals(VANLIGE_SKILT.size, VANLIGE_SKILT.map { it.betydning }.toSet().size)
        // De betyr også noe annet eller mindre enn et annet skilt på lista, så to svar kunne vært riktige.
        for (skilt in listOf(Skilt.FORBUDT_ALLE, Skilt.FORBUDT_MC, Skilt.RUNDKJORING_FARE)) assertFalse(skilt in VANLIGE_SKILT)
    }

    @Test
    fun `beskrivelsen av skiltet roper ikke navnet`() {
        // Bokstavene på skiltet må beskrives, for de er en del av bildet.
        for (skilt in Skilt.entries - setOf(Skilt.STOPP)) assertFalse(skilt.navn.lowercase() in skilt.utseende.lowercase(), skilt.navn)
    }

    @Test
    fun `alle paragrafene har en tittel og en lenke`() {
        for (skilt in Skilt.entries) assertTrue(skilt.hjemmel.kilde.adresse.startsWith("https://lovdata.no/forskrift/2005-10-07-1219/%C2%A7"))
        assertEquals("Trafikkreglene § 7: Vikeplikt", VIKE_HOYRE.kilde.navn)
        assertEquals("lovdata.no/forskrift/1986-03-21-747/§7", VIKE_HOYRE.kilde.lesbarAdresse)
        assertEquals("Trafikkreglene § 7 nr. 2", VIKE_HOYRE.navn)
    }

    @Test
    fun `bare trafikk, muskler og kosthold har svar som er setninger`() = hverOppgave(*Kategori.entries.toTypedArray()) { o ->
        val medTall = "km/t" in o.svar || "Klokka" in o.svar
        when (o.oppgavetype.kategori) {
            Kategori.TRAFIKK -> if (!medTall) assertTrue(o.svarErSetning)
            // Navn på muskler og tall er ikke setninger. Er svaret en setning, er de andre valgene det også.
            Kategori.MUSKLER, Kategori.KOSTHOLD -> (o.form as? Svarform.Valg)?.alternativer.orEmpty().let { valg ->
                assertEquals(if (o.svarErSetning) valg else emptyList(), valg.filterNot { it.first().isLowerCase() })
            }
            else -> assertFalse(o.svarErSetning)
        }
    }

    /** På bildene heter bilene A, B og C, så teksten skal ikke snakke til «deg» som om du satt i en av dem. */
    @Test
    fun `bilene paa vikepliktbildene heter A, B og C`() = hverOppgave(Kategori.TRAFIKK) { o ->
        if (!o.type.startsWith("vikeplikt")) return@hverOppgave
        val bilde = checkNotNull(o.bilde)
        val merker = bilde.tegning.lag.filterIsInstance<Lag.Skrift>().map { it.tekst }.filter { it.length <= 2 }
        assertEquals(listOf("A", "B", "C").take(merker.size), merker)
        val tekster = o.tekster() + bilde.beskrivelse
        for (tekst in tekster) assertFalse(Regex("\\b(du|deg|din|ditt|dine|dere|deres)\\b", RegexOption.IGNORE_CASE) in tekst, tekst)
    }

    // Dagens økt

    @Test
    fun `trafikk er bare med i dagens okt naar man har valgt det`() {
        for (okter in 0..3) {
            assertFalse(Kategori.TRAFIKK in oktfordeling(medTrafikk = false, okter))
            assertEquals(1, oktfordeling(medTrafikk = true, okter)[Kategori.TRAFIKK])
            assertEquals(oktfordeling(false, okter).keys + Kategori.TRAFIKK, oktfordeling(true, okter).keys, "ingen kategori faller ut")
        }

        val dag = java.time.LocalDate.of(2026, 12, 28)
        val skilt = checkNotNull(Oppgavetype.med("skiltBetydning"))
        val feil = Historikk() + Hendelse.Svar(dag, skilt, Utfall.GALT)
        assertTrue(feil.repetisjoner().isEmpty(), "lover ikke å komme tilbake i en økt uten trafikk")
        assertEquals(skilt, feil.repetisjoner(medTrafikk = true).single().type)
        for (froe in 1..20) {
            assertTrue(dagensOkt(feil, dag.plusDays(1), Random(froe)).oppgaver.none { it.oppgavetype.kategori == Kategori.TRAFIKK })
            assertEquals(skilt, dagensOkt(feil, dag.plusDays(1), Random(froe), medTrafikk = true).oppgaver.single { it.oppgavetype.kategori == Kategori.TRAFIKK }.oppgavetype)
        }
    }

    /** Skriver noen av oppgavene til `build/trafikk.html`, så tegningene kan ses på. */
    @Test
    fun `tegningene kan ses i nettleseren`() {
        val random = Random(8)
        val deler = listOf("vikepliktTo" to 8, "vikepliktAndre" to 40, "vikepliktTre" to 8, "skiltRegel" to 8).flatMap { (type, antall) ->
            val lager = checkNotNull(Oppgavetype.med(type)).lager
            generateSequence { lager(random) }.distinctBy { it.noekkel }.take(antall).toList()
        }
        File("build/trafikk.html").writeText(
            """<!doctype html><meta charset="utf-8"><style>body{display:flex;flex-wrap:wrap;gap:8px;font:11px sans-serif;margin:6px}div{width:240px}</style>""" +
                deler.joinToString("") { "<div>${checkNotNull(it.bilde).tegning.svg()}<br>${it.instruks.orEmpty()} ${it.sporsmal}<br><b>${it.svar}</b></div>" },
        )
    }
}
