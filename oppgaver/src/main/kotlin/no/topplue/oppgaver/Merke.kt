package no.topplue.oppgaver

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.MonthDay
import java.time.temporal.ChronoUnit

/**
 * Et merke man kan få. [id] lagres i historikken og må aldri endres.
 * [symbol] er den korte teksten i medaljen, og [krav] sier hva som skal til.
 * Et hemmelig merke har en [ledetraad], som vises i stedet til man har fått det.
 * [tell] må aldri gi et lavere tall når det kommer flere hendelser, for et merke skal ikke gå bakover.
 */
class Merke internal constructor(
    val id: String,
    val gruppe: String,
    val symbol: String,
    val navn: String,
    val krav: String,
    val maal: Int,
    val ledetraad: String? = null,
    internal val tell: (Historikk) -> Int,
) {
    override fun toString() = id

    companion object {
        val alle: List<Merke> = komIGang() + oving() + mestring() + paaArk() + sudoku() + ovelser() + unodvendige() + hemmelige()

        private val etterId = alle.associateBy { it.id }

        fun med(id: String): Merke? = etterId[id]
    }
}

/** Hvor langt eleven er kommet mot [merke]. */
data class Fremgang(val merke: Merke, val antall: Int) {
    val faatt: Boolean get() = antall >= merke.maal
    val hemmelig: Boolean get() = merke.ledetraad != null && !faatt
}

/** Alle merkene, med hvor langt eleven er kommet. Et merke eleven har fått beskjed om, er alltid fått. */
fun Historikk.fremgang(): List<Fremgang> {
    val meldt = meldteMerker()
    return Merke.alle.map { Fremgang(it, if (it in meldt) it.maal else minOf(it.tell(this), it.maal)) }
}

/** Legger til merkene eleven har fått, men ikke fått beskjed om ennå. Kalles mellom rundene, som [Historikk.medNyeNivaaer]. */
fun Historikk.medNyeMerker(dag: LocalDate): Historikk {
    val meldt = meldteMerker()
    return fremgang().filter { it.faatt && it.merke !in meldt }.fold(this) { h, ny -> h + Hendelse.NyttMerke(dag, ny.merke) }
}

private fun Historikk.meldteMerker(): Set<Merke> = hendelser.filterIsInstance<Hendelse.NyttMerke>().map { it.merke }.toSet()

private fun komIGang() = "Kom i gang".let { gruppe ->
    listOf(
        Merke("forsteOppgave", gruppe, "1", "Første oppgave", "Løs én oppgave riktig. Alle må begynne et sted.", 1, tell = Historikk::antallLost),
        Merke("forsteOkt", gruppe, "$OPPGAVER_I_OKTA", "Første økt", "Svar på alle oppgavene i dagens økt. I morgen er den tilbake, som om ingenting har skjedd.", 1, tell = Historikk::antallOkter),
        Merke("littAvAlt", gruppe, "${Kategori.entries.size + 2}", "Litt av alt", "Svar på en oppgave i hver kategori, løs et sudokubrett og gjør en øvelse. Som koldtbord, bare med brøk.", Kategori.entries.size + 2) { h ->
            Kategori.entries.count(h::harSvart) + (if (h.hendelser.any { it is Hendelse.Sudokulost }) 1 else 0) + if (h.gjorteOvelser().isNotEmpty()) 1 else 0
        },
    )
}

private fun oving() = "Øving".let { gruppe ->
    listOf(50 to "Det begynner å ligne en vane.", 250 to "Naboen er begynt å lure.", 1000 to "Nå er det du som bør lage appen.").map { (antall, replikk) ->
        Merke("oppgaver$antall", gruppe, "$antall", "$antall oppgaver", "Løs $antall oppgaver riktig, med eller uten hjelp. $replikk", antall, tell = Historikk::antallLost)
    } +
        Merke(
            "laertAvFeil", gruppe, "↻", "Lærte av feil",
            "Klar en type oppgave du har bommet på, to ganger på rad uten hjelp når den kommer tilbake.", 1, tell = Historikk::ferdigOvd,
        ) +
        Oppgavetype.alle.sumOf { it.antallUlike ?: 0 }.let { antall ->
            Merke(
                "olaNordmann", gruppe, "100\n%", "Ola Nordmann",
                "Løs alle de $antall oppgavene i listene som har en slutt, med eller uten hjelp. Statistikken viser hva du har igjen. Merket er oppkalt etter folk flest. Folk flest har det ikke.", antall,
            ) { h -> h.telling().filter { it.igjen != null }.sumOf { it.lost } }
        }
}

