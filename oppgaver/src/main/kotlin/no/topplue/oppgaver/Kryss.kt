package no.topplue.oppgaver

import kotlin.random.Random
import no.topplue.oppgaver.Farge.ANDRE
import no.topplue.oppgaver.Farge.ASFALT
import no.topplue.oppgaver.Farge.FORSTE
import no.topplue.oppgaver.Farge.GRESS
import no.topplue.oppgaver.Farge.HVIT
import no.topplue.oppgaver.Farge.SVART
import no.topplue.oppgaver.Farge.TREDJE
import no.topplue.oppgaver.Lag.Flate
import no.topplue.oppgaver.Lag.Gruppe
import no.topplue.oppgaver.Lag.Skrift
import no.topplue.oppgaver.Lag.Strek

/** Vegene ut fra et kryss, med klokka fra toppen av tegningen. Bil A kommer alltid nedenfra. [retning] er sett fra bil A. */
internal enum class Arm(val retning: String) {
    OVER("rett imot bil A"), HOYRE("fra høyre for bil A"), NEDE("nedenfra"), VENSTRE("fra venstre for bil A");

    fun videre(antall: Int): Arm = entries[(ordinal + antall) % entries.size]

    /** Så mange grader tegningen av en som kommer nedenfra, må dreies. */
    val grader: Double get() = (ordinal - NEDE.ordinal) * 90.0
}

internal enum class Sving(val tekst: String, val steg: Int) {
    VENSTRE("skal til venstre", 1), RETT_FRAM("skal rett fram", 2), HOYRE("skal til høyre", 3)
}

/** De som er med i krysset. [navn] er slik det står inne i en setning, og [merke] står på taket av bilen. */
internal enum class Hvem(val navn: String, val merke: String, val farge: Farge) {
    A("bil A", "A", FORSTE), B("bil B", "B", ANDRE), C("bil C", "C", TREDJE), SYKLIST("syklisten", "", ANDRE)
}

internal data class Trafikant(val hvem: Hvem, val fra: Arm, val sving: Sving) {
    val til: Arm get() = fra.videre(sving.steg)
}

/** Hvorfor en trafikant må vike for en annen, og hvor det står. */
internal data class Vikegrunn(val forklaring: String, val hjemmel: Hjemmel)

/**
 * Et kryss sett ovenfra. De som kommer fra en veg i [vikeskilt], har skiltet Vikeplikt, og de andre er på forkjørsveg.
 * Er [vikeskilt] tom, er det ingen skilt, og da gjelder reglene i trafikkreglene § 7.
 */
internal data class Kryss(val veger: Set<Arm>, val trafikanter: List<Trafikant>, val vikeskilt: Set<Arm> = emptySet()) {
    /** Om de to kommer i vegen for hverandre: De skal ut samme veg, eller sporene krysser hverandre. */
    fun krysser(a: Trafikant, b: Trafikant): Boolean {
        if (a.til == b.til) return true
        // Inn- og utkjøringene ligger etter hverandre rundt krysset. Vi kjører på høyre side, så innkjøringen kommer først med klokka.
        val (fra, til) = listOf(2 * a.fra.ordinal, 2 * a.til.ordinal + 1).sorted()
        return (2 * b.fra.ordinal in fra..til) != (2 * b.til.ordinal + 1 in fra..til)
    }

    /** Grunnen til at [a] har vikeplikt for [b], eller null når den ikke har det. */
    fun vikegrunn(a: Trafikant, b: Trafikant): Vikegrunn? {
        if (!krysser(a, b)) return null
        val navn = storForbokstav(a.hvem.navn)
        val harSkilt = a.fra in vikeskilt
        if (harSkilt != b.fra in vikeskilt) return if (!harSkilt) null else Vikegrunn(
            "$navn har skiltet Vikeplikt, og skal vike for trafikken fra begge sider på vegen som krysser.", SKILT_VIKEPLIKT,
        )
        return when (b.fra) {
            a.fra.videre(3) -> Vikegrunn(
                "$navn har ${b.hvem.navn} på høyre side, og skal vike for kjøretøy som kommer fra høyre." +
                    if (Hvem.SYKLIST in listOf(a.hvem, b.hvem)) " En sykkel er også et kjøretøy." else "",
                VIKE_HOYRE,
            )
            a.fra.videre(2) -> if (a.sving != Sving.VENSTRE) null else Vikegrunn(
                "$navn skal svinge til venstre foran ${b.hvem.navn}. Midt i svingen kommer ${b.hvem.navn} på høyre side, og da er det vikeplikt.", VIKE_HOYRE,
            )
            else -> null
        }
    }

