package no.topplue.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import no.topplue.oppgaver.Bevegelsesrunde
import no.topplue.oppgaver.Nivaa

class BevegelseViewModel : ViewModel() {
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

    fun gjort() {
        runde = runde?.gjort()
    }

    fun hoppOver() {
        runde = runde?.hoppOver()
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
