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
import kotlin.random.Random
import no.topplue.oppgaver.Hendelse
import no.topplue.oppgaver.Kategori
import no.topplue.oppgaver.Nivaa
import no.topplue.oppgaver.Nivaaendring
import no.topplue.oppgaver.Ovelse
import no.topplue.oppgaver.PAUSE_ETTER
import no.topplue.oppgaver.Runde
import no.topplue.oppgaver.Rundestart
import no.topplue.oppgaver.SKILLETEGN
import no.topplue.oppgaver.Svarform
import no.topplue.oppgaver.Utfall
import no.topplue.oppgaver.Utregning
import no.topplue.oppgaver.Vurdering
import no.topplue.oppgaver.lueoppgave
import no.topplue.oppgaver.medSvar
import no.topplue.oppgaver.nivaaendringer
import no.topplue.oppgaver.skriv
import no.topplue.oppgaver.tilTekst

private const val MED_PAUSE = "medPause"
private const val MED_TRAFIKK = "medTrafikk"
private const val HAR_LUE = "harLue"
private const val START = "start"
private const val OPPGAVE = "oppgave"

/** Ordene eleven har valgt så langt i en rekkefølgeoppgave. */
fun valgteOrd(inndata: String): List<String> = if (inndata.isEmpty()) emptyList() else inndata.split(SKILLETEGN)

class RundeViewModel(app: Application) : AndroidViewModel(app) {
    private val historikklager = app.historikklager
    private val innstillinger = app.getSharedPreferences("innstillinger", Context.MODE_PRIVATE)

    /** Runden som er i gang, så den kan fortsette selv om Android lukker appen. */
    private val lagretRunde = app.lagretRunde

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

    /** Mister figuren på forsiden lua, er den borte til eleven har løst en oppgave, også om appen lukkes. */
    var lue by mutableStateOf(if (innstillinger.getBoolean(HAR_LUE, true)) Lue.PAA else Lue.AV)
        private set

    /** Nivåene i kategoriene i runden, før og etter at den ble ferdig. */
    var nivaaendringer by mutableStateOf(emptyList<Nivaaendring>())
        private set
    var kategori by mutableStateOf<Kategori?>(null)
        private set
    var runde by mutableStateOf<Runde?>(null)
        private set
    var inndata by mutableStateOf("")
        private set

    init {
        Rundestart.fortsett(lagretRunde.getString(START, null).orEmpty(), lagretRunde.getString(OPPGAVE, null).orEmpty(), historikklager.historikk, LocalDateTime.now())?.let {
            runde = it.runde
            inndata = it.inndata
            kategori = it.start.kategori
            iOkt = it.start.kategori == null
            if (it.pause && medPause) pause = historikklager.historikk.nesteOvelse()
        }
    }

    fun velgKategori(valgt: Kategori) {
        kategori = valgt
    }

    fun start(nivaa: Nivaa) {
        val valgt = kategori ?: return
        velgNivaa(valgt, nivaa)
        start(valgt, nivaa)
    }

    fun aapneOkt() {
        iOkt = true
    }

    fun startOkt() {
        start(kategori = null, nivaa = null)
    }

    private fun start(kategori: Kategori?, nivaa: Nivaa?) {
        val historikk = historikklager.historikk
        val start = Rundestart(LocalDateTime.now(), Random.nextLong(), kategori, nivaa, medTrafikk, historikk.hendelser.size)
        val ny = start.lag(historikk)
        lagretRunde.edit { clear().putString(START, start.tilTekst(ny)) }
        runde = ny
        inndata = ""
    }

    fun flyttLua(ny: Lue) {
        lue = ny
        innstillinger.edit { putBoolean(HAR_LUE, ny == Lue.PAA || ny == Lue.KOMMER_TILBAKE) }
    }

    /** Denne lagres ikke. Lukker Android appen, står figuren der fortsatt uten lue og har en ny oppgave. */
    fun startLueoppgave() {
        lagretRunde.edit { clear() }
        runde = lueoppgave(historikklager.historikk, medTrafikk)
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
        // Etter oppgaven for lua sier vi ikke noe om nivåer. Det kommer etter neste runde.
        if (runde?.ferdig == false && runde?.forLua == false) oppdaterNivaaer()
        lagretRunde.edit { clear() }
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
        runde?.oppgave?.form?.skriv(gammel, tegn) ?: gammel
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
        if (naa.forLua && naa.utfall.last() != Utfall.GALT) flyttLua(Lue.KOMMER_TILBAKE)
    }

    fun neste() {
        // To raske trykk skal ikke telle to ganger. Da ville beskjeden om nytt nivå bli borte.
        if (runde?.besvart != true) return
        if (runde?.forLua == true) {
            if (lue == Lue.AV) return startLueoppgave()
            historikklager.meldMerker()
            return tilForsiden()
        }
        inndata = ""
        endreRunde(Runde::neste)
        val naa = runde ?: return
        if (naa.ferdig) {
            lagretRunde.edit { clear() }
            oppdaterNivaaer()
            historikklager.meldMerker()
        } else if (iOkt && medPause && naa.utfall.size == PAUSE_ETTER) {
            pause = historikklager.historikk.nesteOvelse()
        }
    }

    private fun oppdaterNivaaer() {
        val foer = historikklager.historikk
        historikklager.oppdater { it.medNyeNivaaer(LocalDate.now()) }
        nivaaendringer = nivaaendringer(runde ?: return, foer, historikklager.historikk)
    }

    private fun endreInndata(endring: (String) -> String) {
        inndata = endring(inndata)
        endreRunde { if (it.vurdering == Vurdering.Ufullstendig) it.copy(vurdering = null) else it }
    }

    private fun endreRunde(endring: (Runde) -> Runde) {
        val ny = runde?.let(endring) ?: return
        runde = ny
        if (!ny.ferdig) lagretRunde.edit { putString(OPPGAVE, ny.tilTekst(inndata)) }
    }
}
