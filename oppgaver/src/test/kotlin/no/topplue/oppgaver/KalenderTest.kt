package no.topplue.oppgaver

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Year
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.IsoFields
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random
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

    /** Den første søndagen etter den første fullmånen fra og med 21. mars, med metoden til Gauss. */
    private fun paaske(aar: Int): LocalDate {
        val (a, b, c) = Triple(aar % 19, aar % 4, aar % 7)
        val k = aar / 100
        val m = (15 - (13 + 8 * k) / 25 + k - k / 4) % 30
        val n = (4 + k - k / 4) % 7
        val d = (19 * a + m) % 30
        val e = (2 * b + 4 * c + 6 * d + n) % 7
        val dager = if (d == 29 && e == 6 || d == 28 && e == 6 && a > 10) 22 + d + e - 7 else 22 + d + e
        return LocalDate.of(aar, 3, 1).plusDays(dager - 1L)
    }

    private fun LocalDate.neste(dag: DayOfWeek, nr: Int): LocalDate = generateSequence(plusDays(1)) { it.plusDays(1) }.filter { it.dayOfWeek == dag }.elementAt(nr - 1)
    private fun LocalDate.forrige(dag: DayOfWeek): LocalDate = generateSequence(minusDays(1)) { it.minusDays(1) }.first { it.dayOfWeek == dag }

    /** Dagene slik de står i helligdagsfredloven § 2 og loven om 1. og 17. mai. */
    private fun rode(aar: Int): Map<String, LocalDate> = paaske(aar).let { p ->
        val pinse = p.neste(DayOfWeek.SUNDAY, 7)
        mapOf(
            "nyttårsdag" to LocalDate.of(aar, 1, 1), "1. mai" to LocalDate.of(aar, 5, 1), "17. mai" to LocalDate.of(aar, 5, 17),
            "1. juledag" to LocalDate.of(aar, 12, 25), "2. juledag" to LocalDate.of(aar, 12, 26),
            "skjærtorsdag" to p.forrige(DayOfWeek.THURSDAY), "langfredag" to p.forrige(DayOfWeek.FRIDAY), "1. påskedag" to p, "2. påskedag" to p.neste(DayOfWeek.MONDAY, 1),
            "Kristi himmelfartsdag" to p.neste(DayOfWeek.THURSDAY, 6), "1. pinsedag" to pinse, "2. pinsedag" to pinse.neste(DayOfWeek.MONDAY, 1),
        )
    }

    private fun andre(aar: Int) = mapOf(
        "påskeaften" to paaske(aar).minusDays(1), "pinseaften" to rode(aar).getValue("1. pinsedag").minusDays(1),
        "lille julaften" to LocalDate.of(aar, 12, 23), "julaften" to LocalDate.of(aar, 12, 24), "nyttårsaften" to LocalDate.of(aar, 12, 31),
        "sankthansaften" to LocalDate.of(aar, 6, 23), "halloween" to LocalDate.of(aar, 10, 31), "kvinnedagen" to LocalDate.of(aar, 3, 8),
        "frigjøringsdagen" to LocalDate.of(aar, 5, 8), "samefolkets dag" to LocalDate.of(aar, 2, 6),
        "arbeidernes dag" to LocalDate.of(aar, 5, 1), "grunnlovsdagen" to LocalDate.of(aar, 5, 17),
    )

    private val alleAar = (2001..2099).associateWith { rode(it) to rode(it) + andre(it) }
    private fun datoer(navn: String) = alleAar.values.map { it.second.getValue(navn) }
    private fun LocalDate.erRodDag() = dayOfWeek == DayOfWeek.SUNDAY || alleAar.getValue(year).first.containsValue(this)
    private fun LocalDate.erArbeidsdag() = dayOfWeek < DayOfWeek.SATURDAY && !erRodDag()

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
            "rodeDager" -> {
                val alltid = alleAar.getValue(2027).first.keys
                if ("dato" in o.sporsmal) return datoer(treff("Hvilken dato er (.+)\\?").groupValues[1]).map { it.tekst() }.toSet().single()
                val ikke = "ikke" in o.sporsmal
                // Ingen av de andre dagene er røde hvert år.
                o.valg().single { (it in alltid) != ikke }.also { assertTrue(o.valg().all { v -> datoer(v).all { d -> d.erRodDag() } == (v in alltid) }) }
            }
            "rodeDagerFlytter" -> when {
                "ukedag" in o.sporsmal -> datoer(treff("Hvilken ukedag er (.+) alltid på\\?").groupValues[1]).map { it.ukedag() }.toSet().single()
                "kommer rett" in o.sporsmal -> treff("Hvilken dag kommer rett (etter|før) (.+)\\?").destructured.let { (vei, navn) ->
                    val ventet = datoer(navn).map { it.plusDays(if (vei == "etter") 1 else -1) }
                    o.valg().single { datoer(it) == ventet }
                }
                else -> o.valg().single { (datoer(it).map { d -> d.tekst() }.toSet().size == 1) == ("samme" in o.sporsmal) }
            }
            "fraPaasken" -> treff("1\\. påskedag er $dato\\. Hvilken dato er (.+)\\?").let { m ->
                assertEquals(paaske(m.dag(1).year), m.dag(1))
                rode(m.dag(1).year).getValue(m.groupValues[4]).tekst()
            }
            "fridager" -> {
                val navn = treff("Hva slags dag er (.+)\\?").groupValues[1]
                when {
                    "når" in navn || "etter" in navn -> "en inneklemt dag"
                    navn == "julaften" || navn == "nyttårsaften" -> "en halv fridag for mange"
                    datoer(navn).all { it.erRodDag() } -> "en rød dag"
                    else -> "en vanlig arbeidsdag"
                }
            }
            "inneklemt" -> {
                val nevnt = Regex("(?:(.+?) er (\\p{L}+dag) $dato|$dato er en (\\p{L}+dag))\\. ").matchAt(o.sporsmal, 0)!!
                val dag = if (nevnt.groupValues[1].isEmpty()) nevnt.dag(6) else nevnt.dag(3).also { assertEquals(rode(it.year)[nevnt.groupValues[1].let { if (it.startsWith("Kristi")) it else it.replaceFirstChar(Char::lowercase) }], it) }
                assertEquals(dag.ukedag(), nevnt.groupValues[2] + nevnt.groupValues[9])
                val rest = o.sporsmal.substring(nevnt.range.last + 1)
                if (rest == "Hvilken dag er inneklemt?") {
                    o.valg().single { v ->
                        // Året står ikke der, og nyttår er midt i uka.
                        val d = (-1..1).map { Regex("\\p{L}+ $dato").matchEntire(v)!!.dag(1, dag.year + it) }.single { abs(ChronoUnit.DAYS.between(it, dag)) < 7 }
                        assertEquals(d.ukedag(), v.substringBefore(' '))
                        d.erArbeidsdag() && !d.minusDays(1).erArbeidsdag() && !d.plusDays(1).erArbeidsdag()
                    }
                } else {
                    val m = checkNotNull(Regex("""Hvor mange arbeidsdager er det fra mandag (\d+)\.(?: (?!til )(\p{L}+))? til fredag (\d+)\. (\p{L}+)\?""").matchEntire(rest)) { rest }
                    val (fraDag, fraMaaned, tilDag, tilMaaned) = m.destructured
                    val fra = LocalDate.of(dag.year, maaned(fraMaaned.ifEmpty { tilMaaned }), fraDag.toInt())
                    val til = LocalDate.of(dag.year, maaned(tilMaaned), tilDag.toInt())
                    assertEquals(DayOfWeek.MONDAY to DayOfWeek.FRIDAY, fra.dayOfWeek to til.dayOfWeek)
                    val dager = generateSequence(fra) { it.plusDays(1) }.takeWhile { it <= til }.toList()
                    // Eleven skal kunne finne alle de røde dagene ut fra den ene som er nevnt.
                    val rodeHverdager = dager.filter { it.dayOfWeek < DayOfWeek.SATURDAY && it.erRodDag() }
                    assertTrue(rodeHverdager.isNotEmpty() && (rodeHverdager == listOf(dag) || dag == paaske(dag.year) && rodeHverdager.all { abs(ChronoUnit.DAYS.between(it, dag)) <= 3 }))
                    assertTrue(dager.none { it.monthValue == 12 && it.dayOfMonth in setOf(24, 31) && it.dayOfWeek < DayOfWeek.SATURDAY })
                    "${dager.count { it.erArbeidsdag() }}"
                }
            }
            else -> error("Ukjent type ${o.type}")
        }
    }

    private fun Oppgave.valg() = (form as Svarform.Valg).alternativer

    @Test
    fun `rode dager er de som staar i loven`() {
        assertEquals(LocalDate.of(2000, 4, 23), paaske(2000))
        assertEquals(LocalDate.of(1981, 4, 19), paaske(1981))
        for ((aar, dag) in PAASKEDAG) {
            assertEquals(paaske(aar), dag)
            for (d in generateSequence(LocalDate.of(aar, 1, 1)) { it.plusDays(1) }.takeWhile { it.year == aar }) assertEquals(d.erRodDag(), d.erRod, "$d")
        }
        assertEquals(12, rode(2026).size)
    }

    @Test
    fun `svaret stemmer med kalenderen`() = hverOppgave(Kategori.KALENDER) { o -> assertEquals(fasit(o), o.svar) }

    /** De røde dagene faller ulikt hvert år, og det er de sjeldne tilfellene som blir gale. Derfor prøver vi alle. */
    @Test
    fun `alle oppgavene om rode dager og fridager er riktige`() {
        for (type in Oppgavetype.alle.filter { it.id in setOf("rodeDager", "fridager", "rodeDagerFlytter", "inneklemt", "fraPaasken") }) {
            val random = Random(3)
            val sett = mutableSetOf<String>()
            var sidenNy = 0
            while (sidenNy < 5000) type.lager(random).let { o ->
                if (sett.add(o.noekkel)) sidenNy = 0 else sidenNy++
                assertEquals(fasit(o), o.svar, o.sporsmal)
            }
            assertTrue(sett.size >= 21, "$type: ${sett.size}")
        }
    }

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
            val dagen = LocalDate.of(aar.toInt(), maaned(navn), d.tekst.toInt())
            assertEquals(if (dagen.erRodDag()) Farge.ROED else Farge.SVART, d.farge, "$dagen")
            // Den som får bildet lest opp, skal få vite om de samme røde dagene.
            if (dagen.dayOfWeek != DayOfWeek.SUNDAY) assertEquals(dagen.erRodDag(), Regex("(?<!\\d)${d.tekst}\\.").containsMatchIn(o.bilde.beskrivelse.substringAfter("Søndagene er røde")), o.bilde.beskrivelse)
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
        val pinse = finn(Kategori.KALENDER, Nivaa.TRE) { it.sporsmal == "1. påskedag er 28. mars 2027. Hvilken dato er 2. pinsedag?" }
        assertEquals("17. mai", pinse.svar)
        assertEquals(listOf("7 · 7 + 1 = 50", "31 − 28 = 3", "50 − 3 = 47", "47 − 30 = 17", "2. pinsedag er 17. mai 2027"), pinse.losning.linjer.map { it.regning })
        assertContains(pinse.forklaringPaa("16. mai"), "1. pinsedag")
        val fredag = finn(Kategori.KALENDER, Nivaa.TO) { it.sporsmal == "Kristi himmelfartsdag er torsdag 6. mai 2027. Hvilken dag er inneklemt?" }
        assertEquals("fredag 7. mai", fredag.svar)
    }
}
