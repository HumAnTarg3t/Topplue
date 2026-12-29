package no.topplue.oppgaver

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Så mange dager går det før en type man har bommet på, kommer tilbake. Skrevet inn for hånd, ikke hentet fra koden. */
private val VENTETID = listOf(1L, 3L, 7L)

/**
 * En elev som bruker appen i lang tid. Alt går samme vei som i appen, og [naadd] føres for hånd etter det som står i kravene.
 * Er de to uenige om når et merke kommer, er det en feil i ett av dem.
 */
private class Elev(froe: Int) {
    private val random = Random(froe)
    var h = Historikk()
    private var naa = LocalDateTime.of(2026, 12, 28, 15, 0)

    /** Merkene etter fasit, med hvor mange hendelser det var rett før og rett etter at kravet ble nådd. */
    val naadd = linkedMapOf<String, Pair<Int, Int>>()
    private val meldt = mutableSetOf<String>()

    private var riktige = 0
    private var medHjelp = 0
    private val kategorier = mutableSetOf<Kategori>()
    private val sudoku = mutableSetOf<Int>()
    private val ovelser = mutableListOf<Ovelsestype>()
    private var hoppetOver = 0
    private val siste = mutableMapOf<Pair<Kategori, Nivaa>, MutableList<Boolean>>()
    private val aktive = mutableListOf<LocalDate>()
    private val okter = mutableListOf<LocalDate>()

    private class Oving(var klarFra: LocalDate, var paaRad: Int = 0, var trinn: Int = 0)

    private val oving = mutableMapOf<Oppgavetype, Oving>()

    private val dag get() = naa.toLocalDate()

    private fun gjor(endring: (Historikk) -> Historikk, vararg krav: Pair<String, Boolean>) {
        val foer = h.hendelser.size
        h = endring(h)
        for ((id, ok) in krav) if (ok && id !in naadd) naadd[id] = foer to h.hendelser.size
    }

    private fun aktivKrav(): Array<Pair<String, Boolean>> {
        val pause = aktive.lastOrNull()?.let { ChronoUnit.DAYS.between(it, dag) - 1 } ?: 0
        aktive += dag
        return arrayOf(
            "uteAvSyne" to (pause >= 7), "kleinStillhet" to (pause >= 30), "fastInventar" to (aktive.map { it.monthValue }.toSet().size == 12),
            "helgekos" to (dag.dayOfWeek.value == 7 && dag.minusDays(1) in aktive), "littAvAlt" to (kategorier.size == Kategori.entries.size && sudoku.isNotEmpty() && ovelser.isNotEmpty()),
        )
    }

    private fun feilsvar(runde: Runde): String {
        val form = runde.oppgave.form
        val forslag = runde.oppgave.kjenteFeil.map { it.svar } + ((form as? Svarform.Valg)?.alternativer.orEmpty()) + listOf("999", "qq") +
            listOfNotNull((form as? Svarform.Rekkefolge)?.ord?.let { ord -> ord.sorted().reversed().joinToString(SKILLETEGN) }, (form as? Svarform.Rekkefolge)?.ord?.joinToString(SKILLETEGN))
        return forslag.first { runde.svar(it).utfall.lastOrNull() == Utfall.GALT && runde.svar(it).besvart }
    }

