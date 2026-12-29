package no.topplue.oppgaver

import java.time.LocalDate
import java.time.Year
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.IsoFields
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Regner ut svarene på nytt fra teksten i spørsmålet, med kalenderen i Java som fasit. */
class KalenderTest {
    private val norsk = Locale.forLanguageTag("nb-NO")
    private val dato = """(\d+)\. (\p{L}+)(?: (\d{4}))?"""
    private fun LocalDate.ukedag() = dayOfWeek.getDisplayName(TextStyle.FULL, norsk)
    private fun maaned(navn: String) = MAANEDER.indexOf(navn.lowercase()) + 1
    private fun MatchResult.dag(gruppe: Int, aar: Int = 2025) =
        LocalDate.of(groupValues[gruppe + 2].ifEmpty { "$aar" }.toInt(), maaned(groupValues[gruppe + 1]), groupValues[gruppe].toInt())
    private fun LocalDate.tekst(medAar: Boolean = false) = "$dayOfMonth. ${MAANEDER[monthValue - 1]}" + if (medAar) " $year" else ""

    private fun fasit(o: Oppgave): String {
        fun treff(regel: String) = checkNotNull(Regex(regel).matchEntire(o.sporsmal)) { "Ukjent spørsmål: ${o.sporsmal}" }
        return when (o.type) {
            "dagerIMaaned" -> treff("""Hvor mange dager har (\p{L}+)(?: i et (skuddår|vanlig år))?\?""").groupValues.let { (_, m, aar) ->
                assertEquals(m == "februar", aar.isNotEmpty())
                "${LocalDate.of(if (aar == "skuddår") 2028 else 2026, maaned(m), 1).lengthOfMonth()}"
            }
            "datoMedTall" -> if ("med tall" in o.sporsmal) {
                treff("Hvordan skriver vi $dato med tall\\?").dag(1).let { "%02d.%02d.%d".format(it.dayOfMonth, it.monthValue, it.year) }
            } else {
                treff("""Hvilken dato er (\d\d)\.(\d\d)\.(\d{4})\?""").groupValues.let { (_, d, m, y) -> LocalDate.of(y.toInt(), m.toInt(), d.toInt()).tekst(medAar = true) }
            }
            "kalenderblad" -> {
                val (navn, aar) = Regex("""Kalenderen for (\p{L}+) (\d{4})\.""").find(o.bilde!!.beskrivelse)!!.destructured
                val dager = LocalDate.of(aar.toInt(), maaned(navn), 1).let { f -> List(f.lengthOfMonth()) { f.plusDays(it.toLong()) } }
                when {
                    "ukedag" in o.sporsmal -> treff("Hvilken ukedag er $dato\\?").dag(1, aar.toInt()).also { assertTrue(it in dager) }.ukedag()
                    "dato" in o.sporsmal -> treff("""Hvilken dato er den (\p{L}+) (\p{L}+)en i $navn\?""").groupValues.let { (_, nr, dag) ->
                        "${dager.filter { it.ukedag() == dag }[listOf("første", "andre", "tredje", "fjerde").indexOf(nr)].dayOfMonth}"
                    }
                    else -> treff("""Hvor mange (\p{L}+)er er det i $navn $aar\?""").groupValues[1].let { dag -> "${dager.count { it.ukedag() == dag }}" }
                }
            }
            "ukerOgDager" -> if ("hele" in o.sporsmal) {
                "${treff("""Hvor mange hele uker er det i (\d+) dager\?""").groupValues[1].toInt() / 7}"
            } else {
                treff("""Hvor mange dager er (\d+) uker og (\d+) dag(?:er)?\?""").destructured.let { (u, d) -> "${u.toInt() * 7 + d.toInt()}" }
            }
            "datoFram" -> treff("""Hvilken dato er (\d+) dager etter $dato\?""").let { it.dag(2).plusDays(it.groupValues[1].toLong()).tekst() }
            "skuddaar", "skuddaarHundre" -> {
                val ikke = "ikke" in o.sporsmal
                (o.form as Svarform.Valg).alternativer.single { Year.isLeap(it.toLong()) != ikke }
            }
            "ukedagIMaaned" -> treff("""$dato er en (\p{L}+)\. Hvilken ukedag er $dato\?""").let { m ->
                val fra = generateSequence(LocalDate.of(2025, maaned(m.groupValues[2]), m.groupValues[1].toInt())) { it.plusYears(1) }.first { it.ukedag() == m.groupValues[4] }
                assertTrue(m.groupValues[2] == m.groupValues[6])
                fra.plusDays(m.groupValues[5].toLong() - m.groupValues[1].toLong()).ukedag()
            }
            "ukenummer" -> treff("""Mandag $dato er i uke (\d+)\. Hvilken uke er $dato i\?""").let { m ->
                val fra = m.dag(1)
                assertEquals("mandag", fra.ukedag())
                assertEquals(m.groupValues[4].toInt(), fra.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR))
                "${m.dag(5, fra.year).get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}"
            }
            "dagerMellom" -> treff("""Hvor mange dager er det fra $dato til $dato\?""").let { m ->
                val til = m.dag(4)
                // Uten årstall skal svaret være det samme hvert år.
                if (m.groupValues[6].isEmpty()) assertTrue(maaned(m.groupValues[2]) > 2)
                "${ChronoUnit.DAYS.between(m.dag(1, til.year), til)}"
            }
            "ukeEn" -> treff("""1\. januar (\d{4}) er en (\p{L}+)\. Hvilken dato er mandag i uke 1\?""").destructured.let { (aar, dag) ->
                assertEquals(LocalDate.of(aar.toInt(), 1, 1).ukedag(), dag)
                LocalDate.of(aar.toInt(), 1, 4).with(IsoFields.WEEK_OF_WEEK_BASED_YEAR, 1).with(java.time.DayOfWeek.MONDAY).tekst()
            }
            "ukedagNesteAar" -> treff("""$dato er en (\p{L}+)\. Hvilken ukedag er $dato\?""").let { m ->
                assertEquals(m.dag(1).ukedag(), m.groupValues[4])
                assertEquals(m.dag(1).plusYears(1), m.dag(5))
                m.dag(5).ukedag()
            }
            else -> error("Ukjent type ${o.type}")
        }
    }

    @Test
    fun `svaret stemmer med kalenderen`() = hverOppgave(Kategori.KALENDER) { o -> assertEquals(fasit(o), o.svar) }

    /** «Den dagen er en fredag» og «Mars har 31 dager» må stemme hver gang det står i en forklaring. */
    @Test
    fun `paastander om ukedager og lengden paa maanedene stemmer`() = hverOppgave(Kategori.KALENDER) { o ->
        for (tekst in o.tekster()) {
            for (m in Regex("(?i)(${MAANEDER.joinToString("|")}) har (\\d+) dager").findAll(tekst)) {
                val lengder = listOf(2027, 2028).map { LocalDate.of(it, maaned(m.groupValues[1]), 1).lengthOfMonth() }
                assertTrue(m.groupValues[2].toInt() in lengder, tekst)
                Regex("""(\d{4}) er (ikke )?et skuddår""").find(tekst)?.let { s -> assertEquals(Year.isLeap(s.groupValues[1].toLong()), s.groupValues[2].isEmpty(), tekst) }
            }
            for (m in Regex("$dato er en (\\p{L}+dag)").findAll(tekst)) if (m.groupValues[3].isNotEmpty()) assertEquals(m.dag(1).ukedag(), m.groupValues[4], tekst)
            for (m in Regex("""(\d{4}) kan deles på (\d+)""").findAll(tekst)) assertEquals(0, m.groupValues[1].toInt() % m.groupValues[2].toInt(), tekst)
        }
    }

    @Test
    fun `kalenderbladet har alle dagene i riktig kolonne, og viser ikke svaret`() = hverOppgave(Kategori.KALENDER) { o ->
        if (o.type != "kalenderblad") return@hverOppgave
        val skrift = o.bilde!!.tegning.lag.filterIsInstance<Lag.Skrift>()
        val kolonner = skrift.filter { it.tekst in setOf("ma", "ti", "on", "to", "fr", "lø", "sø") }.associate { it.x to it.tekst }
        val (navn, aar) = Regex("""(\p{L}+) (\d{4})""").matchEntire(skrift.first().tekst)!!.destructured
        val dager = skrift.filter { it.tekst.toIntOrNull() != null }
        assertEquals((1..LocalDate.of(aar.toInt(), maaned(navn), 1).lengthOfMonth()).toList(), dager.map { it.tekst.toInt() })
        for (d in dager) {
            assertEquals(LocalDate.of(aar.toInt(), maaned(navn), d.tekst.toInt()).ukedag().take(2), kolonner[d.x])
            assertTrue(d.y < 196 && d.x < o.bilde.tegning.bredde)
        }
        assertEquals(dager.size, dager.map { it.x to it.y }.toSet().size)
    }

    @Test
    fun `skuddaarsoppgavene kan ikke loses ved aa se etter et partall`() = hverOppgave(Kategori.KALENDER) { o ->
        if (o.type == "skuddaar") assertEquals(2, o.kjenteFeil.count { it.svar.toInt() % 2 == 0 })
    }

    @Test
    fun `forklarer det man ofte gjor feil`() {
        val byttet = finn(Kategori.KALENDER, Nivaa.EN) { it.sporsmal == "Hvilken dato er 03.11.2027?" }
        assertContains(byttet.forklaringPaa("11. mars 2027"), "dagen først")
        val uker = finn(Kategori.KALENDER, Nivaa.TO) { it.sporsmal == "Hvor mange dager er 3 uker og 2 dager?" }
        assertEquals(listOf("3 · 7 = 21", "21 + 2 = 23"), uker.losning.linjer.map { it.regning })
        assertContains(uker.forklaringPaa("17"), "Helga")
        val femtende = finn(Kategori.KALENDER, Nivaa.TRE) { it.sporsmal == "17. mai 2026 er en søndag. Hvilken ukedag er 17. mai 2027?" }
        assertEquals("mandag", femtende.svar)
        assertEquals("365 − 364 = 1", femtende.losning.linjer.first().regning)
        // 1. januar 2027 er en fredag, så uke 1 begynner først 4. januar.
        assertEquals("4. januar", finn(Kategori.KALENDER, Nivaa.TRE) { it.sporsmal.startsWith("1. januar 2027") && it.type == "ukeEn" }.svar)
        assertEquals("29. desember", finn(Kategori.KALENDER, Nivaa.TRE) { it.sporsmal.startsWith("1. januar 2026") && it.type == "ukeEn" }.svar)
        assertEquals(53, LocalDate.of(2027, 1, 1).uke)
    }
}
