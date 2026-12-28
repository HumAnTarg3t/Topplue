package no.topplue.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import no.topplue.oppgaver.Kategori
import no.topplue.oppgaver.MINUS
import no.topplue.oppgaver.Nivaa
import no.topplue.oppgaver.Runde
import no.topplue.oppgaver.SKILLETEGN
import no.topplue.oppgaver.Svarform
import no.topplue.oppgaver.Utregning
import no.topplue.oppgaver.Vurdering

private const val MAKS_TEGN = 8

/** Ordene eleven har valgt så langt i en rekkefølgeoppgave. */
fun valgteOrd(inndata: String): List<String> = if (inndata.isEmpty()) emptyList() else inndata.split(SKILLETEGN)

class RundeViewModel : ViewModel() {
    var kategori by mutableStateOf<Kategori?>(null)
        private set
    var runde by mutableStateOf<Runde?>(null)
        private set
    var inndata by mutableStateOf("")
        private set

    fun velgKategori(valgt: Kategori) {
        kategori = valgt
    }

    fun start(nivaa: Nivaa) {
        runde = kategori?.let { Runde.ny(it, nivaa) }
        inndata = ""
    }

    /** Går tilbake til nivåvalget. */
    fun avslutt() {
        runde = null
        inndata = ""
    }

    fun tilForsiden() {
        avslutt()
        kategori = null
    }

    fun tast(tegn: Char) = endreInndata { gammel ->
        when {
            // Minus kan trykkes når som helst, og et trykk til tar det bort.
            tegn == MINUS -> if (gammel.startsWith(MINUS)) gammel.drop(1) else "$MINUS$gammel"
            gammel.length >= MAKS_TEGN -> gammel
            tegn == '/' && (gammel.isEmpty() || '/' in gammel) -> gammel
            tegn == ',' && ',' in gammel -> gammel
            tegn == ',' && gammel.isEmpty() -> "0,"
            gammel == "0" && tegn != ',' -> tegn.toString()
            else -> gammel + tegn
        }
    }

    fun slett() = endreInndata { it.dropLast(1) }

    /** Velger et alternativ. I rekkefølgeoppgaver legges ordet til sist, eller fjernes hvis det alt er valgt. */
    fun velg(alternativ: String) = endreInndata { gammel ->
        when (runde?.oppgave?.form) {
            is Svarform.Valg -> alternativ
            is Svarform.Rekkefolge -> valgteOrd(gammel).let { if (alternativ in it) it - alternativ else it + alternativ }.joinToString(SKILLETEGN)
            else -> gammel
        }
    }

    fun visHint() = endreRunde(Runde::visHint)

    /** Endrer rutearket. Svaret på arket er alltid det som sjekkes. */
    fun regn(handling: (Utregning) -> Utregning) {
        endreRunde { it.regn(handling) }
        endreInndata { runde?.utregning?.svar ?: it }
    }

    fun sjekk() = endreRunde { it.svar(inndata) }

    fun neste() {
        endreRunde(Runde::neste)
        inndata = ""
    }

    private fun endreInndata(endring: (String) -> String) {
        inndata = endring(inndata)
        endreRunde { if (it.vurdering == Vurdering.Ufullstendig) it.copy(vurdering = null) else it }
    }

    private fun endreRunde(endring: (Runde) -> Runde) {
        runde = runde?.let(endring)
    }
}
