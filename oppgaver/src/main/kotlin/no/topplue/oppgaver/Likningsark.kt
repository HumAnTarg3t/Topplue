package no.topplue.oppgaver

// Utregning av likninger og ulikheter linje for linje, etter kapittel 7 og 9 i docs/metodeguide.md.

private const val SAMME = "Vi må gjøre det samme på begge sider."
private const val SNU = "Når vi ganger eller deler med et negativt tall, må vi snu tegnet."

/** En linje er riktig når den har den samme løsningen som oppgaven. Da godtar vi alle riktige veier til svaret. */
internal open class Likningsark(
    override val stykke: String,
    protected val kjenteFeil: List<KjentFeil>,
    override val taster: Linjetaster = Linjetaster.LIKNING,
) : Linjeark() {
    private val ulikhet = taster == Linjetaster.ULIKHET
    private val hva = if (ulikhet) "ulikheten" else "likningen"
    protected val skriver = Skriver(desimal = taster == Linjetaster.GAMMEL_PRIS)
    override val start = stykke.replace(" ", "")
    override val maksLinjer = 10
    override val veiledning = "Skriv ett steg på hver linje. Den siste linja er svaret."
    override val uferdigSvar = "Den siste linja er ikke et ferdig svar. Fortsett til det står ${if (ulikhet) "x < eller x >" else "x ="} og et tall."
    protected open val fasit: Losningsmengde by lazy { checkNotNull(les(start).losning) { "Ingen løsning på $stykke" } }

    /** Et tall alene leses som svaret, altså x = tallet. */
    protected fun lesEllerNull(linje: String): Likning? =
        lesLikning(linje) ?: if (ulikhet || linje.none { it.isDigit() }) null else lesLikning("x=$linje")?.takeIf { it.erLost && it.hoyre.ledd[0].faktorer[0].nevner == null }

    protected fun les(linje: String): Likning = checkNotNull(lesEllerNull(linje)) { "Kan ikke lese $linje" }

    override fun skriv(linje: String, tegn: Char) = skrivLikning(linje, tegn, if (ulikhet) "<>" else "=")

    override fun erFerdig(linje: String) = lesEllerNull(linje) != null

    override fun uferdigLinje(linje: String) = when {
        linje.any { it in "=<>" } || !linje.last().let { it.isDigit() || it == 'x' } -> super.uferdigLinje(linje)
        ulikhet -> "En av linjene mangler < eller >."
        else -> "En av linjene mangler et likhetstegn."
    }

    override fun erRiktig(linje: String): Boolean {
        val l = les(linje)
        return l.umulig == null && if (l.harX) l.losning == fasit else l.stemmer
    }

    override fun erSteg(linje: String) = les(linje).harX

    override fun svaret(linje: String): String {
        val l = les(linje)
        if (!l.erLost) return linje
        return if (ulikhet) "$l" else skriver.tall(l.losning!!.tall)
    }

    override fun vis(linje: String, tomPlass: Char) = visLikning(linje, tomPlass)

    override fun forklar(forrige: String, linje: String): String {
        val n = les(linje)
        n.umulig?.let { return it }
        if (!n.harX) return regnestykkefeil(n)
        val gitt = n.losning ?: return "Her blir x borte, og da kan vi ikke finne ut hva x er."
        if (forrige == start) fraStart(n, gitt)?.let { return it }
        val f = les(forrige)
        return when {
            gitt.tall == f.losning!!.tall -> tegnfeil(f, n)
            else -> fellesnevnerfeil(f, n) ?: utregningsfeil(f, n) ?: leggTilFeil(f, n) ?: gangefeil(f, n) ?: svarfeil(f, n) ?: trekkSammenfeil(f, n)
                ?: "Denne linja har ikke den samme løsningen som linja over. $SAMME"
        }
    }

    /** Eleven har hoppet rett fra oppgaven til et svar vi kjenner igjen. */
    protected open fun fraStart(n: Likning, gitt: Losningsmengde): String? =
        if (n.erLost) kjenteFeil.firstOrNull { (if (ulikhet) lesLosning(it.svar) else Losningsmengde('=', lesBrok(it.svar)!!)) == gitt }?.forklaring else null

    /** Et regnestykke uten x som ikke stemmer. */
    private fun regnestykkefeil(n: Likning): String = when {
        n.tegn != '=' -> "$n stemmer ikke."
        !n.venstre.erForenklet && n.hoyre.erForenklet -> "${n.venstre} = ${skriver.tall(n.v.tall)}, ikke ${n.hoyre}."
        n.venstre.erForenklet && !n.hoyre.erForenklet -> "${n.hoyre} = ${skriver.tall(n.h.tall)}, ikke ${n.venstre}."
        else -> "$n stemmer ikke. Mangler det en x?"
    }

    /** Fellesnevneren til x-leddene når det er flere av dem, og minst ett er en brøk. */
    private fun fellesnevner(l: Likning): Int? {
        val xLedd = (l.venstre.ledd + l.hoyre.ledd).map { it.verdi!!.x }.filter { !it.erNull }
        if (taster != Linjetaster.LIKNING || xLedd.size < 2 || xLedd.all { it.erHeltall }) return null
        return xLedd.fold(1) { nevner, x -> minsteFellesnevner(nevner, x.nevner.toInt()) }
    }

    /** Eleven har blitt kvitt brøkene, men ikke ganget alle leddene med fellesnevneren. */
    private fun fellesnevnerfeil(f: Likning, n: Likning): String? {
        val felles = fellesnevner(f)?.let { Brok.av(it, 1) } ?: return null
        if (n.erLost || (n.venstre.ledd + n.hoyre.ledd).any { l -> l.verdi!!.let { !it.x.erHeltall || !it.tall.erHeltall } }) return null
        val (foer, naa) = if (f.h.x.erNull) f.v to n.v else f.h to n.h
        val ganget = if (foer.x.erNull) null else naa.x.delt(foer.x)!!.delt(felles)!!
        if (ganget != null && ganget.erHeltall && !ganget.erNull) gangefeil(f, n)?.let { return it }
        return "Når vi ganger alle leddene med ${skriver.tall(felles)}, får vi ${ganget(f.venstre, felles)} = ${ganget(f.hoyre, felles)}, ikke $n."
    }

    private fun ganget(side: Side, k: Brok) = side.ledd.map { it.verdi!! * k }.withIndex().joinToString("") { (nr, l) ->
        val negativt = l.x.fortegn < 0 || l.tall.fortegn < 0
        if (nr == 0) skriver.uttrykk(l) else (if (negativt) " $MINUS " else " + ") + skriver.uttrykk(if (negativt) l * -EN else l)
    }

    /** Den ene siden er regnet ut, og den andre er som før. */
    private fun utregningsfeil(f: Likning, n: Likning): String? = when {
        n.v == f.v && !f.hoyre.erForenklet -> likt(f.hoyre, n.hoyre)
        n.h == f.h && !f.venstre.erForenklet -> likt(f.venstre, n.venstre)
        else -> null
    }

    private fun likt(fra: Side, til: Side) = "$fra = ${skriver.uttrykk(fra.verdi)}, ikke $til."

    private fun trekkSammenfeil(f: Likning, n: Likning): String? = when {
        !f.venstre.erForenklet && n.v != f.v -> likt(f.venstre, n.venstre)
        !f.hoyre.erForenklet && n.h != f.h -> likt(f.hoyre, n.hoyre)
        else -> null
    }

    /** Eleven har lagt til eller trukket fra ulikt på de to sidene. */
    private fun leggTilFeil(f: Likning, n: Likning): String? {
        val dv = n.v - f.v
        val dh = n.h - f.h
        val paaBegge = !f.v.x.erNull && !f.h.x.erNull
        return when {
            dv.x == dh.x -> sidefeil(f, n, dv.x.erNull, { it.tall }, skriver::tall)
            dv.tall == dh.tall && paaBegge -> sidefeil(f, n, dv.tall.erNull, { it.x }, skriver::x)
            else -> null
        }
    }

    /** [del] er tallene eller x-leddene. [alene] er sann når den andre delen ikke er endret. */
    private fun sidefeil(f: Likning, n: Likning, alene: Boolean, del: (Lineaer) -> Brok, vis: (Brok) -> String): String? {
        val (v1, h1) = del(f.v) to del(f.h)
        val (v2, h2) = del(n.v) to del(n.h)
        val v = v2 - v1
        val h = h2 - h1
        if ('/' in vis(v) || '/' in vis(h)) return null
        fun gjorde(d: Brok) = if (d.fortegn < 0) "trakk fra ${vis(-d)}" else "la til ${vis(d)}"
        if (v == -h) return "Det ser ut som du ${gjorde(v)} på venstre side, men ${gjorde(h)} på høyre side. $SAMME"
        if (v.erNull || h.erNull) {
            val venstre = h.erNull
            val side = if (venstre) "venstre" else "høyre"
            val endring = if (venstre) v else h
            val skrevetUt = !(if (venstre) n.venstre else n.hoyre).erForenklet
            if ((if (venstre) v2 else h2).erNull || endring.abs == (if (venstre) h1 else v1).abs || skrevetUt) {
                return "Det ser ut som du ${gjorde(endring)} bare på $side side. $SAMME"
            }
            if (!alene) return null
            val (fra, til) = if (venstre) f.venstre to n.venstre else f.hoyre to n.hoyre
            return "Den andre siden er ikke endret, så $side side skal fortsatt være $fra, ikke $til."
        }
        // Forklar ut fra den siden der leddet ble borte.
        val fraVenstre = v2.erNull || !h2.erNull
        val (endring, fra, til) = if (fraVenstre) Triple(v, h1, h2) else Triple(h, v1, v2)
        val (her, der) = if (fraVenstre) "venstre" to "høyre" else "høyre" to "venstre"
        val trekk = endring.fortegn < 0
        return "Når vi ${if (trekk) "trekker fra" else "legger til"} ${vis(endring.abs)} på $her side, må vi ${if (trekk) "trekke fra" else "legge til"} ${vis(endring.abs)} på $der side også: " +
            "${vis(fra)} ${if (trekk) MINUS else '+'} ${vis(endring.abs)} = ${vis(fra + endring)}, ikke ${vis(til)}."
    }

    /** Å gange med [k], eller å dele på 1/[k] når det er enklere. */
    private inner class Operasjon(val k: Brok) {
        private val delt = EN.delt(k)!!
        val deler = !k.erHeltall || k == -EN
        val tall = if (deler) delt else k
        val prep = if (deler) "på" else "med"
        val naa = if (deler) "deler" else "ganger"
        val gjorde = if (deler) "delte" else "ganget"
        val gjoere = if (deler) "dele" else "gange"
        val med = "$prep ${skriver.tall(tall)}"

        fun regn(b: Brok) = "${skriver.tall(b)} ${if (deler) ':' else '·'} ${skriver.iParentes(tall)} = ${skriver.tall(b * k)}"
    }

    /** Gjør [fra] foran x om til [til]. Null når det ikke er noe naturlig tall å gange med eller dele på. */
    private fun operasjon(fra: Brok, til: Brok): Operasjon? =
        Operasjon(til.delt(fra)!!).takeIf { it.tall.erHeltall || (it.tall == fra && '/' !in skriver.tall(fra)) }

    /** Eleven har ganget eller delt, men ikke alle leddene. */
    private fun gangefeil(f: Likning, n: Likning): String? {
        val venstre = f.h.x.erNull && n.h.x.erNull
        if (!venstre && !(f.v.x.erNull && n.v.x.erNull)) return null
        val (med1, med2) = if (venstre) f.v to n.v else f.h to n.h
        val (d1, d2) = if (venstre) f.h.tall to n.h.tall else f.v.tall to n.v.tall
        val (her, der) = if (venstre) "venstre" to "høyre" else "høyre" to "venstre"
        val (b1, b2) = med1.tall to med2.tall
        val k = med2.x.delt(med1.x)!!
        if (k == EN) return null
        val o = operasjon(med1.x, med2.x) ?: return null
        if (k == -EN && d2 == d1 && (b2 == b1 || b2 == -b1)) {
            val hvor = if (b2 == b1) skriver.x(med1.x.abs) else "$her side"
            return "Det ser ut som du byttet fortegn bare på $hvor. Da må alle leddene på begge sider bytte fortegn."
        }
        val beggeSider = "vi må ${o.gjoere} ${o.med} på begge sider: ${o.regn(d1)}."
        return when {
            b2 == b1 * k -> when {
                d2 == d1 -> "Det ser ut som du ${o.gjorde} bare $her side ${o.med}. ${beggeSider.replaceFirstChar { it.uppercase() }}"
                b1.erNull && med2.x == EN && d2 == d1.delt(k) -> "Det ser ut som du ${if (o.deler) "ganget $der side med" else "delte $der side på"} ${skriver.tall(o.tall)}. ${betyr(med1.x, o)}, så $beggeSider"
                b1.erNull && med2.x == EN && (d2 - d1).abs == o.tall.abs ->
                    "Det ser ut som du ${if (d2 < d1) "trakk fra" else "la til"} ${skriver.tall(o.tall.abs)} på $der side. ${betyr(med1.x, o)}, så $beggeSider"
                else -> "Når vi ${o.naa} $her side ${o.med}, må vi ${o.gjoere} $der side ${o.med} også: ${o.regn(d1)}, ikke ${skriver.tall(d2)}."
            }
            b1.erNull || b2.erNull -> null
            b2 == b1 && d2 == d1 * k -> "Det ser ut som du ikke ${o.gjorde} ${skriver.tall(b1.abs)} ${o.med}. Når vi ${o.naa}, må vi ta med alle leddene: ${o.regn(b1)}."
            b2 == b1 && d2 == d1 -> "Det ser ut som du ${o.gjorde} bare ${skriver.x(med1.x)} ${o.med}. Når vi ${o.naa}, må vi ta med alle leddene på begge sider."
            d2 == d1 * k -> "Når vi ${o.naa} alle leddene ${o.med}, får vi ${o.regn(b1)}, ikke ${skriver.tall(b2)}."
            else -> null
        }
    }

    private fun betyr(a: Brok, o: Operasjon) =
        if (o.deler) "${skriver.x(a)} betyr ${skriver.tall(a)} · x" else "${skriver.x(a)} betyr ${if (a.fortegn < 0) "${MINUS}x" else "x"} : ${skriver.tall(o.tall.abs)}"

    /** Eleven har kommet til x = et tall, men tallet er galt. Da viser vi det med en prøve. */
    private fun svarfeil(f: Likning, n: Likning): String? {
        if (!n.erLost) return null
        val gitt = n.losning!!.tall
        val riktig = f.losning!!.tall
        val d = f.v - f.h
        val a = if (d.x.fortegn < 0 && (!ulikhet || f.v.x.erNull)) -d.x else d.x
        val sum = a * riktig
        val o = if (a == EN) null else operasjon(a, EN)
        if (o != null && gitt == sum) return "Linja over gir ${skriver.x(a)} ${if (a == d.x) f.tegn else snudd(f.tegn)} ${skriver.tall(sum)}. Så må vi ${o.gjoere} ${o.med}: ${o.regn(sum)}."
        val proeve = "Når x er ${skriver.tall(gitt)}, blir venstre side ${skriver.tall(f.v.medX(gitt))} og høyre side ${skriver.tall(f.h.medX(gitt))} i linja over. " +
            if (ulikhet) "Ved grensen skal de være like." else "De skal være like."
        return if (gitt == -riktig) "Tallet er riktig uten fortegn, men fortegnet er feil. $proeve" else proeve
    }

    /** Tallet er riktig, men ulikhetstegnet peker feil vei. */
    private fun tegnfeil(f: Likning, n: Likning): String {
        val foer = (f.v - f.h).x.fortegn
        val naa = (n.v - n.h).x.fortegn
        return when {
            n.v == f.h && n.h == f.v -> "Når vi bytter om på sidene, må vi snu tegnet også. $f er det samme som ${f.hoyre} ${snudd(f.tegn)} ${f.venstre}."
            foer != naa && f.h.x.erNull == n.h.x.erNull -> "Det ser ut som du glemte å snu tegnet. $SNU"
            foer == naa -> "Det ser ut som du snudde tegnet. Det gjør vi bare når vi ganger eller deler med et negativt tall."
            else -> "Tallet er riktig, men tegnet peker feil vei. Sett inn et tall for x og se om det stemmer."
        }
    }

    override fun hintTilFeil(forrige: String, linje: String): Linjehint {
        val n = les(linje)
        return when {
            n.umulig != null -> super.hintTilFeil(forrige, linje)
            !n.harX -> Linjehint("Stemmer dette regnestykket?", "Regn ut hver side for seg, og se om det mangler en x.")
            ulikhet && n.losning?.tall == fasit.tall -> Linjehint("Hvilken vei skal tegnet peke?", SNU)
            else -> super.hintTilFeil(forrige, linje)
        }
    }

    override fun hint(forrige: String): Linjehint? {
        val f = les(forrige)
        if (f.erLost) return null
        fellesnevner(f)?.let {
            return Linjehint("Hva kan du gange med for å bli kvitt brøkene?", "Fellesnevneren er $it. Gang alle ledd med $it.")
        }
        val uferdige = listOf(f.venstre, f.hoyre).filter { !it.erForenklet }
        if (uferdige.isNotEmpty()) {
            return Linjehint(
                if (uferdige.size == 2) "Kan du regne ut hver side for seg?" else "Kan du regne ut ${if (uferdige[0] === f.venstre) "venstre" else "høyre"} side?",
                uferdige.joinToString(" ") { "$it = ${skriver.uttrykk(it.verdi)}." },
            )
        }
        if (!f.v.x.erNull && !f.h.x.erNull) {
            // Vi tar bort det minste x-leddet, så det som er igjen, blir positivt.
            return Linjehint("Hvordan kan du få alle leddene med x på samme side?", fjern(if (f.v.x > f.h.x) f.h.x else f.v.x, skriver::x))
        }
        val medX = if (f.h.x.erNull) f.v else f.h
        if (!medX.tall.erNull) return Linjehint("Hva må bort for at ${skriver.x(medX.x)} skal stå alene?", fjern(medX.tall, skriver::tall))
        val husk = if (ulikhet && medX.x.fortegn < 0) " Da må du snu tegnet." else ""
        val nevner = (f.venstre.ledd + f.hoyre.ledd).single { !it.verdi!!.x.erNull }.faktorer.firstNotNullOfOrNull { it.nevner }?.tall
        return if (nevner != null) {
            Linjehint("Hva kan du gange med for å bli kvitt brøken?", "Gang med ${skriver.tall(nevner)} på begge sider.")
        } else {
            Linjehint("${skriver.x(medX.x)} betyr ${skriver.tall(medX.x)} · x. Hvordan får du x alene?", "Del på ${skriver.tall(medX.x)} på begge sider.$husk")
        }
    }

    private fun fjern(ledd: Brok, vis: (Brok) -> String) = "${if (ledd.fortegn > 0) "Trekk fra" else "Legg til"} ${vis(ledd.abs)} på begge sider."
}

