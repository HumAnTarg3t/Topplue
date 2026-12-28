package no.topplue.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import no.topplue.oppgaver.Nivaa
import no.topplue.oppgaver.STOPPREGEL
import no.topplue.oppgaver.Sudokustorrelse
import no.topplue.oppgaver.bevegelse

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { TopplueTema { TopplueApp() } }
    }
}

@Composable
private fun TopplueApp(
    modell: RundeViewModel = viewModel(),
    sudoku: SudokuViewModel = viewModel(),
    bevegelse: BevegelseViewModel = viewModel(),
) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val runde = modell.runde
        val kategori = modell.kategori
        val brett = sudoku.spill
        val ovelser = bevegelse.runde
        when {
            brett != null -> SudokuSkjerm(brett, onEndre = sudoku::endre, onNyttBrett = sudoku::nyttBrett, onLukk = sudoku::lukk)
            sudoku.aapen -> NivaaSkjerm(
                navn = "Sudoku",
                ingress = "Ett brett uten tidspress. Du kan få hint når du vil.",
                innhold = { nivaa ->
                    val paabegynt = sudoku.lagret(nivaa)?.takeIf { it.harSvart }
                    Sudokustorrelse.paa(nivaa).beskrivelse + if (paabegynt == null) "" else ".\nFortsett på brettet ditt: ${paabegynt.tomme} tomme ruter igjen"
                },
                onStart = sudoku::start,
                onTilbake = sudoku::tilForsiden,
            )
            ovelser != null && ovelser.ferdig -> BevegelseFerdig(ovelser, onNyRunde = { bevegelse.start(ovelser.nivaa) }, onHjem = bevegelse::tilForsiden)
            ovelser != null -> BevegelseSkjerm(ovelser, onGjort = bevegelse::gjort, onHoppOver = bevegelse::hoppOver, onAvslutt = bevegelse::avslutt)
            bevegelse.aapen -> NivaaSkjerm(
                navn = "Bevegelse",
                ingress = "Fem korte øvelser uten klokke. Du teller selv, og du kan hoppe over det du vil.",
                innhold = Nivaa::bevegelse,
                onStart = bevegelse::start,
                onTilbake = bevegelse::tilForsiden,
                merknad = STOPPREGEL,
            )
            kategori == null -> HjemSkjerm(onVelg = modell::velgKategori, onSudoku = sudoku::aapne, onBevegelse = bevegelse::aapne)
            runde == null -> NivaaSkjerm(
                navn = kategori.navn,
                ingress = "Ti oppgaver uten tidspress. Du kan få hint når du vil.",
                innhold = kategori::innhold,
                onStart = modell::start,
                onTilbake = modell::tilForsiden,
            )
            runde.ferdig -> OppsummeringSkjerm(
                runde = runde,
                onNyRunde = { modell.start(runde.nivaa) },
                onHjem = modell::tilForsiden,
            )
            else -> OppgaveSkjerm(
                runde = runde,
                inndata = modell.inndata,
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
