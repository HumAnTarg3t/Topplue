package no.topplue.oppgaver

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Regner ut svarene på nytt fra teksten eleven ser, uten å bruke koden som laget oppgaven. */
class MaalTest {
    private val navn = mapOf(
        "millimeter" to "mm", "centimeter" to "cm", "desimeter" to "dm", "meter" to "m", "kilometer" to "km", "mil" to "mil",
        "gram" to "g", "hektogram" to "hg", "kilogram" to "kg", "milliliter" to "ml", "centiliter" to "cl", "desiliter" to "dl", "liter" to "l",
        "sekunder" to "s", "minutter" to "min", "minutt" to "min", "timer" to "timer", "time" to "time", "døgn" to "døgn",
    )
    private val timeord = listOf("tolv", "ett", "to", "tre", "fire", "fem", "seks", "sju", "åtte", "ni", "ti", "elleve")

    /** Klokkeslettene i ord, skrevet ut for hånd. T er timen som var, og N er den neste. */
    private val medOrd = listOf(
        "T", "fem over T", "ti over T", "kvart over T", "ti på halv N", "fem på halv N", "halv N",
        "fem over halv N", "ti over halv N", "kvart på N", "ti på N", "fem på N",
    )

    private fun hver(type: String, antall: Int = 3000, sjekk: (Oppgave) -> Unit) {
        val random = Random(18)
        val lager = Oppgavetype.alle.single { it.id == type }.lager
        repeat(antall) {
            val oppgave = lager(random)
            try {
                sjekk(oppgave)
            } catch (e: Throwable) {
                throw AssertionError("$type: ${oppgave.sporsmal} Svar: ${oppgave.svar}. ${e.message}", e)
            }
        }
    }

    private fun minutter(klokkeslett: String): Int = klokkeslett.split(".").let { (t, m) -> t.toInt() * 60 + m.toInt() }
    private fun ord(minutter: Int): String {
        val time = minutter / 60
        return medOrd[minutter % 60 / 5].replace("T", timeord[time % 12]).replace("N", timeord[(time + 1) % 12])
    }

    private fun varighet(tekst: String): Int =
        (Regex("(\\d+) time").find(tekst)?.groupValues?.get(1)?.toInt() ?: 0) * 60 + (Regex("(\\d+) minutter").find(tekst)?.groupValues?.get(1)?.toInt() ?: 0)

    /** Leser av tegningen: minutter etter klokka tolv, funnet av vinklene på viserne. */
    private fun lesAv(bilde: Bilde): Int {
        fun lengdeOgVinkel(strek: Lag.Strek): Pair<Double, Double> {
            val (x1, y1, x2, y2) = Regex("-?\\d+(\\.\\d+)?").findAll(strek.sti).map { it.value.toDouble() }.toList()
            assertTrue(Math.hypot(x1 - 100, y1 - 100) < 0.1, "Viseren må begynne i midten")
            return Math.hypot(x2 - 100, y2 - 100) to (atan2(x2 - 100, 100 - y2) * 180 / PI).mod(360.0)
        }
        val (kort, lang) = bilde.tegning.lag.filterIsInstance<Lag.Strek>().takeLast(2).map(::lengdeOgVinkel).sortedBy { it.first }
        val minutt = (lang.second / 6).roundToInt() % 60
        val time = ((kort.second - minutt / 2.0) / 30).roundToInt().mod(12)
        assertEquals((time * 30 + minutt / 2.0), kort.second, 0.2, "Den korte viseren står ikke riktig")
        return time * 60 + minutt
    }

    /** Leser av beskrivelsen, som er det den som ikke ser bildet, får høre. */
    private fun lesAv(tekst: String): Int {
        val minutt = Regex("lange (?:viseren peker )?på (\\d+)").find(tekst)!!.groupValues[1].toInt() % 12 * 5
        val time = Regex("korte viseren (?:peker )?(?:på|(?:midt )?mellom) (\\d+)").find(tekst)!!.groupValues[1].toInt() % 12
        assertEquals(minutt != 0, "mellom" in tekst, tekst)
        return time * 60 + minutt
    }

    @Test
    fun `alle svar med enheter stemmer med en egen tabell`() {
        for (type in listOf("lengde", "masseOgVolum", "timerOgMinutter", "lengdeMedKomma", "masseOgVolumMedKomma", "toEnheter", "timerMedKomma")) hver(type) { o ->
            val (til, mengde) = Regex("Hvor mange (\\p{L}+) er (.+)\\?").matchEntire(o.sporsmal)!!.destructured
            val deler = mengde.split(" og ").map { del ->
                val (tall, enhet) = Regex("([\\d,\u00A0]+) (\\p{L}+)").matchEntire(del)!!.destructured
                regnUt(tall) * ENHETER.getValue(navn[enhet] ?: enhet)
            }
            val hva = ENHETER.getValue(navn.getValue(til))
            val riktig = deler.reduce { a, b -> a + b }
            assertEquals(riktig, regnUt(o.svar) * hva)
            for (feil in o.kjenteFeil) assertNotEquals(riktig, regnUt(feil.svar) * hva)
            // «Det er 60» og «1 m = 100 cm» i forklaringene.
            for (tekst in o.tekster()) for (treff in Regex("(?<![·+−:] )\\b(\\d+ \\p{L}+) = (\\d+ \\p{L}+)\\b(?! [·+−:])").findAll(tekst)) {
                val (a, b) = treff.destructured
                assertEquals(regnUt(a), regnUt(b), tekst)
            }
        }
    }

