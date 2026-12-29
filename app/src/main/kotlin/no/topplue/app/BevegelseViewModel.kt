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
import no.topplue.oppgaver.Bevegelsesrunde
import no.topplue.oppgaver.Hendelse
import no.topplue.oppgaver.Nivaa
import no.topplue.oppgaver.fortsettBevegelse
import no.topplue.oppgaver.ovelsesstart

private const val START = "start"

class BevegelseViewModel(app: Application) : AndroidViewModel(app) {
    private val historikklager = app.historikklager
    private val lager = app.getSharedPreferences("bevegelse", Context.MODE_PRIVATE)

    /** Øvelsene som er i gang, så de kan fortsette selv om Android lukker appen. */
    var runde by mutableStateOf(lager.getString(START, null)?.let { fortsettBevegelse(it, historikklager.historikk, LocalDateTime.now()) })
        private set
    var aapen by mutableStateOf(runde != null)
        private set

    fun aapne() {
        aapen = true
    }

    fun start(nivaa: Nivaa) {
        lager.edit { putString(START, nivaa.ovelsesstart(historikklager.historikk, LocalDateTime.now())) }
        runde = Bevegelsesrunde(nivaa)
    }

    fun svar(gjort: Boolean) {
        val naa = paagaar() ?: return
        historikklager.leggTil(Hendelse.Ovelsesvar(LocalDate.now(), naa.ovelse.type, naa.nivaa, gjort))
        vis(if (gjort) naa.gjort() else naa.hoppOver())
    }

    /** Viser det man har gjort. Har man ikke gjort noe ennå, går man tilbake til nivåvalget. */
    fun avslutt() {
        val naa = paagaar() ?: return
        vis(naa.avslutt().takeIf { it.gjorte.isNotEmpty() })
    }

    /** Null når runden er ferdig, så to raske trykk ikke teller to ganger. */
    private fun paagaar() = runde?.takeIf { !it.ferdig }

    private fun vis(ny: Bevegelsesrunde?) {
        if (ny == null || ny.ferdig) lager.edit { clear() }
        if (ny?.ferdig == true) historikklager.meldMerker()
        runde = ny
    }

    fun tilForsiden() {
        runde = null
        aapen = false
    }
}