/** Den gamle prisen er x. Eleven setter opp likningen selv, eller regner den ut på en annen måte. */
internal class Prisark(sporsmal: String, private val avslag: Int, private val naa: Int, gammel: Int, kjenteFeil: List<KjentFeil>) :
    Likningsark(sporsmal, kjenteFeil, Linjetaster.GAMMEL_PRIS) {
    private val betaler = 100 - avslag
    override val start = ""
    override val veiledning = "x er den gamle prisen. Skriv ett steg på hver linje. Den siste linja er svaret."
    override val fasit = Losningsmengde('=', Brok.av(gammel, 1))

    override fun hint(forrige: String): Linjehint? = if (forrige.isNotEmpty()) super.hint(forrige) else Linjehint(
        "Hvilken pris er 100 %, den gamle eller den nye?",
        "Den gamle prisen er 100 %. Da er $naa kr det samme som $betaler % av x, altså $betaler/100 · x.",
    )

    override fun fraStart(n: Likning, gitt: Losningsmengde): String {
        val svar = gitt.tall
        fun prosent(p: Int) = svar * Brok.av(p, 100) == Brok.av(naa, 1)
        val riktig = "$naa kr er $betaler % av den gamle prisen"
        return kjenteFeil.firstOrNull { lesBrok(it.svar) == svar }?.forklaring ?: when {
            prosent(avslag) -> "Det ser ut som du regnet med $avslag %. Det er avslaget. $riktig."
            prosent(100 + avslag) -> "Det ser ut som du regnet med ${100 + avslag} %. Men prisen gikk ned, så $riktig."
            svar * Brok.av(betaler, 1) == Brok.av(naa, 1) -> "Det ser ut som du glemte at prosent betyr hundredel. $betaler % av x er $betaler/100 · x."
            n.erLost && svar.fortegn > 0 -> "Hvis den gamle prisen var ${skriver.tall(svar)} kr, ville den nye blitt $betaler % av det, altså ${skriver.tall(svar * Brok.av(betaler, 100))} kr. Men den nye prisen er $naa kr."
            else -> "Likningen passer ikke med oppgaven. $riktig, så $betaler/100 · x = $naa."
        }
    }
}
