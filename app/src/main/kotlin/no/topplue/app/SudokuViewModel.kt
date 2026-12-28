package no.topplue.app

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import java.time.LocalDate
import no.topplue.oppgaver.Hendelse
import no.topplue.oppgaver.Nivaa
import no.topplue.oppgaver.Sudokubrett
import no.topplue.oppgaver.Sudokuspill
import no.topplue.oppgaver.Sudokustorrelse

/** Holder på brettet eleven løser. Ett brett i hver størrelse ligger lagret på telefonen til det er løst. */
class SudokuViewModel(app: Application) : AndroidViewModel(app) {
    private val historikklager = app.historikklager
    private val lager = app.getSharedPreferences("sudoku", Context.MODE_PRIVATE)

    var aapen by mutableStateOf(false)
        private set
    var spill by mutableStateOf<Sudokuspill?>(null)
        private set

    fun aapne() {
        aapen = true
    }

    fun lagret(nivaa: Nivaa): Sudokuspill? = lager.getString(Sudokustorrelse.paa(nivaa).name, null)?.let(Sudokuspill::fraTekst)

    /** Fortsetter på det lagrede brettet, eller lager et nytt. */
    fun start(nivaa: Nivaa) = vis(lagret(nivaa) ?: nytt(Sudokustorrelse.paa(nivaa)))

    fun nyttBrett() {
        spill?.let { vis(nytt(it.storrelse)) }
    }

    fun endre(handling: (Sudokuspill) -> Sudokuspill) {
        spill?.let { vis(handling(it)) }
    }

    /** Går tilbake til nivåvalget. */
    fun lukk() {
        spill = null
    }

    fun tilForsiden() {
        lukk()
        aapen = false
    }

    private fun nytt(storrelse: Sudokustorrelse) = Sudokuspill(Sudokubrett.nytt(storrelse))

    private fun vis(nytt: Sudokuspill) {
        if (nytt.ferdig && spill?.ferdig == false) {
            historikklager.leggTil(Hendelse.Sudokulost(LocalDate.now(), nytt.storrelse, nytt.brukteHint))
            historikklager.meldMerker()
        }
        spill = nytt
        val navn = nytt.storrelse.name
        lager.edit { if (nytt.ferdig) remove(navn) else putString(navn, nytt.tilTekst()) }
    }
}
