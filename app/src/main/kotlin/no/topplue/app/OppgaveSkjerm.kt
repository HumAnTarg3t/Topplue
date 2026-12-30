package no.topplue.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import no.topplue.oppgaver.Kategori
import no.topplue.oppgaver.ANTALL_HINT
import no.topplue.oppgaver.Arkutregning
import no.topplue.oppgaver.Figur
import no.topplue.oppgaver.HINT_PER_STEG
import no.topplue.oppgaver.Linjeutregning
import no.topplue.oppgaver.Oppgave
import no.topplue.oppgaver.Runde
import no.topplue.oppgaver.Svarform
import no.topplue.oppgaver.Utfall
import no.topplue.oppgaver.Utregning
import no.topplue.oppgaver.Vurdering
import no.topplue.oppgaver.engelskeDeler
import no.topplue.oppgaver.hintinnledning
import no.topplue.oppgaver.huskebeskjed
import no.topplue.oppgaver.kildemerknad
import no.topplue.oppgaver.kilder
import no.topplue.oppgaver.kommentar
import no.topplue.oppgaver.oppgavetype
import no.topplue.oppgaver.svarErSetning
import no.topplue.oppgaver.svarPaaEngelsk
import no.topplue.oppgaver.tips

@Composable
fun OppgaveSkjerm(
    runde: Runde,
    inndata: String,
    /** Alle svarene til nå. Styrer hvor ofte appen prøver å være morsom. */
    antallSvar: Int,
    onTast: (Char) -> Unit,
    onSlett: () -> Unit,
    onVelg: (String) -> Unit,
    onHint: () -> Unit,
    onRegn: ((Utregning) -> Utregning) -> Unit,
    onSjekk: () -> Unit,
    onNeste: () -> Unit,
    onAvslutt: () -> Unit,
) {
    var visAvslutt by rememberSaveable { mutableStateOf(false) }
    // Med bare én oppgave er det ingenting å miste.
    val spoerOmAvslutt = { if (runde.forLua) onAvslutt() else visAvslutt = true }
    BackHandler(onBack = spoerOmAvslutt)
    if (visAvslutt) AvsluttDialog(onAvslutt = onAvslutt, onFortsett = { visAvslutt = false })
    var visTips by rememberSaveable(runde.indeks) { mutableStateOf(false) }
    val tips = runde.oppgave.tips
    if (visTips && tips != null) TipsArk(tips, runde.oppgave, onLukk = { visTips = false })

    val utregning = runde.utregning?.takeIf { !runde.besvart }
    val valg = (runde.oppgave.form as? Svarform.Valg)?.alternativer.orEmpty()
    val valgbilder = runde.oppgave.valgbilder
    // Bilder og lange svar i trafikk tar mye plass. Der ruller svarene sammen med spørsmålet, og bare knappene står fast.
    val medBilde = valg.isNotEmpty() && runde.oppgave.bilde != null || valgbilder.isNotEmpty()
    val rullendeValg = !runde.besvart && (runde.oppgave.oppgavetype.kategori == Kategori.TRAFIKK || medBilde)
    val knapper = @Composable {
        if (utregning != null) {
            HintOgSjekk(utregning.antallHint, kanSjekke(runde.oppgave.form, inndata), { onRegn(Utregning::visHint) }, onSjekk, maksHint = HINT_PER_STEG)
        } else {
            HintOgSjekk(runde.antallHint, kanSjekke(runde.oppgave.form, inndata), onHint, onSjekk)
        }
    }
    val kontroller = @Composable { modifier: Modifier, medValg: Boolean, medKnapper: Boolean ->
        if (runde.besvart) {
            Button(onNeste, modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text(
                    when {
                        runde.forLua -> if (runde.utfall.last() == Utfall.GALT) "Prøv en ny oppgave" else "Gi tilbake lua"
                        runde.utfall.size == runde.oppgaver.size -> "Se resultatet"
                        else -> "Neste oppgave"
                    },
                )
            }
        } else {
            Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (medKnapper) knapper()
                val onArktast = { tegn: Char -> onRegn { it.tast(tegn) } }
                val onArkslett = { onRegn(Utregning::slett) }
                when (utregning) {
                    is Arkutregning -> Talltaster(ekstratast = null, onArktast, onArkslett)
                    is Linjeutregning -> Regnetaster(utregning.ark.taster, onArktast, onArkslett, onNyLinje = { onRegn { (it as Linjeutregning).nyLinje() } })
                    null -> when (val form = runde.oppgave.form) {
                        is Svarform.Tall -> Talltaster(form.ekstratast, onTast, onSlett)
                        is Svarform.Tekst -> Bokstavtaster(onTast, onSlett)
                        is Svarform.Valg -> if (medValg) Svarspraak(runde.oppgave.svarPaaEngelsk) { Alternativer(form.alternativer, valgt = inndata, onVelg, valgbilder) }
                        is Svarform.Rekkefolge -> Ordvalg(form.ord, valgteOrd(inndata), onVelg)
                        // Ulikheter skrives på et linjeark.
                        Svarform.Ulikhet -> Unit
                    }
                }
            }
        }
    }

    val harTalltaster = !runde.besvart && (utregning != null || runde.oppgave.form is Svarform.Tall)

    val innhold = @Composable { modifier: Modifier, medValg: Boolean ->
        val uferdig = runde.vurdering == Vurdering.Ufullstendig
        when (utregning) {
            is Arkutregning -> Regneark(utregning, uferdig, onRute = { rute -> onRegn { (it as Arkutregning).trykk(rute) } }, modifier)
            is Linjeutregning -> Regnelinjer(utregning, runde.oppgave.instruks, uferdig, onLinje = { nr -> onRegn { (it as Linjeutregning).velg(nr) } }, modifier)
            null -> Innhold(runde, inndata, antallSvar, modifier) { if (medValg) Svarspraak(runde.oppgave.svarPaaEngelsk) { Alternativer(valg, valgt = inndata, onVelg, valgbilder) } }
        }
    }

    CompositionLocalProvider(LocalEngelskeDeler provides runde.oppgave::engelskeDeler) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = spoerOmAvslutt) {
                    Icon(painterResource(R.drawable.ic_lukk), contentDescription = "Avslutt runden")
                }
                Column(Modifier.weight(1f)) {
                    Text(if (runde.forLua) "Løs den for lua" else "Oppgave ${runde.indeks + 1} av ${runde.oppgaver.size}", style = MaterialTheme.typography.titleMedium)
                    // Her har ikke eleven valgt kategorien selv.
                    if (runde.kategori == null || runde.forLua) {
                        Text(runde.oppgave.oppgavetype.kategori.navn, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                // Tipset er det samme for alle oppgaver av samme type. Derfor teller det ikke som hint, og det kan leses etter at svaret er sjekket også.
                if (tips != null) OutlinedButton({ visTips = true }) { Text("Tips") }
            }
            if (!runde.forLua) Fremdrift(runde.utfall, runde.oppgaver.size, Modifier.padding(vertical = 8.dp))
            BoxWithConstraints(Modifier.fillMaxSize()) {
                if (maxWidth > maxHeight) {
                    // Er skjermen for lav til fem rader, står knappene under oppgaven og ikke over tastene.
                    val knapperUnderOppgaven = harTalltaster && maxHeight < LAV_TAST * 5 + 8.dp * 4
                    CompositionLocalProvider(LocalLaveTaster provides true) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                innhold(Modifier.weight(1f).fillMaxWidth(), false)
                                if (knapperUnderOppgaven) knapper()
                            }
                            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                                kontroller(Modifier, true, !knapperUnderOppgaven)
                            }
                        }
                    }
                } else {
                    Column {
                        innhold(Modifier.weight(1f).fillMaxWidth(), rullendeValg)
                        kontroller(Modifier.padding(top = 8.dp), !rullendeValg, true)
                    }
                }
            }
        }
    }
}

