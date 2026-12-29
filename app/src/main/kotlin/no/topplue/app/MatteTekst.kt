package no.topplue.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import kotlin.math.max
import no.topplue.oppgaver.MAANEDER

/** Står i stedet for tallene i en brøk som ikke er skrevet ferdig. */
const val TOM_PLASS = '□'

private const val DEL = """\([^()]*\)|[\dx\u00A0□]+"""
private val spesielle = Regex("""($DEL)/($DEL)|√($DEL)""")

private const val HULL = "___"
private const val HEVET = "⁰¹²³⁴⁵⁶⁷⁸⁹"

/** Hvilke deler av en tekst som er engelske. Ellers leser skjermleseren engelske ord med norsk uttale. */
val LocalEngelskeDeler = compositionLocalOf<(String) -> List<IntRange>> { { emptyList() } }

/** Som [opplest], med de engelske delene merket. Et hull heter «blank» på engelsk, som i «fill in the blank». */
private fun opplest(tekst: String, engelsk: List<IntRange>): AnnotatedString = buildAnnotatedString {
    var forrige = 0
    for (del in engelsk) {
        append(opplest(tekst.substring(forrige, del.first)))
        withStyle(SpanStyle(localeList = LocaleList("en"))) { append(tekst.substring(del).replace(HULL, "blank")) }
        forrige = del.last + 1
    }
    append(opplest(tekst.substring(forrige)))
}

/** Skjermlesere hopper ofte over regnetegn og piler, så vi skriver dem ut som ord. */
fun opplest(tekst: String): String = tekst
    .replace(Regex("[$HEVET]+")) { m -> " opphøyd i " + m.value.map { HEVET.indexOf(it) }.joinToString("") }
    .replace(spesielle) { m ->
        val (teller, nevner, rot) = m.destructured
        if (rot.isNotEmpty()) "kvadratroten av ${rot.trim('(', ')')}" else "${teller.trim('(', ')')} delt på ${nevner.trim('(', ')')}"
    }
    .replace("$TOM_PLASS", "tom plass")
    .replace(" · ", " ganger ")
    .replace(" : ", " delt på ")
    .replace(" − ", " minus ")
    .replace(" + ", " pluss ")
    .replace(" = ", " er lik ")
    .replace(" ≈ ", " er tilnærmet lik ")
    .replace(" < ", " er mindre enn ")
    .replace(" > ", " er større enn ")
    .replace("−", "minus ")
    .replace(" → ", ", så ")
    .replace(", ?", ", og så?")
    .replace(HULL, "tom plass")

private val mellomromFoerEnhet = Regex("""(?<=\d) (?=%|(kr|mil|[kdcm]?m|[kh]?g|[dcm]?l|min|s)(?!\p{L}))|(?<=\bkl\.|\buke) (?=\d)""")

/** «7. februar» og «2. pinsedag» */
private val mellomromIDato = Regex("""(?<=\d\.) (?=(${MAANEDER.joinToString("|")}|juledag|påskedag|pinsedag)(?!\p{L}))""")

/** Det som står etter likhetstegnet i formelen til en rett linje, for eksempel «3x − 18». */
private val formel = Regex("""(?<== )(−?\d*x [+−] \d+|−?\d+ [+−] \d*x)(?! [+−·:])""")

/** Det som hører sammen, skal stå på samme linje: aldri «25» på én linje og «%» på den neste. Det gjelder også datoer og leddene i en formel. */
internal fun medFasteMellomrom(tekst: String) = tekst.replace(mellomromFoerEnhet, "\u00A0").replace(mellomromIDato, "\u00A0")
    .replace(formel) { it.value.replace(' ', '\u00A0') }