    fun vikerFor(a: Trafikant, blant: List<Trafikant> = trafikanter): Trafikant? = blant.firstOrNull { it != a && vikegrunn(a, it) != null }

    /**
     * Trafikkreglene sier at du skal vike for den som kommer fra høyre, også når sporene ikke møtes.
     * Slike kryss er vanskelige å svare på, så vi bruker dem ikke.
     */
    val erTydelig: Boolean
        get() = trafikanter.all { a -> a.fra in veger && a.til in veger && trafikanter.all { b -> a == b || b.fra == a.fra.videre(2) || krysser(a, b) } }

    /** Hvem som kan kjøre først, så hvem som kan kjøre etterpå. Null når alle må vente på hverandre. */
    fun rekkefolge(): List<List<Trafikant>>? {
        var igjen = trafikanter
        return buildList {
            while (igjen.isNotEmpty()) {
                val frie = igjen.filter { vikerFor(it, igjen) == null }.ifEmpty { return null }
                add(frie)
                igjen = igjen - frie.toSet()
            }
        }
    }

    fun bilde(): Bilde = Bilde(beskrivelse(), Vektortegning(SIDE, SIDE, tegn()))

    private fun beskrivelse(): String = buildString {
        append(if (veger.size == 4) "Et kryss med fire veger sett ovenfra." else "Et kryss med tre veger sett ovenfra. Sett fra bil A går det ingen veg ${MANGLER.getValue(Arm.entries.first { it !in veger })}.")
        for (t in trafikanter) append(if (t.hvem == Hvem.A) " Bil A ${t.sving.tekst}." else " ${storForbokstav(t.hvem.navn)} kommer ${t.fra.retning} og ${t.sving.tekst}.")
        append(if (vikeskilt.isEmpty()) " Det er ingen skilt." else " " + trafikanter.joinToString(" ") { "${storForbokstav(it.hvem.navn)} har skiltet ${skilt(it.fra).navn}." })
    }

    private fun skilt(arm: Arm) = if (arm in vikeskilt) Skilt.VIKEPLIKT else Skilt.FORKJORSVEG

    private fun tegn(): List<Lag> = buildList {
        addAll(vegkryss(veger))
        if (vikeskilt.isNotEmpty()) for (arm in veger) {
            if (arm in vikeskilt) add(sett(arm, VIKELINJE))
            add(sett(arm, skiltPaaStolpe(skilt(arm))))
        }
        for (t in trafikanter) add(sett(t.fra, svingpil(t.sving, t.hvem.farge)))
        for (t in trafikanter) addAll(kjoretoy(t.hvem, t.fra, VEGFELT, 62.0))
    }

    private companion object {
        val MANGLER = mapOf(Arm.OVER to "rett fram", Arm.HOYRE to "til høyre", Arm.VENSTRE to "til venstre")
    }
}

// Tegningen. Alt måles fra midten av krysset, og tegnes som om det kommer nedenfra.

internal const val SIDE = 200.0
private const val MIDT = SIDE / 2

/** Midten av kjørefeltet, målt fra midten av vegen. Vegen er fire ganger så bred. */
internal const val VEGFELT = 15.0
private const val KANT = 2 * VEGFELT

internal fun plass(arm: Arm, x: Double, y: Double): Pair<Double, Double> = when (arm) {
    Arm.NEDE -> MIDT + x to MIDT + y
    Arm.VENSTRE -> MIDT - y to MIDT + x
    Arm.OVER -> MIDT - x to MIDT - y
    Arm.HOYRE -> MIDT + y to MIDT - x
}

internal fun sett(arm: Arm, lag: List<Lag>): Lag = Gruppe(lag, MIDT, MIDT, grader = arm.grader)

internal fun vegkryss(veger: Set<Arm>): List<Lag> =
    listOf(Flate(rektangel(0.0, 0.0, SIDE, SIDE, 12.0), GRESS), Flate(rektangel(MIDT - KANT, MIDT - KANT, 2 * KANT, 2 * KANT), ASFALT)) +
        veger.map { sett(it, listOf(Flate(rektangel(-KANT, KANT - 1, 2 * KANT, MIDT - KANT + 1), ASFALT))) } +
        veger.map { sett(it, (0..3).map { nr -> Flate(rektangel(-0.9, KANT + 8 + 17.0 * nr, 1.8, 9.0), HVIT) }) }

