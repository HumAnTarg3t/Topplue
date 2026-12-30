package no.topplue.oppgaver

import java.io.File
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

private const val EKSEMPLER = 3

/** Lager heftet lærerne leser gjennom, med det samme innholdet som elevene ser i appen. */
class GjennomlesingTest {
    private fun String.html() = replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>")

    private fun Linje.html() = "<b>${regning.html()}</b>" + forklaring?.let { " <span>${it.html()}</span>" }.orEmpty()

    private fun Losning.html() = "<p><i>${navn.html()}</i></p><ol><li>${hint1.html()}</li><li>${hint2.html()}</li><li>" +
        (if (oppstilling.isEmpty()) "" else "<pre>${oppstilling.joinToString("\n").html()}</pre>") + "${linjer.joinToString("<br>") { it.html() }}</li></ol>"

    private fun Oppgave.html(): String {
        val valg = when (val form = form) {
            is Svarform.Valg -> "<p>Svarene å velge mellom: ${form.alternativer.joinToString(" / ") { it.html() + valgbilder[it]?.tegning?.svg().orEmpty() }}</p>"
            is Svarform.Rekkefolge -> "<p>Ordene som skal sorteres: ${form.ord.joinToString(", ").html()}</p>"
            else -> ""
        }
        val feil = if (kjenteFeil.isEmpty()) "" else "<p>Svarer eleven dette, sier appen:</p><ul>${kjenteFeil.joinToString("") { "<li>${vis(it.svar).html()}: ${it.forklaring.html()}${it.bilde?.let { b -> "<br>${b.bilde.tegning.svg()}<br>${b.tekst.joinToString("<br>") { t -> t.html() }}" }.orEmpty()}</li>" }}</ul>"
        return "<article>${bilde?.tegning?.svg().orEmpty()}<h4>${listOfNotNull(instruks, sporsmal).joinToString(": ").html()}</h4>$valg<p>Riktig svar: <b>${vis(svar).html()}</b></p>" +
            losning.html() + (sjekk?.let { "<p>Sjekk: ${it.html()}</p>" }.orEmpty()) + feil +
            (if (andreMaater.isEmpty()) "" else "<p>En annen måte:</p>" + andreMaater.joinToString("") { it.html() }) + "<p class=n>Merknad:</p></article>"
    }

    @Test
    fun `heftet har eksempler paa alle oppgavetypene`() {
        val random = Random(2026)
        val sett = mutableSetOf<Oppgavetype>()
        for (kategori in Kategori.entries) {
            val innhold = Oppgavetype.alle.filter { it.kategori == kategori }.joinToString("") { type ->
                val oppgaver = generateSequence { type.lager(random) }.take(500).distinctBy { it.noekkel }.take(EKSEMPLER).toList()
                assertEquals(EKSEMPLER, oppgaver.size, type.id)
                sett += type
                "<h2>Nivå ${type.nivaa.nummer}: ${type.navn.html()}</h2>" +
                    oppgaver.first().tips?.let { tips -> "<h3>Tips: ${tips.tittel.html()}</h3>" + tips.forklaring.joinToString("") { "<p>${it.html()}</p>" } }.orEmpty() + oppgaver.joinToString("") { it.html() }
            }
            val fil = File("build/gjennomlesing/${kategori.name.lowercase()}.html")
            fil.parentFile.mkdirs()
            fil.writeText(
                """<!doctype html><html lang="nb"><meta charset="utf-8"><meta name="viewport" content="width=device-width"><title>Topplue: ${kategori.navn}</title>
<style>body{font:15px/1.45 sans-serif;max-width:46em;margin:2em auto;padding:0 1em}article{border:1px solid #bbb;border-radius:8px;padding:.2em 1em;margin:1em 0;break-inside:avoid}h2{margin-top:2em}h4{font-size:1.15em;margin:.6em 0}svg{height:170px;margin-top:.8em}span{color:#555}.n{border-top:1px dashed #bbb;padding:.4em 0 1.6em;color:#777}</style>
<h1>${kategori.navn}</h1><p>$EKSEMPLER eksempler på hver oppgavetype i appen Topplue. Punkt 1, 2 og 3 er de tre hintene, og det tredje er hele løsningen. Se etter feil, uklare forklaringer og metoder som ikke er slik dere lærer dem bort. Skriv i merknadsfeltet.</p>$innhold</html>""",
            )
        }
        assertEquals(Oppgavetype.alle.toSet(), sett)
    }
}
