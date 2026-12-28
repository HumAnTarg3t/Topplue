package no.topplue.oppgaver

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BevegelseTest {
    private val alle = Nivaa.entries.flatMap { nivaa -> Ovelsestype.entries.map { it.paa(nivaa) } }

    private fun Ovelse.tekster() = steg + husk + lettere + STOPPREGEL + STOPPREGEL_KORT

    private fun likt(ventet: Double, faktisk: Double, hva: String, slingring: Double = 0.1) =
        assertTrue(abs(ventet - faktisk) <= slingring, "$hva: ventet $ventet, fikk $faktisk")

    @Test
    fun `hvert nivaa har de fem ovelsene med antallet fra planen`() {
        fun antall(type: Ovelsestype) = Nivaa.entries.map { type.paa(it).mengde }
        assertEquals(listOf("5 ganger", "10 ganger", "15 ganger"), antall(Ovelsestype.KNEBOY))
        assertEquals(listOf("5 ganger", "5 ganger", "5 ganger"), antall(Ovelsestype.ARMHEVINGER))
        assertEquals(listOf("10 ganger", "15 ganger", "20 ganger"), antall(Ovelsestype.TAAHEV))
        assertEquals(listOf("3 ganger på hvert bein", "5 ganger på hvert bein", "8 ganger på hvert bein"), antall(Ovelsestype.UTFALL))
        assertEquals(listOf("3 rolige pust på hvert bein", "6 rolige pust på hvert bein", "3 rolige pust på hvert bein"), antall(Ovelsestype.ETT_BEIN))
        assertEquals("1 gang på hvert bein", Telling.GANGER_PER_BEIN.tekst(1))
    }

    @Test
    fun `tekstene er korte, hele setninger uten ord om kropp og vekt`() {
        val forbudt = Regex("""\b(vekt\w*|kalori\w*|slank\w*|fett\w*|kilo\w*|tynn\w*|tykk\w*|forbrenn\w*|sterkere|riktig|galt|feil|sekund\w*|minutt\w*|push.?up\w*)\b""", RegexOption.IGNORE_CASE)
        for (ovelse in alle) {
            assertEquals(3, ovelse.steg.size, ovelse.navn)
            for (tekst in ovelse.tekster()) {
                sjekkTegn(tekst)
                assertTrue(tekst.endsWith(".") && tekst.first().isUpperCase(), tekst)
                assertFalse(forbudt.containsMatchIn(tekst), tekst)
            }
            for (steg in ovelse.steg) assertTrue(steg.length <= 95, "${steg.length}: $steg")
        }
    }

    @Test
    fun `lukkede oyne er bare paa nivaa 3, og alltid ved en vegg`() {
        for (nivaa in Nivaa.entries) {
            val ovelse = Ovelsestype.ETT_BEIN.paa(nivaa)
            val lukket = nivaa == Nivaa.TRE
            assertEquals(lukket, "Lukk øynene" in ovelse.steg[1])
            assertEquals(lukket, ovelse.tegning.slutt.lukkedeOyne)
            assertFalse(ovelse.tegning.start.lukkedeOyne)
            assertTrue("vegg" in ovelse.steg[0] && ovelse.tegning.vegg != null)
        }
        assertTrue(alle.filter { it.type != Ovelsestype.ETT_BEIN }.none { it.tegning.slutt.lukkedeOyne })
    }

    @Test
    fun `runden husker hva man gjorde, og aa hoppe over er greit`() {
        var runde = Bevegelsesrunde(Nivaa.TO)
        assertEquals(1, runde.nummer)
        assertEquals("Knebøy", runde.ovelse.navn)
        runde = runde.gjort().hoppOver()
        assertEquals(3, runde.nummer)
        assertEquals("Tåhev", runde.ovelse.navn)
        assertEquals(listOf(Ovelsestype.KNEBOY), runde.avslutt().gjorte.map { it.type })
        assertTrue(runde.avslutt().ferdig && !runde.ferdig)
        runde = runde.gjort().gjort().hoppOver()
        assertTrue(runde.ferdig)
        assertEquals(listOf(Ovelsestype.KNEBOY, Ovelsestype.TAAHEV, Ovelsestype.UTFALL), runde.gjorte.map { it.type })
        assertEquals(runde, runde.gjort())
        val hoppet = generateSequence(Bevegelsesrunde(Nivaa.EN)) { it.hoppOver() }.first { it.ferdig }
        assertTrue(hoppet.gjorte.isEmpty())
    }

    @Test
    fun `kroppen i tegningene har samme maal i alle stillinger`() {
        for (ovelse in alle) for (stilling in listOf(ovelse.tegning.start, ovelse.tegning.slutt)) {
            val navn = ovelse.navn
            likt(KROPP, (stilling.skulder - stilling.hofte).lengde, "$navn, rygg")
            likt(12.0, (stilling.hode - stilling.skulder).lengde, "$navn, nakke")
            likt(1.0, stilling.ansikt.lengde, "$navn, ansikt")
            assertEquals(stilling.skulder, stilling.arm.feste)
            likt(OVERARM, (stilling.arm.ledd - stilling.arm.feste).lengde, "$navn, overarm")
            likt(UNDERARM, (stilling.arm.ende - stilling.arm.ledd).lengde, "$navn, underarm")
            assertEquals(stilling.bein.size, stilling.taer.size)
            for ((bein, taa) in stilling.bein.zip(stilling.taer)) {
                assertEquals(stilling.hofte, bein.feste)
                likt(LAAR, (bein.ledd - bein.feste).lengde, "$navn, lår")
                likt(LEGG, (bein.ende - bein.ledd).lengde, "$navn, legg")
                likt(FOT, (taa - bein.ende).lengde, "$navn, fot")
            }
            for (punkt in stilling.punkter) assertTrue(punkt.y >= PAA_GULVET - 0.01, "$navn: $punkt er under gulvet")
            assertTrue(stilling.hode.y >= HODERADIUS, "$navn: hodet er under gulvet")
            ovelse.tegning.vegg?.let { vegg ->
                assertTrue(stilling.punkter.all { it.x <= vegg + 0.01 } && stilling.hode.x + HODERADIUS <= vegg, "$navn: går gjennom veggen")
            }
        }
    }

    @Test
    fun `kneet bikker aldri feil vei`() {
        for (ovelse in alle) for (stilling in listOf(ovelse.tegning.start, ovelse.tegning.slutt)) for (bein in stilling.bein) {
            val laar = bein.ledd - bein.feste
            val legg = bein.ende - bein.ledd
            // Kryssproduktet er negativt når leggen går bakover fra låret på en som ser mot høyre.
            assertTrue(laar.x * legg.y - laar.y * legg.x <= 0.01, "${ovelse.navn}: $bein")
        }
    }

    @Test
    fun `det som staar paa gulvet eller veggen, staar stille`() {
        for (ovelse in alle) {
            val (start, slutt) = ovelse.tegning
            if (ovelse.type == Ovelsestype.ETT_BEIN) {
                assertEquals(start.taer.last(), slutt.taer.last())
                assertTrue(slutt.taer.first().y > PAA_GULVET + 3, "foten er løftet")
            } else if (ovelse.navn != "Armhevinger på knærne") {
                assertEquals(start.taer, slutt.taer, ovelse.navn)
            } else {
                assertEquals(start.bein.single().ledd, slutt.bein.single().ledd)
            }
            if (ovelse.type == Ovelsestype.ARMHEVINGER) {
                assertEquals(start.arm.ende, slutt.arm.ende)
                likt(ovelse.tegning.vegg ?: start.skulder.x, start.arm.ende.x, "${ovelse.navn}, hånda", 1.0)
            }
        }
    }

    @Test
    fun `tegningene viser det teksten sier`() {
        for (nivaa in Nivaa.entries) {
            // Strak kropp: hofta ligger på linja fra beinet til skulderen.
            val armheving = Ovelsestype.ARMHEVINGER.paa(nivaa)
            for (s in listOf(armheving.tegning.start, armheving.tegning.slutt)) {
                val fra = if (nivaa == Nivaa.TO) s.bein.single().ledd else s.bein.single().ende
                likt((s.skulder - fra).lengde, (s.hofte - fra).lengde + KROPP, "${armheving.navn}, strak kropp", 0.05)
            }
            val kneboy = Ovelsestype.KNEBOY.paa(nivaa).tegning.slutt
            likt(kneboy.bein.single().ledd.y, kneboy.hofte.y, "rumpa er på høyde med knærne", 5.0)
            val taahev = Ovelsestype.TAAHEV.paa(nivaa).tegning
            assertTrue(taahev.slutt.bein.single().ende.y > taahev.start.bein.single().ende.y + 7, "hælen er løftet")
            val (bakerst, fremst) = Ovelsestype.UTFALL.paa(nivaa).tegning.slutt.bein
            assertTrue(bakerst.ledd.y in PAA_GULVET + 1..10.0, "det bakerste kneet er nær gulvet: ${bakerst.ledd}")
            assertTrue(fremst.ledd.x in fremst.ende.x - 1..fremst.ende.x + FOT, "det fremste kneet er over foten: ${fremst.ledd}")
        }
    }

    @Test
    fun `pila peker den veien kroppen beveger seg`() {
        for (ovelse in alle) {
            val (start, slutt, pil) = ovelse.tegning
            val flytting = if (ovelse.type == Ovelsestype.ETT_BEIN) slutt.bein.first().ende - start.bein.first().ende else slutt.skulder - start.skulder
            val retning = pil.second - pil.first
            assertTrue(flytting.x * retning.x + flytting.y * retning.y > 0, ovelse.navn)
        }
    }
}