/** De hvite trekantene på tvers av kjørefeltet, med spissen mot den som skal vike. */
private val VIKELINJE: List<Lag> = (0..3).map { Flate("M${2.6 + 6.8 * it} ${KANT + 0.5} h6 l-3 8.5 Z", HVIT) }

/**
 * Skiltet slik den som kommer nedenfra, ser det: på høyre side, helt inntil sin egen veg.
 * Stolpen viser hvilken vei det er vendt, så ingen tror at det gjelder vegen på tvers.
 */
private fun skiltPaaStolpe(skilt: Skilt): List<Lag> =
    listOf(Strek("M${KANT + 19} 72 V97", SVART, 3.0, rund = false), Gruppe(skilt.bilde().tegning.lag, KANT + 2, 45.0, 0.34))

internal fun svingpil(sving: Sving, farge: Farge): List<Lag> = when (sving) {
    Sving.RETT_FRAM -> pilstrek("M$VEGFELT 40 V-40", farge, VEGFELT, -40.0, 0.0)
    Sving.HOYRE -> pilstrek("M$VEGFELT 40 V29 Q$VEGFELT $VEGFELT 29 $VEGFELT H40", farge, 40.0, VEGFELT, 90.0)
    // Svingen går på skrå foran midten, så to som kommer mot hverandre, kan svinge til venstre samtidig.
    Sving.VENSTRE -> pilstrek("M$VEGFELT 40 V33 Q$VEGFELT 25 9 19 L-19 -9 Q-25 -$VEGFELT -33 -$VEGFELT H-40", farge, -40.0, -VEGFELT, -90.0)
}

/** En strek med hvit kant og pilspiss i ([x], [y]). [grader] er retningen spissen peker, der 0 er opp. */
internal fun pilstrek(sti: String, farge: Farge, x: Double, y: Double, grader: Double): List<Lag> = listOf(
    Strek(sti, HVIT, 6.0, rund = false), Gruppe(listOf(Flate("M0 -14 L10 3 H-10 Z", HVIT)), x, y, grader = grader),
    Strek(sti, farge, 3.4, rund = false), Gruppe(listOf(Flate("M0 -10.5 L7 1 H-7 Z", farge)), x, y, grader = grader),
)

/** En bil eller syklist sett ovenfra, med merket rett vei uansett hvor den kommer fra. */
internal fun kjoretoy(hvem: Hvem, fra: Arm, x: Double, y: Double): List<Lag> {
    val (midtX, midtY) = plass(fra, x, y)
    val kropp = Gruppe(if (hvem == Hvem.SYKLIST) syklistOvenfra(hvem.farge) else bilOvenfra(hvem.farge), midtX, midtY, grader = fra.grader)
    if (hvem == Hvem.SYKLIST) return listOf(kropp)
    val (merkeX, merkeY) = plass(fra, x, y + 4)
    return listOf(kropp, Skrift(hvem.merke, merkeX, merkeY + 4, 9.0, if (hvem.farge == ANDRE) SVART else HVIT, 17.0))
}

internal fun bilOvenfra(farge: Farge): List<Lag> = listOf(
    Flate(rektangel(-11.5, -22.0, 23.0, 44.0, 7.0), HVIT), Flate(rektangel(-10.5, -21.0, 21.0, 42.0, 6.0), farge),
    Flate("M-8.5 -9 Q0 -14 8.5 -9 L7 -3.5 H-7 Z", SVART), Flate("M-7 13.5 H7 L8 17.5 H-8 Z", SVART),
)

internal fun syklistOvenfra(farge: Farge): List<Lag> = listOf(
    Strek("M0 -17 V17", SVART, 3.5), Strek("M-7 -9 H7", SVART, 2.5), Strek("M-7 0 L-6 -8 M7 0 L6 -8", farge, 3.5), Strek("M-7 1 H7", HVIT, 11.0), Strek("M-7 1 H7", farge, 8.5), Flate(sirkel(0.0, 0.0, 5.0), SVART),
)

internal fun gaaendeOvenfra(farge: Farge): List<Lag> = listOf(
    Strek("M-3 -7 V-3 M4 7 V3", SVART, 4.0), Strek("M-6 0 H6", HVIT, 10.5), Strek("M-6 0 H6", farge, 8.0), Flate(sirkel(0.0, 0.0, 4.6), SVART),
)