    /** Svarer på oppgaven, og gir tilbake runden etterpå. */
    private fun svar(start: Runde, flink: Int, paaArk: Boolean): Runde {
        val oppgave = start.oppgave
        val utfall = if (random.nextInt(100) < flink) Utfall.RIKTIG else if (random.nextBoolean()) Utfall.RIKTIG_MED_HJELP else Utfall.GALT
        val runde = when (utfall) {
            Utfall.GALT -> start.svar(feilsvar(start))
            else -> start.let { if (utfall == Utfall.RIKTIG_MED_HJELP) it.visHint() else it }.let { if (paaArk) it.svarRiktigPaaArk() else it.svar(oppgave.svar) }
        }
        assertEquals(utfall, runde.utfall.last())
        val type = oppgave.oppgavetype
        val riktig = utfall != Utfall.GALT
        if (riktig) riktige++
        if (utfall == Utfall.RIKTIG_MED_HJELP) medHjelp++
        kategorier += type.kategori

        var lart = false
        val under = oving[type]
        if (!riktig) oving[type] = Oving(dag.plusDays(VENTETID[0])) else if (under != null && dag >= under.klarFra) {
            under.paaRad = if (utfall == Utfall.RIKTIG) under.paaRad + 1 else 0
            under.trinn = minOf(under.trinn + 1, VENTETID.lastIndex)
            under.klarFra = dag.plusDays(VENTETID[under.trinn])
            if (under.paaRad == 2) { oving -= type; lart = true }
        }

        val mestring = listOf(Nivaa.TO, Nivaa.TRE).filter { type.nivaa >= it }.map { nivaa ->
            val (krav, blant) = if (type.kategori in setOf(Kategori.MAAL, Kategori.NORSK, Kategori.ORDLOGIKK, Kategori.MAANEDER, Kategori.KALENDER, Kategori.MUSKLER, Kategori.KOSTHOLD, Kategori.TRAFIKK)) 18 to 20 else 4 to 5
            val liste = siste.getOrPut(type.kategori to nivaa) { mutableListOf() }.apply { add(utfall == Utfall.RIKTIG); if (size > blant) removeAt(0) }
            "${type.kategori}-$nivaa" to (liste.count { it } >= krav)
        }
        // Oppgaven for å få tilbake lua er ingen runde.
        val ferdig = !runde.forLua && runde.utfall.size == runde.oppgaver.size
        val okt = ferdig && runde.kategori == null
        if (okt) okter += dag
        gjor(
            { it.medSvar(runde, naa) }, *mestring.toTypedArray(), *aktivKrav(),
            "forsteOppgave" to (riktige >= 1), "oppgaver50" to (riktige >= 50), "oppgaver250" to (riktige >= 250), "oppgaver1000" to (riktige >= 1000),
            "laertAvFeil" to lart, "takkForHjelpen" to (medHjelp >= 25),
            "forsteOkt" to okt, "ekstranummer" to (okt && okter.count { it == dag } >= 2),
            "feilfriRunde" to (ferdig && runde.utfall.all { it == Utfall.RIKTIG }), "gaIkkeOpp" to (ferdig && runde.utfall.count { it == Utfall.GALT } >= 5),
            type.id to (riktig && paaArk && oppgave.ruteark != null),
            "morgenfugl" to (naa.hour in 5 until 8), "matpakke" to (naa.hour == 11), "svaret42" to (riktig && oppgave.svar == "42"),
            "piDagen" to (dag.monthValue == 3 && dag.dayOfMonth == 14 && type.kategori == Kategori.MATTE),
            "syttendeMai" to (dag.monthValue == 5 && dag.dayOfMonth == 17), "nyttaar" to (dag.dayOfYear == 1),
        )
        return runde
    }

    private fun ovelse(gjort: Boolean) {
        val type = h.nesteOvelse().type
        if (gjort) { ovelser += type; hoppetOver = 0 } else hoppetOver++
        gjor(
            { it + Hendelse.Ovelsesvar(dag, type, Nivaa.EN, gjort) }, *(if (gjort) aktivKrav() else emptyArray()),
            "ovelser10" to (ovelser.size >= 10), "ovelser50" to (ovelser.size >= 50), "alleOvelser" to (ovelser.toSet().size == 5), "sofagris" to (hoppetOver >= 5),
        )
    }

    /** Beskjeden skal ha med akkurat de merkene eleven har fått siden sist. */
    private fun beskjed() {
        val foer = h.hendelser.size
        h = h.medNyeMerker(dag)
        val nye = h.hendelser.drop(foer).map { (it as Hendelse.NyttMerke).merke.id }
        assertEquals(naadd.keys - meldt, nye.toSet(), "beskjeden $dag")
        assertEquals(nye.size, nye.toSet().size)
        meldt += nye
    }

