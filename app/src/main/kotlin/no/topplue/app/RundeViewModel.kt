package no.topplue.app

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import java.time.LocalDate
import java.time.LocalDateTime
import no.topplue.oppgaver.Hendelse
import no.topplue.oppgaver.Kategori
import no.topplue.oppgaver.MINUS
import no.topplue.oppgaver.Nivaa
import no.topplue.oppgaver.Ovelse
import no.topplue.oppgaver.PAUSE_ETTER
import no.topplue.oppgaver.Runde
import no.topplue.oppgaver.SKILLETEGN
import no.topplue.oppgaver.Svarform
import no.topplue.oppgaver.Utregning
import no.topplue.oppgaver.Vurdering
import no.topplue.oppgaver.dagensOkt
import no.topplue.oppgaver.medSvar

private const val MAKS_TEGN = 8
private const val MAKS_BOKSTAVER = 16
private const val MED_PAUSE = "medPause"
private const val MED_TRAFIKK = "medTrafikk"

/** Ordene eleven har valgt så langt i en rekkefølgeoppgave. */
fun valgteOrd(inndata: String): List<String> = if (inndata.isEmpty()) emptyList() else inndata.split(SKILLETEGN)

class RundeViewModel(app: Application) : AndroidViewModel(app) {
    private val historikklager = app.historikklager
    private val innstillinger = app.getSharedPreferences("innstillinger", Context.MODE_PRIVATE)

    /** Startsiden for dagens økt er åpen, eller økta er i gang. */
    var iOkt by mutableStateOf(false)
        private set

    /** Øvelsen midt i økta, mens den vises. */
    var pause by mutableStateOf<Ovelse?>(null)
        private set
    var medPause by mutableStateOf(innstillinger.getBoolean(MED_PAUSE, true))
        private set

    /** Trafikkregler i dagens økt må velges, for appen er også for dem som ikke kjører. */
    var medTrafikk by mutableStateOf(innstillinger.getBoolean(MED_TRAFIKK, false))
        private set

    /** Nivåene som ble endret da runden var ferdig. */
    var nyeNivaaer by mutableStateOf(emptyList<Hendelse.NyttNivaa>())
        private set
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
        val valgt = kategori ?: return
        velgNivaa(valgt, nivaa)
        runde = Runde.ny(valgt, nivaa, historikk = historikklager.historikk)
        inndata = ""
    }

    fun aapneOkt() {
        iOkt = true
    }

    fun startOkt() {
        runde = dagensOkt(historikklager.historikk, LocalDate.now(), medTrafikk = medTrafikk)
        inndata = ""
    }

    fun velgNivaa(kategori: Kategori, nivaa: Nivaa) {
        historikklager.oppdater { it.medValgtNivaa(kategori, nivaa, LocalDate.now()) }
    }

    fun velgPause(paa: Boolean) {
        medPause = paa
        innstillinger.edit { putBoolean(MED_PAUSE, paa) }
    }

    fun velgTrafikk(paa: Boolean) {
        medTrafikk = paa
        innstillinger.edit { putBoolean(MED_TRAFIKK, paa) }
    }

    fun svarPaaPause(gjort: Boolean) {
        pause?.let { historikklager.leggTil(Hendelse.Ovelsesvar(LocalDate.now(), it.type, it.nivaa, gjort)) }
        pause = null
    }

    /** Går tilbake til siden der runden ble startet. */
    fun avslutt() {
        if (runde?.ferdig == false) oppdaterNivaaer()
        runde = null
        pause = null
        inndata = ""
    }

    fun tilForsiden() {
        avslutt()
        kategori = null
        iOkt = false
    }

    fun tast(tegn: Char) = endreInndata { gammel ->
        when {
            // Minus kan trykkes når som helst, og et trykk til tar det bort.
            tegn == MINUS -> if (gammel.startsWith(MINUS)) gammel.drop(1) else "$MINUS$gammel"
            gammel.length >= (if (runde?.oppgave?.form is Svarform.Tekst) MAKS_BOKSTAVER else MAKS_TEGN) -> gammel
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

    /** Endrer arket. Svaret på arket er alltid det som sjekkes. */
    fun regn(handling: (Utregning) -> Utregning) {
        endreRunde { it.regn(handling) }
        endreInndata { runde?.utregning?.svar ?: it }
    }

    fun sjekk() {
        val varBesvart = runde?.besvart ?: return
        endreRunde { it.svar(inndata) }
        val naa = runde ?: return
        if (varBesvart || !naa.besvart) return
        historikklager.oppdater { it.medSvar(naa, LocalDateTime.now()) }
    }

    fun neste() {
        // To raske trykk skal ikke telle to ganger. Da ville beskjeden om nytt nivå bli borte.
        if (runde?.besvart != true) return
        endreRunde(Runde::neste)
        inndata = ""
        val naa = runde ?: return
        if (naa.ferdig) {
            oppdaterNivaaer()
            historikklager.meldMerker()
        } else if (iOkt && medPause && naa.utfall.size == PAUSE_ETTER) {
            pause = historikklager.historikk.nesteOvelse()
        }
    }

    private fun oppdaterNivaaer() {
        nyeNivaaer = historikklager.oppdater { it.medNyeNivaaer(LocalDate.now()) }.map { it as Hendelse.NyttNivaa }
    }

    private fun endreInndata(endring: (String) -> String) {
        inndata = endring(inndata)
        endreRunde { if (it.vurdering == Vurdering.Ufullstendig) it.copy(vurdering = null) else it }
    }

    private fun endreRunde(endring: (Runde) -> Runde) {
        runde = runde?.let(endring)
    }
}
