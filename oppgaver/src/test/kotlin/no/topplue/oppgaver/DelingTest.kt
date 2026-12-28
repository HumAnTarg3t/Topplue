package no.topplue.oppgaver

import java.util.concurrent.ConcurrentHashMap
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DelingTest {
    /** Alle delinger som går opp, også de med 0 i svaret og 0 i rest underveis. */
    private fun hverDeling(sjekk: (Int, Int) -> Unit) = (10..9999).toList().parallelStream().forEach { tall ->
        for (deler in 2..9) if (tall % deler == 0) {
            try {
                sjekk(tall, deler)
            } catch (e: Throwable) {
                throw AssertionError("$tall : $deler. ${e.message}", e)
            }
        }
    }

    private fun Utregning.rad(nr: Int) = (ark.faste + skrevet).filterKeys { it.rad == nr }.toSortedMap(compareBy { it.kolonne })

    private fun Utregning.tall(rad: Int) = rad(rad).values.joinToString("").toInt()

    @Test
    fun `alle delinger ender med riktig oppstilling`() = hverDeling { tall, deler ->
        val tomt = Utregning(deleark(tall, deler))
        val steg = tomt.ark.steg
        assertEquals(steg.sumOf { it.ruter.size }, steg.flatMap { it.ruter }.toSet().size, "to steg bruker samme rute")
        assertTrue(steg.flatMap { it.ruter }.all(tomt::kanSkriveI))
        val u = tomt.fyllUt()
        assertNull(u.feil)
        assertFalse(u.brukteHjelp)
        val lengde = "$tall".length
        val (stykke, svar) = u.rad(0).values.joinToString("").split("=")
        assertEquals("$tall:$deler", stykke)
        assertEquals("${tall / deler}", svar)
        assertEquals(svar, u.svar)

        // Regner etter på en annen måte: Produktene, med plassen de står på, skal bli tallet vi deler.
        assertEquals(2 * svar.length, u.skrevet.keys.maxOf { it.rad })
        var sum = 0
        var forrigeRest = 0
        svar.forEachIndexed { nr, siffer ->
            val kolonne = u.rad(2 * nr + 1).lastKey().kolonne
            val produkt = u.tall(2 * nr + 1)
            assertEquals(siffer.digitToInt() * deler, produkt)
            assertEquals(lengde - svar.length + nr, kolonne)
            sum += "$produkt${"0".repeat(lengde - 1 - kolonne)}".toInt()

            // Tallet over produktet er resten fra før og sifferet rett over i tallet vi deler.
            val over = if (nr == 0) "$tall".take(kolonne + 1).toInt() else u.tall(2 * nr)
            if (nr > 0) {
                assertEquals(10 * forrigeRest + "$tall"[kolonne].digitToInt(), over)
                assertEquals(listOf(kolonne - 1, kolonne), u.rad(2 * nr).keys.map { it.kolonne })
            }
            val rest = u.skrevet.getValue(Rute(2 * nr + 2, kolonne)).digitToInt()
            assertEquals(over - produkt, rest)
            assertTrue(rest < deler)
            forrigeRest = rest
            assertEquals((if (nr == 0) 0 else kolonne - 1)..kolonne, u.streker[2 * nr + 1])
        }
        assertEquals(tall, sum)
        assertEquals(0, forrigeRest)
        assertEquals(svar.length, u.streker.size)
    }

    @Test
    fun `hvert galt tall blir funnet i riktig rute og faar en sann forklaring`() {
        // Samme steg går igjen i mange delinger, så hvert steg prøves bare én gang.
        val sett = ConcurrentHashMap.newKeySet<String>()
        hverDeling { tall, deler ->
            val ark = deleark(tall, deler)
            val riktig by lazy { Utregning(ark).fyllUt() }
            for (steg in ark.steg) {
                val trekkNed = "neste siffer i" in steg.sporsmal
                if (trekkNed && tall % 97 > 4 || !sett.add(steg.sporsmal.substringAfter(". ") + steg.svar + if (trekkNed) steg.tips else "")) continue
                val slutt = steg.ruter.last()
                val hoyeste = if (steg.sporsmal.startsWith("Hva er") && "·" in steg.sporsmal && slutt.kolonne > 0) 99 else 9
                for (gitt in 0..hoyeste) if (gitt != steg.svar) {
                    // En 0 først i svaret gjør at vi ikke vet hvilket steg sifrene hører til.
                    if (steg === ark.steg.first() && gitt == 0) continue
                    val uten = riktig.copy(skrevet = riktig.skrevet - steg.ruter.toSet())
                    val u = uten.skriv(slutt.copy(kolonne = slutt.kolonne - "$gitt".length + 1), "$gitt")
                    val feil = assertNotNull(u.feil, "$gitt i «${steg.sporsmal}» ble ikke funnet")
                    assertEquals("$gitt", feil.ruter.map { u.skrevet[it] }.joinToString(""), steg.sporsmal)
                    assertEquals(slutt, feil.ruter.last())
                    sjekkTegn(feil.forklaring)
                    sjekkLikheter(feil.forklaring)
                    assertTrue(erSann(steg, gitt, feil.forklaring), "«${feil.forklaring}» på $gitt i «${steg.sporsmal}»")
                }
            }
        }
        assertTrue(sett.size > 500, "bare ${sett.size} steg")
    }

    private fun String.finnTall(monster: String): List<Int>? = Regex(monster).find(this)?.destructured?.toList()?.map(String::toInt)

    /** Regner etter det forklaringen sier, ut fra spørsmålet i steget. Ukjente forklaringer er ikke sanne. */
    private fun erSann(steg: Steg, gitt: Int, tekst: String): Boolean {
        steg.sporsmal.finnTall("""ganger går (\d) i (\d+)\?""")?.let { (deler, tall) ->
            return when {
                "for mye" in tekst -> gitt * deler > tall && tekst.startsWith("$gitt ") && tekst.endsWith("mer enn $tall.")
                "0 er for lite" in tekst -> gitt == 0 && tall >= deler
                "for lite" in tekst -> gitt * deler <= tall - deler && tekst.startsWith("$gitt ")
                else -> false
            }
        }
        steg.sporsmal.finnTall("""^Hva er (\d) · (\d)\?""")?.let { (a, b) ->
            if (a * b != steg.svar || !("$a · $b = ${a * b}." in tekst || "$a · $b er ${a * b}, ikke $gitt." in tekst)) return false
            tekst.finnTall("""^(\d+) er (\d+) · (\d+)\.""")?.let { (p, c, d) -> return p == gitt && p == c * d && (c == a || d == b) }
            return when {
                "la sammen" in tekst -> gitt == a + b
                "er tallet du deler" in tekst -> tekst.startsWith("$gitt ")
                else -> "ikke $gitt" in tekst
            }
        }
        steg.sporsmal.finnTall("""^Hva er (\d+) − (\d+)\?""")?.let { (tall, produkt) ->
            tekst.finnTall("""du regnet (\d) − (\d)\.""")?.let { (a, b) -> return a - b == gitt && a == produkt % 10 && b == tall % 10 }
            return tall - produkt == steg.svar && tekst.startsWith("$tall − $produkt er ${steg.svar}, ikke $gitt.")
        }
        return tekst.startsWith("Her skulle du trekke ned ${steg.svar},")
    }

    @Test
    fun `utfylt ark er likt oppstillingen i loesningen`() = hverOppgave(Kategori.MATTE) { o ->
        val ark = o.ark
        assertEquals(o.type == "deleSkriftlig", ark != null)
        if (ark != null) {
            val u = Utregning(ark).fyllUt()
            assertEquals(o.svar, u.svar)
            assertTrue(ark.kolonner <= 11, "for bredt for skjermen")
            val rader = (1..u.skrevet.keys.maxOf { it.rad }).flatMap { nr ->
                val rad = u.rad(nr)
                listOfNotNull(
                    rad.values.joinToString("").padStart(rad.lastKey().kolonne + 1),
                    u.streker[nr]?.let { "-".repeat(it.count()).padStart(it.last + 1) },
                )
            }
            assertEquals(o.losning.oppstilling.drop(1), rader)
        }
    }

    private val tomt = Utregning(deleark(5173, 7))
    private val svar = Rute(0, 7)

    @Test
    fun `stegene foelger metodeguiden`() = assertEquals(
        listOf(
            "5 er mindre enn 7, så vi tar med neste siffer. Hvor mange ganger går 7 i 51?" to 7,
            "Hva er 7 · 7?" to 49, "Hva er 51 − 49?" to 2, "Hva gjør du med neste siffer i 5173?" to 7,
            "Hvor mange ganger går 7 i 27?" to 3,
            "Hva er 3 · 7?" to 21, "Hva er 27 − 21?" to 6, "Hva gjør du med neste siffer i 5173?" to 3,
            "Hvor mange ganger går 7 i 63?" to 9,
            "Hva er 9 · 7?" to 63, "Hva er 63 − 63?" to 0,
        ),
        tomt.ark.steg.map { it.sporsmal to it.svar },
    )

    @Test
    fun `arket roeper ikke hvor mange siffer svaret har`() {
        val a = deleark(1476, 6)
        val b = deleark(9999, 3)
        assertEquals(listOf(a.rader, a.kolonner, a.svarruter.size), listOf(b.rader, b.kolonner, b.svarruter.size))
    }

    @Test
    fun `peker paa den foerste feilen i den rekkefoelgen man regner`() {
        fun forklaring(vararg skrevet: Pair<Rute, String>) = skrevet.fold(tomt.fyllUt()) { u, (rute, tall) -> u.skriv(rute, tall) }.feil!!.forklaring
        assertEquals("8 er for mye. 8 · 7 = 56, og det er mer enn 51.", forklaring(svar to "8", Rute(1, 0) to "56"))
        assertEquals("6 er for lite. 6 · 7 = 42, og 51 − 42 = 9. Det er plass til 7 minst én gang til.", forklaring(svar to "6", Rute(1, 0) to "42"))
        assertEquals("Det ser ut som du la sammen 7 og 7. Her skulle du gange: 7 · 7 = 49.", forklaring(Rute(1, 0) to "14"))
        assertEquals("42 er 6 · 7. Her skulle du regne ut 7 · 7 = 49.", forklaring(Rute(1, 0) to "42", Rute(2, 1) to "9"))
        assertEquals("51 er tallet du deler. Under det skulle du skrive 7 · 7 = 49.", forklaring(Rute(1, 0) to "51"))
        assertEquals("7 · 7 er 49, ikke 48.", forklaring(Rute(1, 0) to "48", Rute(6, 3) to "5"))
        assertContains(forklaring(Rute(2, 1) to "8"), "Det ser ut som du regnet 9 − 1. Men 1 står øverst")
        assertEquals("Her skulle du trekke ned 7, som er neste siffer i 5173.", forklaring(Rute(2, 2) to "3"))
    }

    @Test
    fun `gjetter ikke naar oppsettet er uvanlig`() {
        val bareSvar = tomt.skriv(svar, "739")
        val uvanlige = listOf(
            // Resten og neste siffer står én plass for langt til venstre.
            bareSvar.skriv(Rute(1, 0), "49").skriv(Rute(2, 0), "27"),
            // Kort oppsett uten rader for produktene.
            bareSvar.skriv(Rute(1, 1), "27").skriv(Rute(2, 2), "63").skriv(Rute(3, 3), "0"),
            // Produktet står for langt til høyre, og det er kladdet til høyre på arket.
            bareSvar.skriv(Rute(1, 1), "49").skriv(Rute(4, 6), "123"),
            // Svaret starter med 0, og hvert siffer hører da til et annet steg.
            tomt.skriv(svar, "0739"),
            // Hull i et tall.
            tomt.skriv(Rute(3, 0), "2").skriv(Rute(3, 2), "1"),
        )
        for (u in uvanlige) assertNull(u.feil, "${u.skrevet}")
        // I 4836 : 4 er den første resten 0, og den trenger man ikke å skrive.
        val utenNull = Utregning(deleark(4836, 4)).skriv(Rute(1, 0), "4")
        assertNull(utenNull.skriv(Rute(2, 1), "8").feil)
        assertNull(utenNull.skriv(Rute(2, 0), "8").feil)
        assertNull(utenNull.skriv(Rute(2, 0), "08").feil)
        assertEquals("4 − 4 er 0, ikke 8. Du kan sjekke med pluss: 4 + 0 = 4.", utenNull.skriv(Rute(2, 0), "88").feil!!.forklaring)
    }

    @Test
    fun `hint kommer bare naar man ber om det, og gjelder neste steg`() {
        val galt = tomt.skriv(svar, "7").skriv(Rute(1, 0), "48")
        assertEquals(0, galt.antallHint)
        assertNull(galt.hintsteg)
        assertFalse(galt.brukteHjelp)

        assertEquals("Hva er 7 · 7?", galt.visHint().hintsteg!!.sporsmal)
        assertEquals(Rute(1, 0), galt.visHint().markor)
        assertTrue(galt.visHint().brukteHjelp)
        assertEquals(tomt.ark.steg[0], tomt.visHint().hintsteg)
        assertEquals("Hva er 51 − 49?", tomt.fyllUt(tomt.ark.steg.take(2)).visHint().hintsteg!!.sporsmal)
        assertEquals("Hva er 3 · 7?", tomt.skriv(svar, "73").visHint().hintsteg!!.sporsmal)

        // Hint 2 gjelder samme steg, og hintet står til steget er skrevet ferdig, også om det blir galt.
        val to = galt.visHint().visHint().visHint()
        assertEquals(HINT_PER_STEG, to.antallHint)
        assertEquals(to.hintsteg, to.tast('4').hintsteg)
        assertNull(to.tast('4').tast('8').hintsteg)
        assertEquals(0, to.tast('4').tast('8').antallHint)

        val ferdig = tomt.fyllUt().visHint()
        assertNull(ferdig.hintsteg)
        assertEquals(HINT_PER_STEG, ferdig.antallHint)
        assertEquals(tomt.ark.steg[8], tomt.fyllUt(tomt.ark.steg.filterIndexed { nr, _ -> nr != 8 }).visHint().hintsteg)
    }

    @Test
    fun `man kan skrive, flytte seg og slette fritt`() {
        val u = tomt.skriv(Rute(1, 0), "49")
        assertEquals(Rute(1, 2), u.markor)
        assertEquals(mapOf(Rute(1, 0) to '4'), u.slett().skrevet)
        assertEquals(Rute(1, 1), u.slett().markor)
        assertEquals('8', u.flytt(Rute(1, 1)).tast('8').skrevet[Rute(1, 1)])
        assertEquals(emptyMap(), u.slett().slett().slett().skrevet)
        // Regnestykket kan ikke endres, og markøren går aldri utenfor arket.
        assertEquals(tomt, tomt.flytt(Rute(0, 0)).flytt(Rute(0, 6)).flytt(Rute(-1, 0)).flytt(Rute(9, 0)).slett().tast(',').tast('−'))
        assertEquals(Rute(0, 10), tomt.skriv(svar, "12345").markor)
        assertEquals("1235", tomt.skriv(svar, "12345").svar)
        assertEquals("", tomt.svar)
        assertFalse(tomt.skriv(svar, "739").harMellomregning)
        assertTrue(u.harMellomregning)
    }
}
