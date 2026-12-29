package no.topplue.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import no.topplue.oppgaver.Merke
import no.topplue.oppgaver.Sudokusjekk
import no.topplue.oppgaver.Sudokuspill
import no.topplue.oppgaver.Sudokustorrelse

private val STOERSTE_RUTE = 72.dp

/** Blir det trangere enn dette, må eleven rulle i stedet for at rutene blir enda mindre. */
private val MINSTE_BRETT = 280.dp

@Composable
fun SudokuSkjerm(spill: Sudokuspill, nyeMerker: List<Merke>, onEndre: ((Sudokuspill) -> Sudokuspill) -> Unit, onNyttBrett: () -> Unit, onLukk: () -> Unit) {
    BackHandler(onBack = onLukk)
    var spoer by rememberSaveable { mutableStateOf(false) }
    if (spoer) NyttBrettDialog(onNytt = { spoer = false; onNyttBrett() }, onFortsett = { spoer = false })

    // På små telefoner er det ikke plass til både hintet, tastene og hele brettet. Da viker tastene til eleven velger en rute.
    var leserHint by rememberSaveable { mutableStateOf(false) }
    val velgRute = { rute: Int -> leserHint = false; onEndre { it.velg(rute) } }
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
        val liggende = maxWidth > maxHeight
        val trangt = !liggende && maxHeight < plassTilAlt(spill.storrelse)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onLukk) { Icon(painterResource(R.drawable.ic_tilbake), contentDescription = "Tilbake til nivåvalget. Brettet blir lagret.") }
                Text("Sudoku, nivå ${spill.storrelse.nivaa.nummer}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                // Liggende er det lite plass i høyden, og alle tallene må synes.
                if (liggende && !spill.ferdig) Skrivevalg(spill.skriverNotat, onEndre, Modifier.weight(1f))
                if (!spill.ferdig) TextButton({ if (spill.harSvart) spoer = true else onNyttBrett() }) { Text("Nytt brett") }
            }
            if (liggende) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Tilpasset(spill.storrelse, Modifier.weight(1f).fillMaxHeight()) { Brett(spill, it, velgRute) }
                    Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Melding(spill, nyeMerker)
                        Kontroller(spill, onEndre, onNyttBrett, onLukk, medSkrivevalg = false, onHint = { onEndre(Sudokuspill::visHint) })
                    }
                }
            } else {
                Tilpasset(spill.storrelse, Modifier.weight(1f).fillMaxWidth()) { Brett(spill, it, velgRute) }
                Melding(spill, nyeMerker)
                val onHint = { leserHint = true; onEndre(Sudokuspill::visHint) }
                if (trangt && leserHint && spill.hint != null) {
                    Hintknapper(spill, onHint, onTaster = { leserHint = false })
                } else {
                    Kontroller(spill, onEndre, onNyttBrett, onLukk, medSkrivevalg = true, onHint = onHint)
                }
            }
        }
    }
}

/** Høyden som trengs når hint, taster og hele brettet skal synes samtidig: topplinja, knappene, valget mellom tall og notat, tastene og hintet. */
@Composable
private fun plassTilAlt(storrelse: Sudokustorrelse): Dp {
    val taster = if (storrelse.side > 6) 112.dp else 52.dp
    val hint = with(LocalDensity.current) { 110.sp.toDp() } + 32.dp
    return 56.dp + 64.dp + 56.dp + taster + hint + 8.dp + MINSTE_BRETT
}

/** Knappene mens eleven leser et hint og tastene er borte. */
@Composable
private fun Hintknapper(spill: Sudokuspill, onHint: () -> Unit, onTaster: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Hintknapp(spill.antallHint, spill.maksHint, SISTE_HINT, onHint, Modifier.weight(1f))
        Button(onTaster, Modifier.weight(1f).heightIn(min = 56.dp)) { Text("Vis tastene", textAlign = TextAlign.Center) }
    }
}