// Oppgavene

internal const val SIST_FRAM = "Den som kommer sist fram, skal vike"
internal const val FORST_FRAM = "Den som kommer først fram, kjører først"
internal const val INGEN_VIKER = "Ingen trenger å vike"
internal const val FORST_FORKLARING = "Hvem som kommer først fram, har ikke noe å si i de norske trafikkreglene. Det som teller, er skiltene, hvor man kommer fra og hvor man skal."

private const val SKILTENE_STAAR = "Skiltene står til høyre for dem de gjelder for."

internal fun viker(hvem: Hvem) = "${storForbokstav(hvem.navn)} skal vike"

private val VEGER = listOf(Arm.entries.toSet(), Arm.entries.toSet() - Arm.OVER, Arm.entries.toSet() - Arm.HOYRE, Arm.entries.toSet() - Arm.VENSTRE)

/** Alle tydelige kryss der [hvem] kommer fra hver sin veg, med og uten skilt. Den første kommer alltid nedenfra. */
private fun alleKryss(hvem: List<Hvem>): List<Kryss> = VEGER.flatMap { veger ->
    // Forkjørsvegen går rett gjennom krysset. Er det tre veger, er det den som ender i krysset, som har vikeplikt.
    val sideveger = listOf(setOf(Arm.NEDE, Arm.OVER), setOf(Arm.HOYRE, Arm.VENSTRE)).map { it intersect veger }.filter { veger.size == 4 || it.size == 1 }
    plasseringer(veger.toList() - Arm.NEDE, hvem.size - 1).flatMap { andre ->
        (listOf(Arm.NEDE) + andre).fold(listOf(emptyList<Trafikant>())) { ferdige, fra ->
            ferdige.flatMap { liste -> Sving.entries.map { liste + Trafikant(hvem[liste.size], fra, it) } }
        }
    }.flatMap { trafikanter -> (listOf(emptySet<Arm>()) + sideveger).map { Kryss(veger, trafikanter, it) } }
}.filter { it.erTydelig }

/** Alle rekkefølger av [antall] ulike veger. */
private fun plasseringer(veger: List<Arm>, antall: Int): List<List<Arm>> =
    if (antall == 0) listOf(emptyList()) else veger.flatMap { forst -> plasseringer(veger - forst, antall - 1).map { listOf(forst) + it } }

/** Etter om det er skilt der, og hvem som skal vike. */
private val KRYSS_FOR_TO: Map<Hvem, Map<Pair<Boolean, Hvem?>, List<Kryss>>> by lazy {
    listOf(Hvem.B, Hvem.SYKLIST).associateWith { andre ->
        alleKryss(listOf(Hvem.A, andre)).groupBy { k -> k.vikeskilt.isNotEmpty() to k.trafikanter.firstOrNull { k.vikerFor(it) != null }?.hvem }
    }
}

/** Etter om det er skilt der, og hvem som kan kjøre først. Der flere kan kjøre samtidig eller alle må vente, er det ikke noe godt spørsmål. */
private val KRYSS_FOR_TRE: Map<Pair<Boolean, Hvem>, List<Kryss>> by lazy {
    alleKryss(listOf(Hvem.A, Hvem.B, Hvem.C)).filter { it.rekkefolge()?.first()?.size == 1 }
        .groupBy { it.vikeskilt.isNotEmpty() to checkNotNull(it.rekkefolge()).first().single().hvem }
}

