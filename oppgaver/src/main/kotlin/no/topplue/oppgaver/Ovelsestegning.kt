package no.topplue.oppgaver

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/** Et punkt i tegningen. x går mot høyre og y oppover. Gulvet er på 0, og en voksen er omtrent 100 høy. */
data class Punkt(val x: Double, val y: Double) {
    operator fun plus(p: Punkt) = Punkt(x + p.x, y + p.y)
    operator fun minus(p: Punkt) = Punkt(x - p.x, y - p.y)
    operator fun times(tall: Double) = Punkt(x * tall, y * tall)
    val lengde: Double get() = hypot(x, y)
}

/** En arm eller et bein, fra kroppen til hånda eller ankelen. [ledd] er albuen eller kneet. */
data class Lem(val feste: Punkt, val ledd: Punkt, val ende: Punkt)

/** En person sett fra siden. [ansikt] er retningen ansiktet peker. */
data class Stilling(
    val hode: Punkt,
    val ansikt: Punkt,
    val skulder: Punkt,
    val hofte: Punkt,
    val arm: Lem,
    /** Det beinet som er lengst unna, kommer først. */
    val bein: List<Lem>,
    val taer: List<Punkt>,
    val lukkedeOyne: Boolean = false,
) {
    val punkter: List<Punkt> get() = listOf(hode, skulder, hofte, arm.ledd, arm.ende) + bein.flatMap { listOf(it.ledd, it.ende) } + taer
}

/** De to stillingene i en øvelse. [pil] viser hvilken vei man beveger seg, og [vegg] er hvor veggen står. */
data class Tegning(val start: Stilling, val slutt: Stilling, val pil: Pair<Punkt, Punkt>, val vegg: Double? = null)

const val HODERADIUS = 7.0

/** Så høyt over gulvet er midten av streken når en fot, et kne eller ei hånd ligger på gulvet. */
internal const val PAA_GULVET = 2.0
internal const val LAAR = 24.0
internal const val LEGG = 24.0
internal const val KROPP = 30.0
internal const val OVERARM = 15.0
internal const val UNDERARM = 16.0
internal const val FOT = 12.0
private const val NAKKE = 12.0

private val FRAM = Punkt(1.0, 0.0)
private val BAK = Punkt(-1.0, 0.0)
private val NED = Punkt(0.0, -1.0)

/** Retningen som er [grader] framover fra rett opp. */
private fun retning(grader: Double) = (grader * PI / 180).let { Punkt(sin(it), cos(it)) }

/** Finner kneet eller albuen når begge endene er kjent. Leddet bøyes [mot] den siden. */
private fun lem(feste: Punkt, ende: Punkt, ovre: Double, nedre: Double, mot: Punkt): Lem {
    val linje = ende - feste
    val avstand = linje.lengde
    require(avstand <= ovre + nedre) { "Rekker ikke fra $feste til $ende" }
    val langs = (ovre * ovre - nedre * nedre + avstand * avstand) / (2 * avstand)
    val ut = sqrt(ovre * ovre - langs * langs)
    val enhet = linje * (1 / avstand)
    val side = Punkt(-enhet.y, enhet.x).let { if (it.x * mot.x + it.y * mot.y >= 0) it else it * -1.0 }
    return Lem(feste, feste + enhet * langs + side * ut, ende)
}

private fun arm(skulder: Punkt, haand: Punkt, mot: Punkt = BAK) = lem(skulder, haand, OVERARM, UNDERARM, mot)

private fun hengende(skulder: Punkt) = arm(skulder, skulder + Punkt(2.0, -30.8))

private fun bein(hofte: Punkt, ankel: Punkt) = lem(hofte, ankel, LAAR, LEGG, FRAM)

/** En person med ryggen [lening] grader framover. Hodet holdes litt rettere enn ryggen når [hodelening] er mindre. */
private fun person(
    hofte: Punkt,
    lening: Double,
    bein: List<Lem>,
    taer: List<Punkt>,
    hodelening: Double = lening,
    lukkedeOyne: Boolean = false,
    arm: (Punkt) -> Lem = ::hengende,
): Stilling {
    val skulder = hofte + retning(lening) * KROPP
    val opp = retning(hodelening)
    return Stilling(skulder + opp * NAKKE, Punkt(opp.y, -opp.x), skulder, hofte, arm(skulder), bein, taer, lukkedeOyne)
}

private val ANKEL = Punkt(0.0, PAA_GULVET)
private val TAA = Punkt(FOT, PAA_GULVET)
private val STAAENDE_HOFTE = Punkt(0.0, PAA_GULVET + LAAR + LEGG - 0.005)
private val staaende = person(STAAENDE_HOFTE, 0.0, listOf(bein(STAAENDE_HOFTE, ANKEL)), listOf(TAA))