/** Tekst der brøker får vannrett brøkstrek og rottegn dekker hele uttrykket, som i skolebøkene. */
@Composable
fun MatteTekst(tekst: String, stil: TextStyle, modifier: Modifier = Modifier, farge: Color = Color.Unspecified) {
    val blekk = farge.takeOrElse { stil.color.takeOrElse { LocalContentColor.current } }
    val engelsk = LocalEngelskeDeler.current(tekst)
    // En contentDescription er ren tekst, så språket må stå i selve teksten.
    val medLesetekst = if (engelsk.isEmpty()) {
        modifier.semantics { contentDescription = opplest(tekst) }
    } else {
        modifier.clearAndSetSemantics { text = opplest(tekst, engelsk) }
    }
    val treff = spesielle.findAll(tekst).toList()
    if (treff.isEmpty()) {
        Text(medFasteMellomrom(tekst), medLesetekst, style = stil, color = blekk)
        return
    }
    val maaler = rememberTextMeasurer()
    val delstil = stil.copy(fontSize = stil.fontSize * 0.85f, lineHeight = TextUnit.Unspecified, textAlign = TextAlign.Center, color = blekk)
    val innhold = mutableMapOf<String, InlineTextContent>()
    val merket = buildAnnotatedString {
        var forrige = 0
        with(LocalDensity.current) {
            for ((nr, m) in treff.withIndex()) {
                append(medFasteMellomrom(tekst.substring(forrige, m.range.first)))
                forrige = m.range.last + 1
                val (teller, nevner, rot) = m.destructured
                val id = "del$nr"
                if (rot.isEmpty()) {
                    val (t, n) = listOf(teller, nevner).map { it.trim('(', ')') }
                    val (mt, mn) = listOf(t, n).map { maaler.measure(it, delstil, maxLines = 1).size }
                    val bredde = max(mt.width, mn.width) + 8.dp.roundToPx()
                    val hoyde = mt.height + mn.height + 2.dp.roundToPx()
                    innhold[id] = InlineTextContent(Placeholder(bredde.toSp(), hoyde.toSp(), PlaceholderVerticalAlign.TextCenter)) { Brokbilde(t, n, delstil, blekk) }
                } else {
                    val r = rot.trim('(', ')')
                    val rotstil = delstil.copy(fontSize = stil.fontSize)
                    val mr = maaler.measure(r, rotstil, maxLines = 1).size
                    val krok = mr.height / 2
                    innhold[id] = InlineTextContent(Placeholder((mr.width + krok + 4.dp.roundToPx()).toSp(), (mr.height + 4.dp.roundToPx()).toSp(), PlaceholderVerticalAlign.TextCenter)) {
                        Rotbilde(r, rotstil, krok.toFloat(), blekk)
                    }
                }
                appendInlineContent(id, m.value)
            }
        }
        append(medFasteMellomrom(tekst.substring(forrige)))
    }
    // Uten fast linjehøyde får linjer med brøk den plassen de trenger.
    Text(merket, medLesetekst, style = stil.copy(lineHeight = TextUnit.Unspecified), color = blekk, inlineContent = innhold)
}

@Composable
private fun Brokbilde(teller: String, nevner: String, stil: TextStyle, farge: Color) {
    // Hele uttrykket leses opp samlet, så delene skal ikke være egne elementer for skjermlesere.
    Column(Modifier.fillMaxSize().padding(horizontal = 2.dp).clearAndSetSemantics {}, Arrangement.Center, Alignment.CenterHorizontally) {
        Text(teller, style = stil, maxLines = 1, softWrap = false)
        Box(Modifier.fillMaxWidth().height(2.dp).background(farge))
        Text(nevner, style = stil, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun Rotbilde(innhold: String, stil: TextStyle, krok: Float, farge: Color) {
    val kant = with(LocalDensity.current) { krok.toDp() }
    Box(
        Modifier.fillMaxSize().drawBehind {
            val tykkelse = 2.dp.toPx()
            val topp = tykkelse
            val tegn = Path().apply {
                moveTo(0f, size.height * 0.6f)
                lineTo(krok * 0.25f, size.height * 0.52f)
                lineTo(krok * 0.5f, size.height * 0.9f)
                lineTo(krok * 0.85f, topp)
                lineTo(size.width, topp)
            }
            drawPath(tegn, farge, style = Stroke(tykkelse, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }.padding(start = kant).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) { Text(innhold, style = stil, maxLines = 1, softWrap = false) }
}
