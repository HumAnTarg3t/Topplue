package no.topplue.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import java.time.LocalDate
import no.topplue.oppgaver.Bevegelsesrunde
import no.topplue.oppgaver.Hendelse
import no.topplue.oppgaver.Nivaa

class BevegelseViewModel(app: Application) : AndroidViewModel(app) {
    private val historikklager = app.historikklager

    var aapen by mutableStateOf(false)
        private set
    var runde by mutableStateOf<Bevegelsesrunde?>(null)
        private set

    fun aapne() {
        aapen = true
    }

    fun start(nivaa: Nivaa) {
        runde = Bevegelsesrunde(nivaa)
    }

    fun svar(gjort: Boolean) {
        val naa = runde ?: return
        historikklager.leggTil(Hendelse.Ovelsesvar(LocalDate.now(), naa.ovelse.type, naa.nivaa, gjort))
        runde = if (gjort) naa.gjort() else naa.hoppOver()
    }

    /** Viser det man har gjort. Har man ikke gjort noe ennå, går man tilbake til nivåvalget. */
    fun avslutt() {
        runde = runde?.avslutt()?.takeIf { it.gjorte.isNotEmpty() }
    }

    fun tilForsiden() {
        runde = null
        aapen = false
    }
}
