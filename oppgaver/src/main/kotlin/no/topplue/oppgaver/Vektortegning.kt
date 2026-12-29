package no.topplue.oppgaver

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Fargene i skilt og kryss. De er like i lyst og mørkt tema, for et stoppskilt er rødt om natta også. */
enum class Farge(val rgb: Int) {
    ROED(0xD0021B), BLAA(0x0A4DA8), GUL(0xFFD100), GROENN(0x1E8E3E), HVIT(0xFFFFFF), SVART(0x111111), GRAA(0x9AA0A6),
    ASFALT(0x5F6368), GRESS(0xA8D5A2), FORTAU(0xD5D8DB), FORSTE(0x0B57D0), ANDRE(0xF9AB00), TREDJE(0x9334E6),
}

enum class Justering { VENSTRE, MIDT, HOYRE }

/** En del av en tegning. Stiene er skrevet som i SVG, med x mot høyre og y nedover. */
sealed interface Lag {
    data class Flate(val sti: String, val farge: Farge) : Lag

    data class Strek(val sti: String, val farge: Farge, val bredde: Double, val rund: Boolean = true) : Lag

    /** Fet tekst med midten, eller den siden [justering] sier, på [x]. [y] er grunnlinja og [hoyde] er høyden på en stor bokstav. Blir den bredere enn [maksBredde], presses den sammen. */
    data class Skrift(val tekst: String, val x: Double, val y: Double, val hoyde: Double, val farge: Farge, val maksBredde: Double, val justering: Justering = Justering.MIDT) : Lag

    /** [lag] forstørret med [skala], dreid [grader] med klokka om sitt eget nullpunkt, og flyttet til ([x], [y]). */
    data class Gruppe(val lag: List<Lag>, val x: Double, val y: Double, val skala: Double = 1.0, val grader: Double = 0.0) : Lag
}

data class Vektortegning(val bredde: Double, val hoyde: Double, val lag: List<Lag>)

/** Et bilde som hører til spørsmålet. [beskrivelse] sier det samme med ord, for den som ikke ser det. */
data class Bilde(val beskrivelse: String, val tegning: Vektortegning)

/** Med høyst to desimaler og punktum, slik stiene skal ha det. */
internal fun tall(verdi: Double): String = "${(verdi * 100).roundToInt() / 100.0}"

internal fun sirkel(x: Double, y: Double, radius: Double): String = tall(radius).let { r ->
    "M${tall(x - radius)} ${tall(y)} A$r $r 0 1 0 ${tall(x + radius)} ${tall(y)} A$r $r 0 1 0 ${tall(x - radius)} ${tall(y)} Z"
}

internal fun rektangel(x: Double, y: Double, bredde: Double, hoyde: Double, runding: Double = 0.0): String {
    if (runding == 0.0) return "M${tall(x)} ${tall(y)} h${tall(bredde)} v${tall(hoyde)} h${tall(-bredde)} Z"
    val r = tall(runding)
    val b = tall(bredde - 2 * runding)
    val h = tall(hoyde - 2 * runding)
    return "M${tall(x + runding)} ${tall(y)} h$b a$r $r 0 0 1 $r $r v$h a$r $r 0 0 1 -$r $r h-$b a$r $r 0 0 1 -$r -$r v-$h a$r $r 0 0 1 $r -$r Z"
}

/** Punktet på en sirkel, der 0 grader er rett opp og gradene øker med klokka. */
internal fun paaSirkel(x: Double, y: Double, radius: Double, grader: Double): Pair<Double, Double> =
    (grader * PI / 180).let { x + radius * sin(it) to y - radius * cos(it) }