private val kategorisymbol = mapOf(
    Kategori.MATTE to "√", Kategori.HODEREGNING to "1 + 1", Kategori.TALLREKKER to "1 2 3", Kategori.MAAL to "cm",
    Kategori.NORSK to "ord", Kategori.ENGELSK to "the", Kategori.MAANEDER to "mai", Kategori.FUNKSJONER to "f(x)", Kategori.ORDLOGIKK to "≈", Kategori.KALENDER to "17.", Kategori.ALFABET to "ABC", Kategori.MUSKLER to "au!", Kategori.KOSTHOLD to "nam", Kategori.HUKOMMELSE to "hm …", Kategori.TRAFIKK to "STOP",
)

/** Mange av oppgavene her har to til fire alternativer. Da må rekken være så lang at det ikke nytter å gjette. */
private val KAN_GJETTES = setOf(Kategori.MAAL, Kategori.NORSK, Kategori.ORDLOGIKK, Kategori.MAANEDER, Kategori.KALENDER, Kategori.MUSKLER, Kategori.KOSTHOLD, Kategori.TRAFIKK)

/** Å velge et vanskelig nivå selv er ikke nok. Klarer man nivå 3, har man også vist at man kan nivå 2. */
private fun mestring() = "Mestring".let { gruppe ->
    listOf(Merke("feilfriRunde", gruppe, "10\nav 10", "Feilfri runde", "Svar riktig uten hjelp på alt i en hel runde eller økt. Hintknappen føler seg forbigått.", OPPGAVER_PER_RUNDE) { h ->
        // I økta er det flere oppgaver, så der teller vi ned for hver som ikke var riktig uten hjelp.
        h.runder().maxOfOrNull { svar -> OPPGAVER_PER_RUNDE - svar.count { it.utfall != Utfall.RIKTIG } }?.coerceAtLeast(0) ?: 0
    }) +
        Kategori.entries.flatMap { kategori ->
            val (riktige, antall) = if (kategori in KAN_GJETTES) 18 to 20 else RIKTIGE_FOR_AA_GAA_OPP to SISTE_SVAR
            listOf(Nivaa.TO, Nivaa.TRE).map { nivaa ->
                Merke(
                    "${kategori.name}-${nivaa.name}", gruppe, kategorisymbol.getValue(kategori) + "\n" + "•".repeat(nivaa.nummer),
                    "${kategori.navn}, nivå ${nivaa.nummer}", "Klar $riktige av $antall på rad uten hjelp." + if (nivaa == Nivaa.TO) " Nivå 3 teller også." else "", riktige,
                ) { it.flestRiktige(kategori, nivaa, antall) }
            }
        }
}

private fun paaArk() = listOf(
    Triple("plussSkriftlig", "2 + 3", "Regn et plusstykke riktig på arket, og skriv det du har i mente."),
    Triple("minusSkriftlig", "5 $MINUS 2", "Regn et minusstykke riktig på arket, og skriv vekslingen i de små rutene."),
    Triple("gangeSkriftlig", "2 · 3", "Regn et gangestykke riktig på arket, og vis mellomregningen."),
    Triple("deleSkriftlig", "6 : 3", "Regn et delestykke riktig på arket, og vis mellomregningen."),
).map { (id, symbol, krav) ->
    val type = Oppgavetype.med(id)!!
    // Flinke elever går raskt forbi nivået, og da kommer ikke oppgaven i dagens økt.
    Merke(id, "Regning på ark", symbol, type.navn, "$krav Du finner det i ${type.kategori.navn}, nivå ${type.nivaa.nummer}.", 1) { h -> h.hendelser.count { it is Hendelse.PaaArk && it.type == type } }
}

private val SUDOKUREPLIKK = mapOf(
    Sudokustorrelse.FIRE to "En myk start.", Sudokustorrelse.SEKS to "Nå begynner det å ligne noe.", Sudokustorrelse.NI to "Kakaoen er sikkert blitt kald.",
)