private const val SISTE_HINT = "Vis tallet"

/** Gjør brettet så stort som det er plass til. [innhold] får bredden på én rute. */
@Composable
private fun Tilpasset(storrelse: Sudokustorrelse, modifier: Modifier, innhold: @Composable (Dp) -> Unit) {
    BoxWithConstraints(modifier) {
        val bredde = min(maxWidth, maxOf(maxHeight, MINSTE_BRETT))
        Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            innhold(min(bredde / storrelse.side, STOERSTE_RUTE))
        }
    }
}

@Composable
private fun Kontroller(
    spill: Sudokuspill,
    onEndre: ((Sudokuspill) -> Sudokuspill) -> Unit,
    onNyttBrett: () -> Unit,
    onLukk: () -> Unit,
    medSkrivevalg: Boolean,
    onHint: () -> Unit,
) {
    if (spill.ferdig) {
        Button(onNyttBrett, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Nytt brett") }
        OutlinedButton(onLukk, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Velg nivå") }
        return
    }
    HintOgSjekk(
        spill.antallHint, spill.harSvart, onHint, { onEndre(Sudokuspill::sjekk) },
        maksHint = spill.maksHint, sisteHint = SISTE_HINT,
    )
    if (medSkrivevalg) Skrivevalg(spill.skriverNotat, onEndre, Modifier.fillMaxWidth())
    val slett = 0
    val taster = (1..spill.storrelse.side) + slett
    for (rad in taster.chunked(if (taster.size > 7) 5 else taster.size)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (t in rad) {
                if (t == slett) {
                    Tast({ onEndre(Sudokuspill::slett) }, Modifier.weight(1f)) { Slettetast("Slett") }
                } else {
                    Tast({ onEndre { it.tast(t) } }, Modifier.weight(1f)) { TastTekst("$t") }
                }
            }
        }
    }
}

@Composable
private fun Skrivevalg(skriverNotat: Boolean, onEndre: ((Sudokuspill) -> Sudokuspill) -> Unit, modifier: Modifier) {
    SingleChoiceSegmentedButtonRow(modifier) {
        listOf("Skriv tall", "Skriv notat").forEachIndexed { nr, tekst ->
            SegmentedButton(
                selected = skriverNotat == (nr == 1),
                onClick = { onEndre { it.velgNotat(nr == 1) } },
                shape = SegmentedButtonDefaults.itemShape(nr, 2),
                // Standardfargen er den samme som på hintene.
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            ) { Text(tekst) }
        }
    }
}

/** Det som gjelder nå: svaret på «Sjekk svaret», et hint, eller hva eleven kan gjøre. */
@Composable
private fun Melding(spill: Sudokuspill, nyeMerker: List<Merke>) {
    val farger = MaterialTheme.colorScheme
    val hint = spill.hint
    when (val sjekk = spill.sjekk) {
        Sudokusjekk.Riktig -> Meldingsboks(
            farger.tertiaryContainer, "Riktig! Du har løst hele brettet.",
            when (spill.brukteHint) { 0 -> "Du klarte det uten hint."; 1 -> "Du brukte ett hint."; else -> "Du brukte ${spill.brukteHint} hint." } + merketekst(nyeMerker),
        )
        is Sudokusjekk.Uferdig -> Meldingsboks(
            farger.tertiaryContainer, "Alt er riktig så langt",
            if (sjekk.tomme == 1) "Det er én tom rute igjen." else "Det er ${sjekk.tomme} tomme ruter igjen.",
        )
        is Sudokusjekk.Galt -> Meldingsboks(farger.errorContainer, "Ikke helt", sjekk.forklaring)
        null -> if (hint != null) {
            Meldingsboks(farger.secondaryContainer, if (spill.maksHint > 1) "Hint ${spill.antallHint} av ${spill.maksHint}" else "Hint", hint.tekst)
        } else {
            Beskjed(veiledning(spill), farger.onSurfaceVariant)
        }
    }
}

/** Under brettet er det liten plass, så her står bare navnene. */
private fun merketekst(nye: List<Merke>): String = when (nye.size) {
    0 -> ""
    1 -> "\nNytt merke: «${nye[0].navn}»."
    2 -> "\nNye merker: «${nye[0].navn}» og «${nye[1].navn}»."
    else -> "\nDu fikk ${nye.size} nye merker. De står under Prestasjoner."
}

private fun veiledning(spill: Sudokuspill): String {
    val valgt = spill.valgt
    return when {
        valgt == null -> "Hver rad, kolonne og boks skal ha tallene fra 1 til ${spill.storrelse.side}. Trykk på en tom rute for å begynne."
        spill.erGitt(valgt) -> "Dette tallet sto der fra start, så det kan ikke endres."
        spill.skriverNotat -> "Noter små tall som kan passe i ruta. Trykk på tallet igjen for å ta det bort."
        else -> "Hver rad, kolonne og boks skal ha tallene fra 1 til ${spill.storrelse.side}."
    }
}

@Composable
private fun Meldingsboks(farge: Color, tittel: String, tekst: String) {
    Boks(farge, Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        Text(tittel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(tekst, style = MaterialTheme.typography.bodyLarge)
    }
}

// Brettet

@Composable
private fun Brett(spill: Sudokuspill, rutestorrelse: Dp, onVelg: (Int) -> Unit) {
    val storrelse = spill.storrelse
    val (tynn, tykk) = MaterialTheme.colorScheme.outline to MaterialTheme.colorScheme.onSurface
    Column(
        Modifier.size(rutestorrelse * storrelse.side).drawWithContent {
            drawContent()
            // Først de tynne strekene, så de tykke rundt boksene ligger øverst.
            for (tykke in listOf(false, true)) for (nr in 0..storrelse.side) {
                val plass = nr * rutestorrelse.toPx()
                val bredde = if (tykke) 2.5.dp.toPx() else 1.dp.toPx()
                val farge = if (tykke) tykk else tynn
                if ((nr % storrelse.bokshoyde == 0) == tykke) drawLine(farge, Offset(0f, plass), Offset(size.width, plass), bredde)
                if ((nr % storrelse.boksbredde == 0) == tykke) drawLine(farge, Offset(plass, 0f), Offset(plass, size.height), bredde)
            }
        },
    ) {
        for (rad in 0 until storrelse.side) {
            Row {
                for (kolonne in 0 until storrelse.side) {
                    val rute = rad * storrelse.side + kolonne
                    Sudokurute(spill, rute, rutestorrelse) { onVelg(rute) }
                }
            }
        }
    }
}

@Composable
private fun Sudokurute(spill: Sudokuspill, rute: Int, storrelse: Dp, onVelg: () -> Unit) {
    val farger = MaterialTheme.colorScheme
    val hint = spill.hint
    val valgt = spill.valgt == rute
    val gal = rute in (spill.sjekk as? Sudokusjekk.Galt)?.ruter.orEmpty()
    val kryss = rute in hint?.kryss.orEmpty()
    val (bakgrunn, skrift) = when {
        gal -> farger.errorContainer to farger.onErrorContainer
        valgt -> farger.primaryContainer to farger.onPrimaryContainer
        rute == hint?.rute || rute in hint?.grunner.orEmpty() -> farger.secondaryContainer to farger.onSecondaryContainer
        rute in hint?.omraade.orEmpty() -> farger.secondaryContainer.copy(alpha = 0.45f) to farger.onSurface
        // Raden, kolonnen og boksen til den valgte ruta, så de er lette å følge på store brett.
        hint == null && spill.valgt?.let { spill.storrelse.deler(it, rute) } == true -> farger.surfaceVariant.copy(alpha = 0.55f) to farger.onSurface
        else -> farger.surface to farger.onSurface
    }
    val ramme = when {
        rute == hint?.rute || rute in hint?.grunner.orEmpty() && rute !in hint?.omraade.orEmpty() -> farger.secondary
        gal -> farger.error
        valgt -> farger.primary
        else -> null
    }
    Box(
        Modifier
            .size(storrelse)
            .background(farger.surface)
            .background(bakgrunn)
            .then(if (ramme == null) Modifier else Modifier.border(3.dp, ramme))
            .clickable(enabled = !spill.ferdig, onClick = onVelg)
            .drawWithContent { drawContent(); if (kryss) kryss(farger.onSecondaryContainer) }
            .clearAndSetSemantics {
                contentDescription = opplestRute(spill, rute, gal, kryss)
                selected = valgt
                role = Role.Button
                if (!spill.ferdig) onClick { onVelg(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        val tall = spill.tall[rute]
        when {
            tall > 0 -> Siffer("$tall", storrelse * 0.55f, if (spill.erGitt(rute)) FontWeight.Bold else FontWeight.Normal, if (spill.erGitt(rute) || gal) skrift else farger.primary)
            spill.notater[rute].isNotEmpty() -> Notater(spill.notater[rute], spill.storrelse, storrelse, skrift)
        }
    }
}

/** Hvert notat har sin faste plass, så de er lette å finne igjen. */
@Composable
private fun Notater(notater: Set<Int>, storrelse: Sudokustorrelse, rutestorrelse: Dp, farge: Color) {
    val del = rutestorrelse * 0.9f / storrelse.boksbredde
    Column {
        for (rad in (1..storrelse.side).chunked(storrelse.boksbredde)) {
            Row {
                for (t in rad) Box(Modifier.size(del, rutestorrelse * 0.9f / storrelse.bokshoyde), contentAlignment = Alignment.Center) {
                    if (t in notater) Siffer("$t", minOf(rutestorrelse * 0.29f, 20.dp), FontWeight.Medium, farge)
                }
            }
        }
    }
}

/** Sifrene følger størrelsen på ruta og ikke skriftstørrelsen på telefonen, for ellers får de ikke plass. */
@Composable
private fun Siffer(tekst: String, hoyde: Dp, tykkelse: FontWeight, farge: Color) {
    val storrelse = with(LocalDensity.current) { hoyde.toSp() }
    Text(tekst, color = farge, style = TextStyle(fontSize = storrelse, lineHeight = storrelse, fontWeight = tykkelse, fontFeatureSettings = "tnum"), softWrap = false)
}

private fun ContentDrawScope.kryss(farge: Color) {
    val kant = size.width * 0.32f
    val bredde = 2.dp.toPx()
    drawLine(farge, Offset(kant, kant), Offset(size.width - kant, size.height - kant), bredde)
    drawLine(farge, Offset(size.width - kant, kant), Offset(kant, size.height - kant), bredde)
}

private fun opplestRute(spill: Sudokuspill, rute: Int, gal: Boolean, kryss: Boolean): String = listOfNotNull(
    spill.storrelse.plass(rute).replaceFirstChar { it.uppercaseChar() },
    if (spill.tall[rute] > 0) "${spill.tall[rute]}" else "tom",
    "sto der fra start".takeIf { spill.erGitt(rute) },
    spill.notater[rute].takeIf { it.isNotEmpty() && spill.tall[rute] == 0 }?.let { "notert ${it.sorted().joinToString(" ")}" },
    "galt".takeIf { gal },
    "krysset ut".takeIf { kryss },
).joinToString()

@Composable
private fun NyttBrettDialog(onNytt: () -> Unit, onFortsett: () -> Unit) {
    AlertDialog(
        onDismissRequest = onFortsett,
        title = { Text("Begynne på et nytt brett?") },
        text = { Text("Det du har skrevet på dette brettet, blir borte.") },
        confirmButton = { TextButton(onNytt) { Text("Nytt brett") } },
        dismissButton = { TextButton(onFortsett) { Text("Fortsett") } },
    )
}
