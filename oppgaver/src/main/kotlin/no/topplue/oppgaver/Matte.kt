package no.topplue.oppgaver

import kotlin.math.abs

/** Matte på 8. trinn etter kapittel 3 og 5–9 i docs/metodeguide.md. */
internal val matte: Map<Nivaa, List<Oppgavelager>> = mapOf(
    Nivaa.EN to listOf(::negativeTall, ::regnerekkefolge, ::prosentAvTall, ::brokLikNevner, ::plussSkriftlig, ::minusSkriftlig),
    Nivaa.TO to listOf(
        ::brokUlikNevner, ::brokGange, ::brokDele, ::primtall, ::potens, ::kvadratrot, ::likningEnSide, ::avslag, ::gangeSkriftlig,
    ),
    Nivaa.TRE to listOf(::likningBeggeSider, ::likningMedBrok, ::ulikhet, ::potensregel, ::gammelPris, ::deleSkriftlig),
)

/** Negative tall skal stå i parentes når de kommer rett etter et regnetegn. */
internal fun iParentes(tall: Int): String = if (tall < 0) "(${tall.norsk()})" else tall.norsk()

/** Et ledd som legges til eller trekkes fra: « + 5» eller « − 5». */
internal fun ledd(tall: Int): String = " ${if (tall < 0) MINUS else '+'} ${abs(tall).norsk()}"

private const val HEVEDE_SIFRE = "⁰¹²³⁴⁵⁶⁷⁸⁹"

internal fun potens(grunntall: Int, eksponent: Int): String =
    "$grunntall" + eksponent.toString().map { HEVEDE_SIFRE[it.digitToInt()] }.joinToString("")

internal fun Int.opphoydI(eksponent: Int): Int = (1..eksponent).fold(1) { produkt, _ -> produkt * this }