private fun sudoku() = Sudokustorrelse.entries.map { storrelse ->
    Merke("sudoku${storrelse.side}", "Sudoku", "${storrelse.ruter}", "Sudoku, nivå ${storrelse.nivaa.nummer}", "Løs et brett med ${storrelse.ruter} ruter. ${SUDOKUREPLIKK.getValue(storrelse)}", 1) { h ->
        h.hendelser.count { it is Hendelse.Sudokulost && it.storrelse == storrelse }
    }
}

private fun ovelser() = "Bevegelse".let { gruppe ->
    listOf(10 to "Appen har foreløpig ikke gjort noen.", 50 to "Gulvet kjenner deg igjen nå.").map { (antall, replikk) ->
        Merke("ovelser$antall", gruppe, "$antall", "$antall øvelser", "Gjør $antall øvelser. De du hopper over, teller ikke. $replikk", antall) { h -> h.gjorteOvelser().size }
    } +
        Merke("alleOvelser", gruppe, "5", "Alle fem øvelsene", "Gjør hver av de fem øvelsene minst én gang. Appen heier, men blir liggende.", Ovelsestype.entries.size) { h -> h.gjorteOvelser().toSet().size }
}

/** Merker som ikke har noe med hvor flink man er å gjøre. */
private fun unodvendige() = "Helt unødvendige".let { gruppe ->
    listOf(
        Merke("morgenfugl", gruppe, "før\n8", "Morgenfugl", "Svar på en oppgave mellom klokka 5 og 8. Frokosten må du lage selv.", 1) { it.antall(Paafunn.MORGENFUGL) },
        Merke("matpakke", gruppe, "kl.\n11", "Matpakke", "Svar på en oppgave mellom klokka 11 og 12. Brunosten er ikke inkludert.", 1) { it.antall(Paafunn.MATPAKKE) },
        Merke("helgekos", gruppe, "lø\nsø", "Helgekos", "Bruk appen både lørdag og søndag i samme helg. Noen ville kalt det en hobby.", 1) { h ->
            h.aktiveDager().toSet().let { dager -> dager.count { it.dayOfWeek == DayOfWeek.SATURDAY && it.plusDays(1) in dager } }
        },
        Merke("ekstranummer", gruppe, "en til", "Ekstranummer", "Ta to økter på samme dag. Ingen ba om det, men takk.", 2) { h ->
            h.hendelser.filterIsInstance<Hendelse.Oktferdig>().groupingBy { it.dag }.eachCount().values.maxOrNull() ?: 0
        },
        Merke("takkForHjelpen", gruppe, "hjelp", "Takk for hjelpen", "Løs 25 oppgaver riktig med hjelp. Hintene begynte å føle seg oversett.", 25) { h ->
            h.hendelser.count { it is Hendelse.Svar && it.utfall == Utfall.RIKTIG_MED_HJELP }
        },
        Merke("gaIkkeOpp", gruppe, "huff", "Ga ikke opp", "Fullfør en runde eller økt med minst fem gale svar. Dårlige runder fortjener også en slutt.", 5) { h -> h.runder().maxOfOrNull { svar -> svar.count { it.utfall == Utfall.GALT } } ?: 0 },
        Merke("uteAvSyne", gruppe, "ute", "Ute av syne", "Hold deg unna appen i sju dager, og kom tilbake. Vi satt ikke og ventet.", 7, tell = Historikk::lengstePause),
        Merke("kleinStillhet", gruppe, "…", "Klein stillhet", "Vær borte i 30 dager, og kom tilbake. Vi later som ingenting.", 30, tell = Historikk::lengstePause),
        Merke("fastInventar", gruppe, "jan\ndes", "Fast inventar", "Bruk appen i alle tolv månedene. De trenger ikke å være fra samme år.", 12) { h -> h.aktiveDager().distinctBy { it.month }.size },
    )
}

