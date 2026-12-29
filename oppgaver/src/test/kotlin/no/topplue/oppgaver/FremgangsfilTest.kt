package no.topplue.oppgaver

import java.io.File
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class FremgangsfilTest {
    private val dag = LocalDate.of(2026, 12, 28)
    private val historikk = Historikk(
        listOf(
            Hendelse.NyttNivaa(dag.minusDays(3), Kategori.NORSK, Nivaa.TO),
            Hendelse.Svar(dag.minusDays(3), Oppgavetype.med("potens")!!, Utfall.RIKTIG, "1f2e"),
            Hendelse.Svar(dag, Oppgavetype.med("potens")!!, Utfall.GALT),
            Hendelse.Ovelsesvar(dag, Ovelsestype.UTFALL, Nivaa.EN, true),
            Hendelse.Sudokulost(dag, Sudokustorrelse.NI, 2),
            Hendelse.NyttMerke(dag, Merke.med("forsteOppgave")!!),
        ),
    )

    @Test
    fun `det man lagrer i en fil, kan hentes igjen`() {
        val tekst = historikk.tilFremgangsfil()
        assertEquals(Fremgangsfil(historikk, 0), lesFremgangsfil(tekst))
        // Noen programmer endrer linjeskift, legger til tomme linjer eller setter et usynlig tegn først.
        assertEquals(Fremgangsfil(historikk, 0), lesFremgangsfil("\uFEFF" + tekst.replace("\n", "\r\n") + "\r\n"))
    }

    @Test
    fun `linjer fra en nyere utgave blir talt`() {
        assertEquals(Fremgangsfil(historikk, 2), lesFremgangsfil(historikk.tilFremgangsfil().replace("topplue;1", "topplue;2") + "nytt;2027-01-01\nsvar;2027-01-01;ukjent;RIKTIG\n"))
    }

    @Test
    fun `andre filer blir avvist`() {
        for (tekst in listOf("", "\n\n", "Handleliste\nmelk\n", "topplue;1\n", "topplue;1\ntull\n", historikk.tilFremgangsfil().substringAfter("\n"), "\u0000\uFFFD\uFFFD")) assertNull(lesFremgangsfil(tekst), tekst)
    }

    @Test
    fun `filen sier ingenting om hvem man er, bare det som staar i historikken`() {
        assertEquals("topplue;1", historikk.tilFremgangsfil().lines().first())
        assertEquals(historikk.hendelser.map { it.tilLinje() }, historikk.tilFremgangsfil().lines().drop(1).dropLast(1))
    }

    @Test
    fun `sammendraget sier hva som er i filen`() {
        assertEquals("2 svar og 1 merke, sist brukt 28. desember 2026", historikk.sammendrag())
        assertEquals("0 svar og 0 merker, sist brukt 28. desember 2026", Historikk(listOf(Hendelse.Oktferdig(dag))).sammendrag())
        assertEquals("ingenting", Historikk().sammendrag())
    }

    @Test
    fun `det som hentes, tar plassen til det gamle, og nye svar kommer etter`() {
        val mappe = kotlin.io.path.createTempDirectory("fremgang").toFile()
        try {
            val fil = File(mappe, "historikk.txt")
            val lager = Historikkfil(fil)
            lager.leggTil(listOf(Hendelse.Oktferdig(dag)))
            lager.erstatt(historikk)
            assertEquals(historikk, lager.les())
            lager.leggTil(listOf(Hendelse.Oktferdig(dag)))
            assertEquals(historikk + Hendelse.Oktferdig(dag), Historikkfil(fil).les())
            assertEquals(listOf("historikk.txt"), assertNotNull(mappe.list()).toList(), "ingen rester ligger igjen")
        } finally {
            mappe.deleteRecursively()
        }
        assertFalse(mappe.exists())
    }
}