/** Ett kryss med bil A og en til. Hvem som skal vike, trekkes først, så svarene kommer omtrent like ofte. */
internal fun lagToKjoretoy(type: String, nivaa: Nivaa, andre: Hvem, random: Random): Oppgave {
    val medSkilt = random.nextInt(3) == 0
    val hvemViker = listOf(Hvem.A, andre, null).random(random)
    val kryss = KRYSS_FOR_TO.getValue(andre).getValue(medSkilt to hvemViker).random(random)
    val (forst, den) = kryss.trafikanter
    val (a, b) = if (hvemViker == andre) den to forst else forst to den
    val grunn = kryss.vikegrunn(a, b)
    val beggeTilVenstre = forst.sving == Sving.VENSTRE && den.sving == Sving.VENSTRE
    val svar = if (hvemViker == null) INGEN_VIKER else viker(hvemViker)
    val losning = Losning(
        navn = "Skilt først, så høyre",
        hint1 = "Er det skilt i krysset, og kommer de to i det hele tatt i vegen for hverandre?",
        hint2 = when {
            kryss.vikeskilt.isNotEmpty() && forst.fra in kryss.vikeskilt != den.fra in kryss.vikeskilt -> "Skilt gjelder foran regelen om å vike for høyre. $SKILTENE_STAAR Se hvem av dem som har den hvite trekanten med rød kant."
            den.fra == Arm.OVER -> "De to kommer mot hverandre. Følg pilene, og se om noen svinger til venstre foran den andre."
            else -> "Her er det regelen om høyre som gjelder. Se krysset fra plassen til hver av dem: Hvem har den andre på høyre side?"
        },
        linjer = when {
            grunn != null -> listOf(Linje(grunn.hjemmel.navn, grunn.forklaring), Linje(svar))
            beggeTilVenstre -> listOf(Linje(VENSTRE_FORAN.navn, "Når to kommer mot hverandre og begge skal til venstre, kan de svinge foran hverandre."), Linje(svar))
            else -> listOf(Linje("Følg pilene", "De to kommer mot hverandre, og sporene møtes ikke."), Linje(svar))
        },
    )
    val feil = listOf(Hvem.A, andre).map { hvem ->
        KjentFeil(viker(hvem), if (grunn == null) "De to kommer mot hverandre, og ingen av dem kjører over sporet til den andre. Da er det ingen å vike for." else grunn.forklaring)
    } + KjentFeil(INGEN_VIKER, "Følg pilene: De to kommer i vegen for hverandre, så en av dem må vike. ${grunn?.forklaring}") + KjentFeil(SIST_FRAM, FORST_FORKLARING)
    return flervalg(type, nivaa, "Hvem skal vike?", svar, feil.filter { it.svar != svar }, losning, random, instruks = "Pilene viser hvor de skal.")
        .copy(bilde = kryss.bilde(), oppslag = (grunn?.hjemmel ?: if (beggeTilVenstre) VENSTRE_FORAN else VIKE_HOYRE).kilde)
}

internal fun lagTreKjoretoy(random: Random): Oppgave {
    val forst = listOf(Hvem.A, Hvem.B, Hvem.C).random(random)
    val medSkilt = random.nextBoolean()
    val kryss = KRYSS_FOR_TRE.getValue(medSkilt to forst).random(random)
    val rekkefolge = checkNotNull(kryss.rekkefolge())
    fun kjorerForst(hvem: Hvem) = "${storForbokstav(hvem.navn)} kjører først"
    val svar = kjorerForst(forst)
    val grunner = kryss.trafikanter.filter { it.hvem != forst }.associate { it.hvem to checkNotNull(kryss.vikegrunn(it, checkNotNull(kryss.vikerFor(it)))) }
    val losning = Losning(
        navn = "Ett kjøretøy om gangen",
        hint1 = if (medSkilt) "Hvem er på forkjørsveg, og hvem av dem har ingen å vike for?" else "Hvem av de tre har ingen på høyre side?",
        hint2 = (if (medSkilt) "$SKILTENE_STAAR De med skiltet Vikeplikt må vente på alle på forkjørsvegen. " else "") +
            "Gå gjennom de tre, én om gangen: Har den noen på høyre side, også midt i en venstresving, må den vente.",
        linjer = rekkefolge.mapIndexed { nr, sammen ->
            val hvem = ramseOpp(sammen.map { it.hvem.navn })
            val forklaring = if (nr == 0) "${storForbokstav(hvem)} har ikke vikeplikt for noen av de andre." else sammen.joinToString(" ") { grunner.getValue(it.hvem).forklaring }
            Linje("${nr + 1}. ${storForbokstav(hvem)}", forklaring)
        },
    )
    val feil = grunner.map { (hvem, grunn) -> KjentFeil(kjorerForst(hvem), grunn.forklaring) } + KjentFeil(FORST_FRAM, FORST_FORKLARING)
    return flervalg("vikepliktTre", Nivaa.TRE, "Hvem kan kjøre først?", svar, feil, losning, random, instruks = "Pilene viser hvor de skal.")
        .copy(bilde = kryss.bilde(), oppslag = (if (medSkilt) SKILT_VIKEPLIKT else VIKE_HOYRE).kilde)
}