private fun hemmelige() = "Hemmelige".let { gruppe ->
    fun paaDagen(maaned: Int, dag: Int, kategori: Kategori? = null): (Historikk) -> Int = { h ->
        h.hendelser.count { it is Hendelse.Svar && MonthDay.from(it.dag) == MonthDay.of(maaned, dag) && (kategori == null || it.type.kategori == kategori) }
    }
    listOf(
        Merke("nysgjerrig", gruppe, "!?", "Nysgjerrig", "Trykk ti ganger på lua på forsiden. Den satt visst ikke så godt.", 1, "Noen klarer ikke å la være å trykke på ting.") {
            it.antall(Paafunn.NYSGJERRIG)
        },
        Merke("svaret42", gruppe, "42", "Svaret på alt", "Løs en oppgave der svaret er 42. Spørsmålet var ikke så viktig.", 1, "Svaret har to sifre. Spørsmålet er ukjent.") {
            it.antall(Paafunn.SVARET_42)
        },
        Merke("sofagris", gruppe, "zzz", "Sofagris", "Hopp over fem øvelser på rad. Det krever også en viss innsats.", 5, "Dette får du for det du ikke gjør.") { it.flestHoppetOver() },
        Merke("piDagen", gruppe, "π", "Pi-dagen", "Svar på en matteoppgave 14. mars. Kake er valgfritt.", 1, "Én dag i mars liker matte bedre enn de andre.", paaDagen(3, 14, Kategori.MATTE)),
        Merke("syttendeMai", gruppe, "17.\nmai", "Gratulerer med dagen", "Svar på en oppgave 17. mai. Resten av landet spiste is.", 1, "Én dag i mai har hele landet andre planer.", paaDagen(5, 17)),
        Merke("nyttaar", gruppe, "1.\njan", "Nyttårsforsett", "Svar på en oppgave 1. januar. Resten av året er frivillig.", 1, "Passer best sammen med store løfter.", paaDagen(1, 1)),
    )
}

private fun Historikk.antall(paafunn: Paafunn): Int = if (harGjort(paafunn)) 1 else 0

/** Dagene eleven har gjort noe, i den rekkefølgen det skjedde. Å bare åpne appen eller velge nivå teller ikke. */
private fun Historikk.aktiveDager(): List<LocalDate> =
    hendelser.filter { it is Hendelse.Svar || it is Hendelse.Sudokulost || it is Hendelse.Ovelsesvar && it.gjort }.map { it.dag }

private fun Historikk.flestHoppetOver(): Int =
    hendelser.filterIsInstance<Hendelse.Ovelsesvar>().runningFold(0) { paaRad, svar -> if (svar.gjort) 0 else paaRad + 1 }.max()

/** Flest dager på rad uten et svar, mellom to dager med svar. */
private fun Historikk.lengstePause(): Int = aktiveDager().zipWithNext { a, b -> (ChronoUnit.DAYS.between(a, b).toInt() - 1).coerceAtLeast(0) }.maxOrNull() ?: 0

private fun Historikk.antallLost(): Int = hendelser.count { it is Hendelse.Svar && it.utfall != Utfall.GALT }

private fun Historikk.gjorteOvelser(): List<Ovelsestype> = hendelser.filterIsInstance<Hendelse.Ovelsesvar>().filter { it.gjort }.map { it.type }

/** Svarene i hver runde og økt som ble fullført. De siste svarene før runden er ferdig, er svarene i runden. */
private fun Historikk.runder(): List<List<Hendelse.Svar>> {
    val svar = mutableListOf<Hendelse.Svar>()
    val runder = mutableListOf<List<Hendelse.Svar>>()
    for (h in hendelser) when (h) {
        is Hendelse.Svar -> svar += h
        is Hendelse.Rundeferdig -> runder += svar.takeLast(OPPGAVER_PER_RUNDE)
        // Før versjon 0.4.0 hadde økta ti oppgaver, og ingen av dem var huskeoppgaver.
        is Hendelse.Oktferdig -> runder += svar.takeLast(OPPGAVER_I_OKTA).let { siste -> if (siste.any { it.type.kategori == Kategori.HUKOMMELSE }) siste else siste.takeLast(OPPGAVER_PER_RUNDE) }
        else -> {}
    }
    return runder
}

/** Flest riktige uten hjelp blant så mange svar på rad, på nivået eller høyere. */
private fun Historikk.flestRiktige(kategori: Kategori, nivaa: Nivaa, blant: Int): Int =
    svar(kategori).filter { it.type.nivaa >= nivaa }.toList().windowed(blant, partialWindows = true) { rekke -> rekke.count { it.utfall == Utfall.RIKTIG } }.maxOrNull() ?: 0
