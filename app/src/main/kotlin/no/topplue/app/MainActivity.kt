package no.topplue.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import no.topplue.oppgaver.Kildegruppe
import no.topplue.oppgaver.Nivaa
import no.topplue.oppgaver.Ovelse
import no.topplue.oppgaver.STOPPREGEL
import no.topplue.oppgaver.STOPPREGEL_KORT
import no.topplue.oppgaver.Sudokustorrelse
import no.topplue.oppgaver.bevegelse
import no.topplue.oppgaver.sudokukilder

class MainActivity : ComponentActivity() {
    private var idag by mutableStateOf(LocalDate.now())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { TopplueTema { TopplueApp(application.historikklager, application.versjonssjekk, idag) } }
    }

    /** Appen kan ha ligget åpen siden i går. */
    override fun onResume() {
        super.onResume()
        idag = LocalDate.now()
        application.historikklager.lagre()
    }
}

@Composable
private fun TopplueApp(
    lager: Historikklager,
    versjon: Versjonssjekk,
    idag: LocalDate,
    modell: RundeViewModel = viewModel(),
    sudoku: SudokuViewModel = viewModel(),
    bevegelse: BevegelseViewModel = viewModel(),
) {
    var visStatistikk by rememberSaveable { mutableStateOf(false) }
    var visPrestasjoner by rememberSaveable { mutableStateOf(false) }
    var visOmAppen by rememberSaveable { mutableStateOf(false) }
    val historikk = lager.historikk
    LaunchedEffect(idag) { versjon.sjekkEnGangOmDagen(idag) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val runde = modell.runde
        val kategori = modell.kategori
        val brett = sudoku.spill
        val ovelser = bevegelse.runde
        val pause = modell.pause
        when {
            brett != null -> SudokuSkjerm(brett, lager.nyeMerker, onEndre = sudoku::endre, onNyttBrett = sudoku::nyttBrett, onLukk = sudoku::lukk)
            sudoku.aapen -> NivaaSkjerm(
                navn = "Sudoku",
                ingress = "Ett brett uten tidspress. Du kan få hint når du vil.",
                innhold = { nivaa ->
                    val paabegynt = sudoku.lagret(nivaa)?.takeIf { it.harSvart }
                    Sudokustorrelse.paa(nivaa).beskrivelse + if (paabegynt == null) "" else ".\nFortsett på brettet ditt: ${paabegynt.tomme} tomme ruter igjen"
                },
                onStart = sudoku::start,
                onTilbake = sudoku::tilForsiden,
                lesMer = Kildegruppe("Les mer om sudoku", sudokukilder),
            )
            ovelser != null && ovelser.ferdig -> BevegelseFerdig(ovelser, lager.nyeMerker, onNyRunde = { bevegelse.start(ovelser.nivaa) }, onHjem = bevegelse::tilForsiden)
            ovelser != null -> BevegelseSkjerm(
                ovelse = ovelser.ovelse,
                tittel = "Øvelse ${ovelser.nummer} av ${ovelser.ovelser.size}",
                stoppregel = STOPPREGEL_KORT,
                onSvar = bevegelse::svar,
                onAvslutt = bevegelse::avslutt,
            )
            bevegelse.aapen -> NivaaSkjerm(
                navn = "Bevegelse",
                ingress = "Fem korte øvelser uten klokke. Du teller selv, og du kan hoppe over det du vil.",
                innhold = Nivaa::bevegelse,
                onStart = bevegelse::start,
                onTilbake = bevegelse::tilForsiden,
                merknad = STOPPREGEL,
            )
            visStatistikk -> StatistikkSkjerm(lager, idag, modell.medTrafikk, onTilbake = { visStatistikk = false })
            visPrestasjoner -> PrestasjonSkjerm(historikk, onTilbake = { visPrestasjoner = false })
            visOmAppen -> OmAppenSkjerm(versjon, idag, onTilbake = { visOmAppen = false })
            pause != null -> Pause(pause, onSvar = modell::svarPaaPause, onAvslutt = modell::avslutt)
            runde == null && modell.iOkt -> OktSkjerm(
                historikk = historikk,
                idag = idag,
                medPause = modell.medPause,
                medTrafikk = modell.medTrafikk,
                onStart = modell::startOkt,
                onNivaa = modell::velgNivaa,
                onPause = modell::velgPause,
                onTrafikk = modell::velgTrafikk,
                onTilbake = modell::tilForsiden,
            )
            runde == null && kategori == null -> HjemSkjerm(
                snittnivaa = historikk.snittnivaa(modell.medTrafikk),
                oktFerdig = historikk.oktFerdig(idag),
                onOkt = modell::aapneOkt,
                onVelg = modell::velgKategori,
                onSudoku = sudoku::aapne,
                onBevegelse = bevegelse::aapne,
                onStatistikk = { visStatistikk = true },
                onPrestasjoner = { visPrestasjoner = true },
                onOmAppen = { visOmAppen = true },
                nyeMerker = lager.nyeMerker,
                onNysgjerrig = lager::nysgjerrig,
                lagringFeilet = lager.lagringFeilet,
                versjon = versjon,
                lue = modell.lue,
                onLue = modell::flyttLua,
                onLueoppgave = modell::startLueoppgave,
            )
            runde == null -> NivaaSkjerm(
                navn = kategori!!.navn,
                ingress = "Ti oppgaver uten tidspress. Du kan få hint når du vil.",
                innhold = kategori::innhold,
                onStart = modell::start,
                onTilbake = modell::tilForsiden,
                forslag = historikk.nivaa(kategori).takeIf { historikk.harSvart(kategori) },
            )
            runde.ferdig -> OppsummeringSkjerm(
                runde = runde,
                nyeMerker = lager.nyeMerker,
                nivaaendringer = modell.nivaaendringer,
                antallSvar = historikk.antallSvar,
                medTrafikk = modell.medTrafikk,
                lagringFeilet = lager.lagringFeilet,
                onNyRunde = modell::start,
                onHjem = modell::tilForsiden,
            )
            else -> OppgaveSkjerm(
                runde = runde,
                inndata = modell.inndata,
                antallSvar = historikk.antallSvar,
                onTast = modell::tast,
                onSlett = modell::slett,
                onVelg = modell::velg,
                onHint = modell::visHint,
                onRegn = modell::regn,
                onSjekk = modell::sjekk,
                onNeste = modell::neste,
                onAvslutt = modell::avslutt,
            )
        }
    }
}

/** Øvelsen midt i dagens økt. */
@Composable
private fun Pause(ovelse: Ovelse, onSvar: (gjort: Boolean) -> Unit, onAvslutt: () -> Unit) {
    var visAvslutt by rememberSaveable { mutableStateOf(false) }
    if (visAvslutt) AvsluttDialog(onAvslutt = onAvslutt, onFortsett = { visAvslutt = false })
    BevegelseSkjerm(ovelse, tittel = "Pause", stoppregel = STOPPREGEL, onSvar = onSvar, onAvslutt = { visAvslutt = true })
}