@Composable
private fun Innhold(runde: Runde, inndata: String, antallSvar: Int, modifier: Modifier, valg: @Composable () -> Unit) {
    val rulling = rememberScrollState()
    LaunchedEffect(runde.indeks, runde.besvart) { rulling.scrollTo(0) }
    LaunchedEffect(runde.antallHint, rulling.maxValue) {
        if (runde.antallHint in 1 until ANTALL_HINT && !runde.besvart) rulling.animateScrollTo(rulling.maxValue)
    }
    val oppgave = runde.oppgave
    BoxWithConstraints(modifier) {
        val bilde = oppgave.bilde.takeIf { !runde.besvart && oppgave.form is Svarform.Tall && maxHeight < PLASS_TIL_BILDE && LocalDensity.current.fontScale <= MAKS_SKRIFT_VED_BILDE }
        val bildebredde = maxWidth * 0.55f
        Column(Modifier.fillMaxWidth().verticalScroll(rulling), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (bilde != null) {
                // Talltastene tar mye av en lav skjerm. Da står bildet ved siden av spørsmålet og svaret, så alt synes på en gang.
                Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Bildevisning(bilde, Modifier.width(bildebredde), hoyde = minOf(220.dp, bildebredde * (bilde.tegning.hoyde / bilde.tegning.bredde).toFloat()))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        oppgave.instruks?.let { Text(it, Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center) }
                        Text(medFasteMellomrom(oppgave.sporsmal), Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        Svarfelt(inndata, oppgave.form)
                    }
                }
                Hintene(runde, antallSvar)
            } else {
                // Bildet i forklaringen viser det samme og litt til, så da trengs ikke bildet i spørsmålet.
                Sporsmal(oppgave, visBilde = (runde.vurdering as? Vurdering.Galt)?.bilde == null)
                if (runde.besvart) Tilbakemelding(runde, inndata, antallSvar) else {
                    valg()
                    // I flervalg vises valget på knappene.
                    if (oppgave.form !is Svarform.Valg) Svarspraak(oppgave.svarPaaEngelsk && inndata.isNotEmpty()) { Svarfelt(inndata, oppgave.form) }
                    Hintene(runde, antallSvar)
                }
            }
        }
    }
}

