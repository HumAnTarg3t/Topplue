package no.topplue.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import no.topplue.oppgaver.Nivaa
import no.topplue.oppgaver.Runde
import no.topplue.oppgaver.Vurdering

private const val MAKS_TEGN = 8

class RundeViewModel : ViewModel() {
    var runde by mutableStateOf<Runde?>(null)
        private set
    var inndata by mutableStateOf("")
        private set

    fun start(nivaa: Nivaa) {
        runde = Runde.hoderegning(nivaa)
        inndata = ""
    }

    fun avslutt() {
        runde = null
        inndata = ""
    }

    fun tast(tegn: Char) = endreInndata { gammel ->
        when {
            gammel.length >= MAKS_TEGN -> gammel
            tegn == ',' && ',' in gammel -> gammel
            tegn == ',' && gammel.isEmpty() -> "0,"
            gammel == "0" && tegn != ',' -> tegn.toString()
            else -> gammel + tegn
        }
    }

    fun slett() = endreInndata { it.dropLast(1) }

    fun visHint() = endreRunde(Runde::visHint)

    fun sjekk() = endreRunde { it.svar(inndata) }

    fun neste() {
        endreRunde(Runde::neste)
        inndata = ""
    }

    private fun endreInndata(endring: (String) -> String) {
        inndata = endring(inndata)
        endreRunde { if (it.vurdering == Vurdering.IkkeEtTall) it.copy(vurdering = null) else it }
    }

    private fun endreRunde(endring: (Runde) -> Runde) {
        runde = runde?.let(endring)
    }
}