    private fun gaaVidere() {
        val dager = when (random.nextInt(20)) {
            in 0..10 -> 0L
            in 11..14 -> 1L
            // Lange nok pauser til at alle månedene kommer med, ikke bare de rundt de spesielle dagene.
            15 -> random.nextLong(10, 60)
            16 -> random.nextLong(2, 6)
            17 -> random.nextLong(6, 10)
            18 -> random.nextLong(28, 34)
            // Rundt de tre spesielle dagene, også dagen før og dagen etter.
            else -> listOf(3 to 14, 5 to 17, 1 to 1).map { (m, d) -> LocalDate.of(dag.year, m, d) }.map { if (it > dag.plusDays(1)) it else it.plusYears(1) }.random(random)
                .plusDays(random.nextLong(-1, 2)).let { ChronoUnit.DAYS.between(dag, it) }
        }
        naa = dag.plusDays(dager).atTime(random.nextInt(24), random.nextInt(60))
    }

    fun bruk(ganger: Int) = repeat(ganger) {
        gaaVidere()
        val flink = listOf(20, 50, 80, 95, 100).random(random)
        when (random.nextInt(12)) {
            0 -> {
                val storrelse = Sudokustorrelse.entries.random(random)
                sudoku += storrelse.side
                gjor({ it + Hendelse.Sudokulost(dag, storrelse, random.nextInt(4)) }, "sudoku${storrelse.side}" to true, *aktivKrav())
            }
            1 -> { val gjor = random.nextInt(3) > 0; repeat(5) { ovelse(gjor || random.nextInt(6) == 0) } }
            2 -> {
                if (random.nextInt(4) == 0) gjor({ it.medPaafunn(Paafunn.NYSGJERRIG, dag) }, "nysgjerrig" to true)
                while (svar(lueoppgave(h, random.nextBoolean(), random), flink, paaArk = false).utfall.single() == Utfall.GALT) { /* Ny oppgave til lua er tilbake. */ }
            }
            else -> {
                var runde = if (random.nextInt(3) == 0) dagensOkt(h, dag, random, medTrafikk = random.nextBoolean())
                else Runde.ny(Kategori.entries.filterNot { it.bareIOkta }.random(random), Nivaa.entries.random(random), random, h)
                val slutter = if (random.nextInt(8) == 0) random.nextInt(1, 10) else OPPGAVER_I_OKTA
                val paaArk = random.nextInt(4) == 0
                while (!runde.ferdig && runde.utfall.size < slutter) {
                    runde = svar(runde, flink, paaArk).neste()
                    if (runde.kategori == null && runde.utfall.size == PAUSE_ETTER) ovelse(random.nextInt(3) > 0)
                }
                h = h.medNyeNivaaer(dag)
                // Avbryter eleven, kommer beskjeden neste gang noe er ferdig.
                if (!runde.ferdig) return@repeat
            }
        }
        beskjed()
    }
}

class MerkesimuleringTest {
    @Test
    fun `alle merkene kommer paa samme svar som etter kravene, og beskjeden kommer rett etterpaa`() {
        val elever = (1..24).toList().parallelStream().map { froe ->
            Elev(froe).apply {
                try {
                    bruk(when (froe % 3) { 0 -> 40; 1 -> 220; else -> 450 })
                } catch (e: Throwable) {
                    throw AssertionError("elev $froe: ${e.message}", e)
                }
            }
        }.toList()
        fun faatt(h: Historikk, antall: Int) = Historikk(h.hendelser.take(antall)).fremgang().filter { it.faatt }.map { it.merke.id }.toSet()
        for ((nr, elev) in elever.withIndex()) {
            for ((id, naar) in elev.naadd) {
                assertTrue(id !in faatt(elev.h, naar.first), "elev ${nr + 1} fikk $id for tidlig")
                assertTrue(id in faatt(elev.h, naar.second), "elev ${nr + 1} fikk ikke $id")
            }
            assertEquals(elev.naadd.keys, faatt(elev.h, Int.MAX_VALUE), "elev ${nr + 1} til slutt")
        }
        // Prøven er ikke verdt noe hvis noen av merkene aldri ble nådd. «Ola Nordmann» krever tusenvis av oppgaver, og prøves i OppgavetellingTest.
        val antall = Merke.alle.filter { it.id != "olaNordmann" }.associate { m -> m.id to elever.count { m.id in it.naadd } }
        assertEquals(emptyMap(), antall.filterValues { it < 3 }, "for få elever fikk disse")
    }
}