/** Høyden som trengs for å ha bilde, spørsmål og svar under hverandre. */
private val PLASS_TIL_BILDE = 370.dp

/** Med større skrift enn dette får ikke spørsmålet plass ved siden av bildet. */
private const val MAKS_SKRIFT_VED_BILDE = 1.3f

private const val MAKS_STORT_SPORSMAL = 60

@Composable
private fun Sporsmal(oppgave: Oppgave, visBilde: Boolean) {
    val stil = MaterialTheme.typography
    Column(Modifier.fillMaxWidth().padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        oppgave.instruks?.let {
            MatteTekst(it, stil.titleMedium.copy(textAlign = TextAlign.Center), Modifier.fillMaxWidth())
        }
        if (visBilde) oppgave.bilde?.let { Bildevisning(it) }
        if (oppgave.form is Svarform.Tall || oppgave.instruks != null && oppgave.bilde == null) {
            val stor = when (oppgave.sporsmal.length) {
                in 0..12 -> stil.displayMedium
                in 13..24 -> stil.headlineLarge
                else -> stil.headlineSmall
            }
            Regnestykke(oppgave.sporsmal, stor.copy(textAlign = TextAlign.Center), Modifier.fillMaxWidth())
        } else {
            Text(
                medFasteMellomrom(oppgave.sporsmal),
                // Spørsmål med bilde eller mye tekst trenger plassen til noe annet enn store bokstaver.
                style = if (oppgave.bilde == null && oppgave.sporsmal.length <= MAKS_STORT_SPORSMAL) stil.headlineMedium else stil.titleLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Hintene(runde: Runde, antallSvar: Int) {
    if (runde.vurdering == Vurdering.Ufullstendig) {
        Text(
            "Skriv ferdig tallet før du sjekker svaret.",
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    val losning = runde.oppgave.losning
    if (runde.antallHint >= 1) Hint(1, losning.hint1, innledning = hintinnledning(antallSvar))
    if (runde.antallHint >= 2) Hint(2, losning.hint2, losning.figur)
    if (runde.antallHint >= 3) Utregning(losning, sjekk = null)
}

/** Uttalen av et svar følger oppgaven og ikke ordet, for ellers hører man hvilket svar som er riktig. */
@Composable
private fun Svarspraak(engelsk: Boolean, innhold: @Composable () -> Unit) {
    CompositionLocalProvider(LocalEngelskeDeler provides { if (engelsk) listOf(it.indices) else emptyList() }, innhold)
}

@Composable
private fun Svarfelt(inndata: String, form: Svarform) {
    val skrives = form is Svarform.Tall || form is Svarform.Tekst
    val hoyde = with(LocalDensity.current) { MaterialTheme.typography.displaySmall.lineHeight.toDp() } + 16.dp
    val stil = if (skrives && inndata.isNotEmpty()) MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum") else MaterialTheme.typography.titleLarge
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
            contentDescription = if (inndata.isEmpty()) "Svaret ditt er tomt" else "Svaret ditt"
        },
    ) {
        MatteTekst(
            when {
                inndata.isEmpty() -> if (skrives) "Skriv svaret" else "Trykk på ordene i riktig rekkefølge"
                form is Svarform.Tall -> form.vis(if (inndata.endsWith('/')) inndata + TOM_PLASS else inndata)
                else -> inndata
            },
            stil.copy(textAlign = TextAlign.Center),
            farge = if (inndata.isEmpty()) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
            // Feltet er like høyt med og uten svar, så skjermen ikke hopper når eleven begynner å skrive.
            modifier = Modifier.heightIn(min = hoyde).wrapContentHeight().padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun Hint(nummer: Int, tekst: String, figur: Figur? = null, innledning: String? = null) {
    Boks(MaterialTheme.colorScheme.secondaryContainer, Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        Text("Hint $nummer", style = MaterialTheme.typography.labelLarge)
        innledning?.let { Text(it, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic) }
        MatteTekst(tekst, MaterialTheme.typography.bodyLarge)
        when (figur) {
            is Figur.Maanedssirkel -> Maanedssirkel(figur.start)
            is Figur.Alfabetutsnitt -> Alfabetutsnitt(figur)
            null -> Unit
        }
    }
}

@Composable
private fun Tilbakemelding(runde: Runde, inndata: String, antallSvar: Int) {
    val oppgave = runde.oppgave
    val galt = runde.vurdering as? Vurdering.Galt
    val hva = if (oppgave.form is Svarform.Rekkefolge) "rekkefølge" else "svar"
    var visUtregning by rememberSaveable(runde.indeks) { mutableStateOf(galt != null) }
    var visAndre by rememberSaveable(runde.indeks) { mutableStateOf(false) }

    Boks(
        if (galt == null) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.errorContainer,
        Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        // Et svar som er en egen setning, står etter kolon og får bare ett punktum.
        val kolon = if (oppgave.svarErSetning) ":" else ""
        val vis = { svar: String -> oppgave.vis(svar).removeSuffix(".") }
        MatteTekst(
            when {
                galt != null -> "Ikke helt. Riktig $hva er$kolon ${vis(oppgave.svar)}."
                oppgave.svarErSetning -> "Riktig! ${vis(oppgave.svar)}."
                else -> "Riktig! ${if (hva == "svar") "Svaret" else "Rekkefølgen"} er ${vis(oppgave.svar)}."
            },
            MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        )
        oppgave.valgbilder[oppgave.svar]?.let { Bildevisning(it, hoyde = 130.dp) }
        (runde.vurdering as? Vurdering.Riktig)?.merknad?.let { MatteTekst(it, MaterialTheme.typography.bodyLarge) }
        if (galt != null) {
            MatteTekst("Du svarte$kolon ${vis(inndata)}.", MaterialTheme.typography.bodyLarge)
            galt.forklaring?.let { MatteTekst(it, MaterialTheme.typography.bodyLarge) }
            galt.bilde?.let { (bilde, tekst) ->
                Bildevisning(bilde, hoyde = 200.dp)
                for (linje in tekst) Text(linje, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            }
        }
        kommentar(runde.utfall.last(), antallSvar)?.let { Text(it, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic) }
    }
    // Beskjeden står før utregningen, så den synes uten å rulle.
    runde.huskebeskjed?.let {
        Boks(MaterialTheme.colorScheme.primaryContainer, Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            Text(it, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
    }
    // Har eleven bare skrevet svaret, er det ingen utregning å vise.
    val feil = galt?.ruter ?: (runde.vurdering as? Vurdering.Riktig)?.ruter.orEmpty()
    val egen = runde.utregning?.takeIf { it.svar == inndata && (it.harMellomregning || feil.isNotEmpty()) }
    when (egen) {
        is Arkutregning -> FerdigRegneark(egen, feil)
        is Linjeutregning -> FerdigeRegnelinjer(egen, feil)
        null -> Unit
    }
    if (visUtregning) {
        Utregning(oppgave.losning, oppgave.sjekk)
        if (visAndre) {
            oppgave.andreMaater.forEach { Utregning(it, sjekk = null) }
        } else if (oppgave.andreMaater.isNotEmpty()) {
            TextButton({ visAndre = true }) { Text("Vis en annen måte") }
        }
    } else {
        TextButton({ visUtregning = true }) { Text(if (oppgave.form is Svarform.Tall && egen == null) "Vis utregningen" else "Vis løsningen") }
    }
    Kildeboks("Sjekk selv", oppgave.kilder, oppgave.oppgavetype.kategori.kildemerknad)
}

@Composable
fun AvsluttDialog(onAvslutt: () -> Unit, onFortsett: () -> Unit) {
    AlertDialog(
        onDismissRequest = onFortsett,
        title = { Text("Avslutte nå?") },
        text = { Text("Svarene du har gitt, er lagret. Resten av oppgavene forsvinner.") },
        confirmButton = { TextButton(onAvslutt) { Text("Avslutt") } },
        dismissButton = { TextButton(onFortsett) { Text("Fortsett") } },
    )
}
