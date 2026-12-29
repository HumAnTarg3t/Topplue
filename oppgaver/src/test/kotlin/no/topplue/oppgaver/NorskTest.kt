package no.topplue.oppgaver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NorskTest {
    private fun finnNorsk(nivaa: Nivaa, type: String, krav: (Oppgave) -> Boolean) = finn(Kategori.NORSK, nivaa) { it.type == type && krav(it) }

    @Test
    fun `ordlistene er like store som i planen, uten gjentakelser`() {
        assertEquals(80, STAVELSESORD.toSet().size)
        assertEquals(40, KONSONANTER.map { it[1] }.toSet().size)
        assertEquals(43, (SAMMENSATTE.map { it[1] + it[2] } + FASTE_UTTRYKK.map { it[1] }).toSet().size)
        assertEquals(32, KJ_OG_SJ.map { it[1] }.toSet().size)
        assertEquals(40, (INTETKJONN + HANKJONN + HUNKJONN).toSet().size)
        assertEquals(40, OG_ELLER_AA.map { it[0] }.toSet().size)
        assertEquals(14, TO_BETYDNINGER.map { it[0] }.toSet().size)
    }

    @Test
    fun `radene i tabellene er hele, og hver setning har ett hull`() {
        val bredder = listOf(KONSONANTER to 3..4, SAMMENSATTE to 3..3, FASTE_UTTRYKK to 4..4, KJ_OG_SJ to 5..5, OG_ELLER_AA to 3..3, TO_BETYDNINGER to 6..6)
        for ((tabell, bredde) in bredder) for (rad in tabell) {
            assertTrue(rad.size in bredde && rad.all { it.isNotBlank() && it == it.trim() }, "$rad")
            for (setning in rad.filter { "___" in it }) assertTrue(Regex("[^_]*___[^_]*[.?]").matches(setning), setning)
            assertEquals(if (tabell === TO_BETYDNINGER) 2 else 1, rad.count { "___" in it }, "$rad")
        }
    }

    @Test
    fun `lista er delt i like mange ord med en, to, tre og fire stavelser`() =
        // Kontrollskriptet sjekker det samme mot uttalen i NB Uttale.
        STAVELSESORD.forEachIndexed { nr, ord -> assertEquals(nr / 20 + 1, vokallyder(ord).size, ord) }

    @Test
    fun `alle setningene kan bli en oppgave`() {
        val sett = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
        hverOppgave(Kategori.NORSK) { sett.add(it.sporsmal) }
        val ventet = STAVELSESORD + (INTETKJONN + HANKJONN + HUNKJONN).map { "___ $it" } +
            listOf(KONSONANTER, SAMMENSATTE, FASTE_UTTRYKK, KJ_OG_SJ, FOR_ELLER_FAAR, OG_ELLER_AA, TO_BETYDNINGER).flatten().flatten().filter { "___" in it } + NYE_ORD.map { it[1] }
        assertEquals(ventet.toSet(), sett.toSet())
    }

    @Test
    fun `fortidssetningene har samme lille ord som svaret, og bare ett`() {
        for ((setning, svar, fortid) in OG_ELLER_AA) {
            assertEquals(listOf(svar), fortid.trimEnd('.').split(" ").filter { it == "og" || it == "å" }, setning)
            assertTrue(setning.first() == fortid.first(), setning)
            // Etter «å» står samme infinitiv i begge setningene. Ellers er verbet endret.
            val verb = setning.substringAfter("___ ")
            assertEquals(svar == "å", verb == fortid.substringAfter(" $svar "), setning)
        }
    }

    @Test
    fun `diftong som telles som to, blir kjent igjen`() {
        val oppgave = finnNorsk(Nivaa.EN, "stavelser") { it.sporsmal == "hai" }
        assertEquals("1", oppgave.svar)
        assertEquals("Det ser ut som du telte «ai» som to. Det er en diftong, så den teller som én.", oppgave.forklaringPaa("2"))
        assertEquals("Hver stavelse har én vokallyd. Her hører vi bare «ai».", oppgave.forklaringPaa("3"))
        val telefon = finnNorsk(Nivaa.EN, "stavelser") { it.sporsmal == "telefon" }
        assertEquals("Hver stavelse har én vokallyd. Her hører vi e, e og o.", telefon.forklaringPaa("2"))
    }

    @Test
    fun `enkel og dobbel konsonant forklares med vokalen`() {
        val hatt = finnNorsk(Nivaa.EN, "enkelEllerDobbel") { it.svar == "hatt" }
        assertEquals(
            "Vokalen «a» er kort, så det skal være to konsonanter. «Hat» er å mislike noen veldig sterkt.",
            hatt.forklaringPaa("hat"),
        )
        val skogen = finnNorsk(Nivaa.EN, "enkelEllerDobbel") { it.svar == "skogen" }
        assertEquals("Vokalen «o» er lang, så det skal være bare én konsonant.", skogen.forklaringPaa("skoggen"))
    }

    @Test
    fun `ett ord eller to forklares med trykk eller med uttrykk som ligner`() {
        val kake = finnNorsk(Nivaa.TO, "ettEllerToOrd") { it.svar == "sjokoladekake" }
        assertEquals("Si det høyt. Trykket er bare på «sjokolade», så det skal være ett ord.", kake.forklaringPaa("sjokolade kake"))
        assertEquals("«I dag» skriver vi alltid i to ord.", finnNorsk(Nivaa.TO, "ettEllerToOrd") { it.svar == "i dag" }.forklaringPaa("idag"))
        assertEquals("«I så fall» skriver vi alltid i tre ord.", finnNorsk(Nivaa.TO, "ettEllerToOrd") { it.svar == "i så fall" }.forklaringPaa("isåfall"))
        assertEquals("Tenk på hvordan vi skriver «i går» og «i fjor».", finnNorsk(Nivaa.TO, "ettEllerToOrd") { it.svar == "i dag" }.losning.hint2)
    }

    @Test
    fun `kj og sj forklares med lyden og bokstaven etter`() {
        val kino = finnNorsk(Nivaa.TO, "kjEllerSj") { it.svar == "kino" }
        assertEquals("Foran i og y skriver vi vanligvis kj-lyden med bare k.", kino.losning.linjer.single().forklaring)
        assertEquals("Lyden er riktig, men «kj» er ikke vanlig foran i.", kino.forklaringPaa("kjino"))
        assertEquals("Ordet begynner med kj-lyd, men «sj» gir sj-lyd.", kino.forklaringPaa("sjino"))
        val kjott = finnNorsk(Nivaa.TO, "kjEllerSj") { it.svar == "kjøtt" }
        assertEquals("Ordet begynner med kj-lyd, men foran ø hører vi både s og k i «sk».", kjott.forklaringPaa("skøtt"))
        val sjef = finnNorsk(Nivaa.TO, "kjEllerSj") { it.svar == "sjef" }
        assertEquals("Lyden er riktig, men dette ordet skriver vi med sj.", sjef.forklaringPaa("skjef"))
    }

    @Test
    fun `kjonnet forklares med bestemt form, og hunkjonn godtar en og ei`() {
        val oye = finnNorsk(Nivaa.TO, "etEllerEn") { it.sporsmal == "___ øye" }
        assertEquals("Vi sier «øyet», ikke «øyen».", oye.forklaringPaa(EN_ELLER_EI))
        val jente = finnNorsk(Nivaa.TO, "etEllerEn") { it.sporsmal == "___ jente" }
        assertEquals("Vi sier «jenta» eller «jenten», ikke «jentet».", jente.forklaringPaa("et"))
        assertEquals("en eller ei jente → jenta eller jenten", jente.losning.linjer.single().regning)
    }

    @Test
    fun `og eller aa forklares med fortid`() {
        val leser = finnNorsk(Nivaa.TRE, "ogEllerAa") { it.sporsmal == "Hun sitter ___ leser." }
        assertEquals("I fortid blir det «Hun satt ___ leste.» Har begge verbene endret seg?", leser.losning.hint2)
        assertEquals("Prøv setningen i fortid: «Hun satt og leste.» Begge verbene endrer seg.", leser.forklaringPaa("å"))
        val lese = finnNorsk(Nivaa.TRE, "ogEllerAa") { it.sporsmal == "Jeg liker ___ lese." }
        assertEquals("Prøv setningen i fortid: «Jeg likte å lese.» «Lese» endrer seg ikke.", lese.forklaringPaa("og"))
    }

    @Test
    fun `uttrykk med to betydninger forklares med betydningen`() {
        val alle = finnNorsk(Nivaa.TRE, "toBetydninger") { it.svar == "overalt" }
        assertEquals("«Over alt» betyr «mer enn alt annet». Her er betydningen «alle steder».", alle.forklaringPaa("over alt"))
        assertEquals("«overalt»", alle.vis(alle.svar))
        assertEquals("Er betydningen «alle steder» eller «mer enn alt annet»?", alle.losning.hint2)
    }

    @Test
    fun `nye ord har hver sin betydning, og setningen bruker ordet uten aa forklare det`() {
        assertEquals(31, NYE_ORD.size)
        assertTrue(NYE_ORD.all { rad -> rad.size == 5 && rad.all { it.isNotBlank() && it == it.trim() } })
        for (kolonne in 1..3) assertEquals(31, NYE_ORD.map { it[kolonne] }.toSet().size)
        // Alle klassene må ha nok ord til tre gale svar.
        assertTrue(NYE_ORD.groupBy { it[0] }.values.all { it.size >= 4 })
        for ((_, ord, betyr, setning, opphav) in NYE_ORD) {
            assertTrue(ord in setning.split(Regex("[^\\p{L}]+")), setning)
            assertTrue(betyr !in setning && betyr !in opphav, ord)
        }
        val klein = finnNorsk(Nivaa.TRE, "nyeOrd") { it.sporsmal == "klein" }
        assertEquals("Hva må ordet bety i «Det ble en klein stillhet etter vitsen hans.»?", klein.losning.hint1)
        assertEquals("Det er forklaringen på «digg».", finnNorsk(Nivaa.TRE, "nyeOrd") { "svært god" in (it.form as Svarform.Valg).alternativer && it.svar != "svært god" }.forklaringPaa("svært god"))
    }
}