    @Test
    fun `viserne, beskrivelsen og svaret viser samme klokkeslett`() {
        hver("klokka") { o ->
            assertEquals(lesAv(o.bilde!!), lesAv(o.bilde.beskrivelse))
            assertEquals(ord(lesAv(o.bilde)), o.svar)
            for (feil in o.kjenteFeil) assertEquals(feil.svar, ord(lesAv(feil.forklaring)), feil.forklaring)
        }
        hver("viserTilDigital") { o ->
            assertEquals(lesAv(o.bilde!!), minutter(o.svar) % 720)
            assertEquals(lesAv(o.bilde), lesAv(o.bilde.beskrivelse))
            val naar = Regex("tatt (om \\p{L}+)").find(o.sporsmal)!!.groupValues[1]
            assertTrue(minutter(o.svar) / 60 in TIDER.getValue(naar), naar)
            for (feil in o.kjenteFeil) if (lesAv(o.bilde) == minutter(feil.svar) % 720) assertTrue(minutter(feil.svar) / 60 !in TIDER.getValue(naar), naar)
        }
        hver("digitalTilViser") { o ->
            val tid = minutter(Regex("\\d\\d\\.\\d\\d").find(o.sporsmal)!!.value) % 720
            assertEquals(o.valgbilder.keys, (o.form as Svarform.Valg).alternativer.toSet())
            for ((tekst, bilde) in o.valgbilder) {
                assertEquals(lesAv(tekst), lesAv(bilde))
                assertEquals(tekst == o.svar, lesAv(bilde) == tid, tekst)
            }
        }
    }

    @Test
    fun `digital klokke med ord stemmer begge veier`() = hver("digitalklokke") { o ->
        val spurt = Regex("viser (\\d\\d\\.\\d\\d)\\.").find(o.sporsmal)?.groupValues?.get(1)
        if (spurt != null) {
            assertEquals(ord(minutter(spurt)), o.svar)
            for (feil in o.kjenteFeil) assertNotEquals(ord(minutter(spurt)), feil.svar)
        } else {
            val (sagt, naar) = Regex("Klokka er (.+) (om \\p{L}+)\\. .*").matchEntire(o.sporsmal)!!.destructured
            fun passer(svar: String) = ord(minutter(svar)) == sagt && minutter(svar) / 60 in TIDER.getValue(naar)
            assertTrue(passer(o.svar))
            for (feil in o.kjenteFeil) assertTrue(!passer(feil.svar), feil.svar)
        }
        for (feil in o.kjenteFeil) Regex("(\\p{L}[\\p{L} ]+) er kl\\. (\\d\\d\\.\\d\\d)").find(feil.forklaring)?.let {
            assertEquals(ord(minutter(it.groupValues[2])), it.groupValues[1].lowercase())
        }
    }

    @Test
    fun `tid fram og tid mellom stemmer, og stegene henger sammen`() {
        fun steg(o: Oppgave, fra: Int, til: Int) {
            val steg = o.losning.linjer.mapNotNull { Regex("kl\\. (\\S+) → kl\\. (\\S+)").matchEntire(it.regning)?.destructured?.let { (a, b) -> Triple(minutter(a), minutter(b), it.forklaring!!) } }
            assertEquals(fra, steg.first().first)
            assertEquals(til, steg.last().second)
            for ((a, b) in steg.zipWithNext()) assertEquals(a.second, b.first)
            for ((a, b, forklaring) in steg) assertEquals(b - a, varighet(forklaring), forklaring)
        }
        hver("tidFram") { o ->
            val fra = minutter(Regex("kl\\. (\\d\\d\\.\\d\\d)").find(o.sporsmal)!!.groupValues[1])
            assertEquals(fra + varighet(o.sporsmal.substringAfter(" og ")), minutter(o.svar))
            assertTrue(minutter(o.svar) < 24 * 60)
            steg(o, fra, minutter(o.svar))
        }
        hver("tidMellom") { o ->
            val (fra, til) = Regex("kl\\. (\\d\\d\\.\\d\\d)").findAll(o.sporsmal).map { minutter(it.groupValues[1]) }.toList()
            assertEquals(til - fra, varighet(o.svar))
            for (feil in o.kjenteFeil) assertNotEquals(til - fra, varighet(feil.svar), feil.svar)
            steg(o, fra, til)
        }
    }

    @Test
    fun `for eller faar forklares med fikk`() {
        assertEquals(22, FOR_ELLER_FAAR.count { it[1] == "får" })
        assertEquals(22, FOR_ELLER_FAAR.count { it[1] == "for" })
        val takk = finn(Kategori.NORSK, Nivaa.TO) { it.sporsmal == "Takk ___ maten." }
        assertEquals("«Får» er en form av verbet «å få». Da måtte vi også kunne si «Takk fikk maten», og det går ikke.", takk.forklaringPaa("får"))
        val sykkel = finn(Kategori.NORSK, Nivaa.TO) { it.sporsmal == "Hun ___ ny sykkel." }
        assertEquals("Bytt ut ordet med «fikk»: «Hun fikk ny sykkel.» Det går bra, så det er verbet «å få» som mangler.", sykkel.forklaringPaa("for"))
    }

    private companion object {
        /** Timene som uten tvil hører til hver del av døgnet. */
        val TIDER = mapOf("om morgenen" to 6..8, "om formiddagen" to 9..11, "om ettermiddagen" to 12..17, "om kvelden" to 18..23, "om natta" to 0..5)
    }
}
