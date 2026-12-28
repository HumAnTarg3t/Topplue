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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { TopplueTema { TopplueApp() } }
    }
}

@Composable
private fun TopplueApp(modell: RundeViewModel = viewModel()) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val runde = modell.runde
        val kategori = modell.kategori
        when {
            kategori == null -> HjemSkjerm(onVelg = modell::velgKategori)
            runde == null -> NivaaSkjerm(kategori, onStart = modell::start, onTilbake = modell::tilForsiden)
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