internal val kneboytegning = Punkt(-14.5, 28.0).let { hofte ->
    Tegning(
        staaende,
        person(hofte, 35.0, listOf(bein(hofte, ANKEL)), listOf(TAA), hodelening = 15.0) { arm(it, it + Punkt(30.5, 0.0), NED) },
        pil = Punkt(-27.0, 66.0) to Punkt(-27.0, 42.0),
    )
}

/** Strak kropp fra [ankel] til skulderen, [lening] grader framover. */
private fun strak(ankel: Punkt, taa: Punkt, lening: Double, haand: Punkt, albue: Punkt): Stilling {
    val hofte = ankel + retning(lening) * (LAAR + LEGG - 0.01)
    return person(hofte, lening, listOf(bein(hofte, ankel)), listOf(taa)) { arm(it, haand, albue) }
}

internal val veggtegning = Punkt(37.0, 76.0).let { haand ->
    Tegning(strak(ANKEL, TAA, 5.0, haand, NED), strak(ANKEL, TAA, 18.0, haand, NED), pil = Punkt(-10.0, 72.0) to Punkt(10.0, 72.0), vegg = haand.x)
}

internal val taategning = (Punkt(0.0, PAA_GULVET) to Punkt(72.5, PAA_GULVET)).let { (taa, haand) ->
    val ankel = taa + Punkt(-3.0, sqrt(FOT * FOT - 9.0))
    Tegning(strak(ankel, taa, 75.9, haand, BAK), strak(ankel, taa, 88.3, haand, BAK), pil = Punkt(40.0, 46.0) to Punkt(40.0, 28.0))
}

/** Kroppen er strak fra knærne, og leggene hviler bak. */
private fun paaKnaerne(lening: Double, haand: Punkt): Stilling {
    val kne = Punkt(0.0, PAA_GULVET)
    val hofte = kne + retning(lening) * LAAR
    val ankel = kne + retning(-75.0) * LEGG
    return person(hofte, lening, listOf(Lem(hofte, kne, ankel)), listOf(ankel + retning(-115.0) * FOT)) { arm(it, haand, BAK) }
}

internal val knetegning = Punkt(44.5, PAA_GULVET).let { haand ->
    Tegning(paaKnaerne(55.3, haand), paaKnaerne(74.0, haand), pil = Punkt(26.0, 48.0) to Punkt(26.0, 30.0))
}

internal val taahevtegning = run {
    // Foten vipper om tærne.
    val ankel = TAA + retning(-42.0) * FOT
    val hofte = ankel + retning(4.0) * (LAAR + LEGG - 0.005)
    Tegning(staaende, person(hofte, 0.0, listOf(bein(hofte, ankel)), listOf(TAA)), pil = Punkt(-12.0, 14.0) to Punkt(-12.0, 38.0))
}

internal val utfalltegning = run {
    val fremst = Punkt(22.0, PAA_GULVET)
    val taer = listOf(Punkt(-27.0, PAA_GULVET), fremst + Punkt(FOT, 0.0))
    fun stilling(hofte: Punkt, haelvinkel: Double) =
        person(hofte, 0.0, listOf(bein(hofte, taer[0] + retning(haelvinkel) * FOT), bein(hofte, fremst)), taer)
    Tegning(stilling(Punkt(-2.0, 43.0), -30.0), stilling(Punkt(-2.0, 29.7), 0.0), pil = Punkt(-20.0, 74.0) to Punkt(-20.0, 52.0))
}

private fun ettBein(lukkedeOyne: Boolean): Tegning {
    val haand = Punkt(28.0, 68.0)
    val stotte = { skulder: Punkt -> arm(skulder, haand, NED) }
    val ankel = Punkt(-19.5, 19.0)
    val loftet = bein(STAAENDE_HOFTE, ankel)
    // Foten står vinkelrett på leggen.
    val legg = (ankel - loftet.ledd) * (1 / LEGG)
    val taer = listOf(ankel + Punkt(-legg.y, legg.x) * FOT, TAA)
    return Tegning(
        person(STAAENDE_HOFTE, 0.0, staaende.bein, staaende.taer, arm = stotte),
        person(STAAENDE_HOFTE, 0.0, listOf(loftet) + staaende.bein, taer, lukkedeOyne = lukkedeOyne, arm = stotte),
        pil = Punkt(-30.0, 4.0) to Punkt(-30.0, 22.0),
        vegg = haand.x,
    )
}

internal val ettBeintegning = ettBein(lukkedeOyne = false)
internal val lukkedeOynetegning = ettBein(lukkedeOyne = true)
