package no.topplue.oppgaver

import kotlin.random.Random

/**
 * Hva oppgaven handler om, for den som ikke kan det fra før. Hvert avsnitt i [forklaring] er kort nok til å leses på telefonen.
 * Tipset er det samme for alle oppgaver av samme type og sier ikke noe om svaret. Derfor teller det ikke som hint.
 */
data class Tips(val tittel: String, val forklaring: List<String>)

/** Tipset til oppgaven, eller null i kategorier uten regning. */
val Oppgave.tips: Tips? get() = TIPS[type]

/** Så mange oppgaver ser vi på for å finne en som ligner. */
private const val EKSEMPLER_AA_VELGE_MELLOM = 300
private val TALLENE = Regex("\\d+")

/**
 * En annen oppgave av samme type, løst fra begynnelse til slutt. Den har alltid et annet svar, og helst løses den på samme måte og spør om det samme.
 * Oppgaven gir det samme eksemplet hver gang [nr] er det samme.
 */
fun Oppgave.eksempel(nr: Int): Oppgave {
    val random = Random(31 * noekkel.hashCode() + nr)
    val utenTall = sporsmal.replace(TALLENE, "")
    fun Oppgave.lignerPaa() = (if (losning.navn == this@eksempel.losning.navn) 2 else 0) + (if (sporsmal.replace(TALLENE, "") == utenTall) 1 else 0)
    val andre = generateSequence { oppgavetype.lager(random) }.filter { it.svar != svar }.take(EKSEMPLER_AA_VELGE_MELLOM).iterator()
    var best = andre.next()
    while (best.lignerPaa() < 3 && andre.hasNext()) best = andre.next().takeIf { it.lignerPaa() > best.lignerPaa() } ?: best
    return best
}

private const val FUNKSJON = "En funksjon er en regel som gjør et tall om til et nytt tall. Tenk på en maskin: Du putter inn et tall, og ut kommer et annet. Putter du inn det samme tallet igjen, får du alltid det samme ut."
private const val SKAALVEKT = "Likhetstegnet er som en skålvekt: Det er like mye på begge sider. Gjør du noe på den ene siden, må du gjøre det samme på den andre. Da er vekta fortsatt i balanse."
private const val LINJEFORMEL = "Linjene her skrives som y = ax + b. Bokstavene a og b står for to tall."
private const val OVERSLAG = "Et overslag er et svar som er nær nok. Du bruker det når du ikke trenger det nøyaktige svaret, som når du lurer på om du har nok penger i butikken."
private const val TILNAERMET = "Tegnet ≈ betyr «tilnærmet lik»."
private const val DESIMALTALL = "Et desimaltall er et tall med komma. Foran kommaet står de hele, og rett bak kommaet står tidelene. 3,4 er altså 3 hele og 4 tideler."
private const val TALLREKKE = "En tallrekke er tall som følger etter hverandre i et mønster. Finner du mønsteret, vet du hva som kommer."
private const val PAA_ARK = "Vi setter tallene under hverandre, så enere står under enere og tiere under tiere. Så tar vi én plass om gangen og begynner med enerne, helt til høyre."
private const val MINUS_ER = "Minus er å ta bort, eller å finne forskjellen på to tall."
private const val GANGE_ER = "Å gange er å legge sammen det samme tallet flere ganger."
private const val PROSENT_ER = "Prosent betyr hundredel. 1 % er én hundredel, og 100 % er alt sammen."
private const val VISERNE = "Den korte viseren viser timen, og den lange viser minuttene. For den lange viseren er det 5 minutter fra ett tall til det neste."
private const val TOMMELREGEL = "Skal du til en mindre enhet, blir det flere av dem, så du ganger. Skal du til en større enhet, blir det færre, så du deler."

private val TIPS: Map<String, Tips> = buildMap {
    fun tips(type: String, tittel: String, vararg forklaring: String) = check(put(type, Tips(tittel, forklaring.toList())) == null) { type }

    // Matte
    tips(
        "negativeTall", "Hva er et negativt tall?",
        "Et negativt tall er mindre enn 0. Vi skriver det med minus foran, som når det er −5 grader ute.",
        "Tenk på ei tallinje med 0 i midten. De negative tallene ligger til venstre. Legger du til, går du mot høyre. Trekker du fra, går du mot venstre.",
        "To tegn etter hverandre blir til ett: 1 + (−1) = 1 − 1, og 1 − (−1) = 1 + 1.",
        "Når du ganger eller deler, regner du først uten fortegn. Er ett av tallene negativt, blir svaret negativt. Er begge negative, blir svaret positivt.",
    )
    tips(
        "regnerekkefolge", "Hva skal regnes ut først?",
        "Når det er flere regnetegn i samme stykke, må alle regne i samme rekkefølge. Ellers får vi ulike svar.",
        "Først tar vi det som står i parentes. Så ganger og deler vi. Til slutt legger vi sammen og trekker fra.",
        "Er det bare pluss og minus igjen, går vi fra venstre mot høyre, slik vi leser. Det samme gjelder når det bare er gange og dele igjen.",
    )
    tips(
        "prosentAvTall", "Hva er prosent?",
        PROSENT_ER,
        "Prosent er alltid prosent av noe. 10 % av prisen på en brus er mye mindre enn 10 % av prisen på et hus.",
        "Noen prosenter går fint i hodet: 50 % er halvparten, 25 % er en firedel, og 10 % er en tidel. De andre kan du sette sammen av disse. 5 % er halvparten av 10 %, og 20 % er dobbelt så mye som 10 %.",
    )
    tips(
        "brokLikNevner", "Hva er en brøk?",
        "En brøk er en del av noe helt. Tallet under streken heter nevneren. Det sier hvor mange like store deler det hele er delt i. Tallet over streken heter telleren. Det sier hvor mange av delene vi har.",
        "Deler du en pizza i 4 og spiser 3 stykker, har du spist 3/4 av pizzaen.",
        "Når nevnerne er like, er delene like store. Da regner du bare med tellerne, og nevneren er den samme som før.",
        "Å forkorte er å dele telleren og nevneren på det samme tallet: 50/100 = 1/2. Brøken ser enklere ut, men den er like stor.",
    )
    tips(
        "plussSkriftlig", "Hvordan legger vi sammen på ark?",
        PAA_ARK,
        "Hva et siffer er verdt, kommer an på plassen. I 352 er det 3 hundrere, 5 tiere og 2 enere.",
        "Blir det 10 eller mer på en plass, har du nok til én på plassen ved siden av. Du skriver den som et lite tall øverst, og tar den med når du kommer dit. Det heter å ha 1 i mente.",
    )
    tips(
        "minusSkriftlig", "Hvordan trekker vi fra på ark?",
        PAA_ARK,
        "Hva et siffer er verdt, kommer an på plassen. I 352 er det 3 hundrere, 5 tiere og 2 enere.",
        "Er det øverste sifferet for lite, må du veksle. Det er som med penger: 1 tikrone blir til 10 kronestykker. Du får 10 flere på den plassen du står på, og det blir 1 mindre på plassen til venstre.",
    )
    tips(
        "brokUlikNevner", "Hvorfor må nevnerne være like?",
        "Nevneren er tallet under brøkstreken. Den sier hvor mange like store deler det hele er delt i. Halve og tredeler er ikke like store, så vi kan ikke telle dem sammen med en gang.",
        "Derfor finner vi et tall som begge nevnerne går opp i. Det heter fellesnevneren.",
        "Så utvider vi brøkene: Vi ganger telleren og nevneren med det samme tallet. 1/2 = 10/20, for vi har ganget med 10 både over og under streken. Brøken ser annerledes ut, men den er like stor.",
        "Når nevnerne er like, regner vi bare med tellerne.",
    )
    tips(
        "brokGange", "Hva betyr det å gange med en brøk?",
        "Å gange med en brøk er å ta en del av noe. 1/2 · 10 er halvparten av 10, og det er 5.",
        "Telleren er tallet over brøkstreken, og nevneren er tallet under. Vi ganger teller med teller og nevner med nevner.",
        "Går det samme tallet opp i både telleren og nevneren til slutt, forkorter vi. Da deler vi begge på det tallet.",
    )
    tips(
        "brokDele", "Hva betyr det å dele på en brøk?",
        "Å dele er å finne ut hvor mange ganger noe går opp i noe annet. 1 : 1/4 spør hvor mange firedeler det er i en hel. Det er 4.",
        "Det er det samme som å snu brøken og gange: 1 · 4/1 = 4. Derfor gjør vi om delingen til gange.",
        "Det er bare den andre brøken vi snur, altså den vi deler på. Den første står som den er.",
    )
    tips(
        "primtall", "Hva er et primtall?",
        "Et primtall er et helt tall større enn 1 som bare kan deles på 1 og på seg selv. 7 er et primtall, for det er bare 1 og 7 som går opp i 7.",
        "6 er ikke et primtall, for 6 = 2 · 3.",
        "De første primtallene er 2, 3, 5, 7 og 11. Tallet 1 er ikke med.",
        "Alle andre hele tall over 1 kan lages ved å gange primtall med hverandre. Del på primtall til du ikke kommer lenger: 8 = 2 · 4 = 2 · 2 · 2.",
    )
    tips(
        "potens", "Hva er en potens?",
        "En potens er en kort måte å skrive det samme tallet ganget med seg selv på. 2⁴ betyr 2 · 2 · 2 · 2.",
        "Det store tallet heter grunntallet. Det er tallet vi ganger. Det lille tallet heter eksponenten. Den sier hvor mange ganger grunntallet skal stå der.",
        "Pass på: 2⁴ er ikke det samme som 2 · 4. Regner du ut 2 · 2 · 2 · 2, får du 16. Men 2 · 4 er bare 8.",
        "Står potensen i et lengre regnestykke, regner vi den ut før vi ganger og legger sammen.",
    )
    tips(
        "kvadratrot", "Hva er en kvadratrot?",
        "Tegnet √ kaller vi kvadratrot. √9 spør: Hvilket positivt tall ganget med seg selv blir 9? Det er 3, for 3 · 3 = 9.",
        "Tenk på et kvadrat. Er det 9 ruter i kvadratet, er hver side 3 ruter lang.",
        "Står det et regnestykke under tegnet, regner du ut det først.",
    )
    tips(
        "likningEnSide", "Hva er en likning?",
        "En likning er et regnestykke der vi ikke kjenner alle tallene. Det ukjente tallet kaller vi x. Å løse likningen er å finne ut hvilket tall x er.",
        "2x betyr 2 · x. Vi pleier ikke å skrive gangetegnet mellom tallet og x.",
        SKAALVEKT,
        "Målet er at x skal stå alene. Ta først bort tallet som er lagt til eller trukket fra, og så tallet som er ganget med x.",
    )
    tips(
        "avslag", "Hva er avslag?",
        "Avslaget er det butikken tar bort fra prisen. Det regnes alltid av den gamle prisen.",
        PROSENT_ER,
        "10 % er en tidel, så den finner du ved å dele prisen på 10. Derfra kan du bygge videre: 20 % er dobbelt så mye som 10 %, og 5 % er halvparten av 10 %.",
        "Når du vet hvor mange kroner avslaget er, trekker du det fra den gamle prisen.",
    )
    tips(
        "gangeSkriftlig", "Hvordan ganger vi på ark?",
        "Store tall er lettere å gange når vi deler opp det ene. 12 er 10 + 2. Da kan vi gange med 2 og med 10 hver for seg, og legge sammen til slutt.",
        "Hvert svar får sin egen rad, og vi begynner med enerne. Når vi ganger med tierne, blir svaret tiere. Derfor begynner den raden én plass lenger til venstre.",
        "Blir det 10 eller mer på en plass, skriver du eneren og tar med resten til neste plass. Det heter å ha i mente.",
    )
    tips(
        "likningBeggeSider", "Hva gjør vi når x står på begge sider?",
        "I en likning er x et tall vi ikke kjenner. Det er det samme tallet alle stedene der x står.",
        "3x betyr 3 · x, altså tre x-er. Tar vi bort én av dem, er det to igjen: 3x − x = 2x.",
        SKAALVEKT,
        "Derfor kan vi trekke fra like mange x-er på begge sider, til det bare er x på den ene siden. Så tar vi bort tallet som er lagt til eller trukket fra, og til slutt tallet som er ganget med x.",
    )
    tips(
        "likningMedBrok", "Hva betyr en brøk med x i?",
        "x/2 betyr x delt på 2. Brøkstreken er et deletegn.",
        "Å gange er det motsatte av å dele. Deler du noe på 2 og ganger med 2 etterpå, er du tilbake der du begynte. Slik blir vi kvitt nevneren, altså tallet under streken.",
        SKAALVEKT,
        "Er det to brøker, ganger du alt på begge sider med et tall som begge nevnerne går opp i. Det heter fellesnevneren.",
    )
    tips(
        "ulikhet", "Hva er en ulikhet?",
        "I en likning er de to sidene like store. I en ulikhet er den ene siden større enn den andre.",
        "Tegnet < betyr «er mindre enn», og > betyr «er større enn». Den åpne siden vender mot det som er størst, som i 1 < 2.",
        "Svaret er ikke ett tall, men alle tallene som passer. x > 1 betyr at x kan være et hvilket som helst tall større enn 1.",
        "Vi løser en ulikhet nesten som en likning, og gjør det samme på begge sider. Men når vi ganger eller deler med et negativt tall, må vi snu tegnet: 1 < 2, men −1 > −2.",
    )
    tips(
        "potensregel", "Hvorfor kan vi regne med eksponentene?",
        "2³ betyr 2 · 2 · 2. Det store tallet heter grunntallet, og det lille heter eksponenten. Den sier hvor mange ganger grunntallet står der.",
        "Ganger vi to potenser med samme grunntall, blir det bare en lengre rekke av det samme tallet. Derfor legger vi sammen eksponentene.",
        "Deler vi, kan vi stryke like mange over og under brøkstreken. Derfor trekker vi eksponentene fra hverandre.",
        "Grunntallet er det samme hele tiden.",
    )
    tips(
        "gammelPris", "Hvilken pris er 100 %?",
        "Prosent er alltid prosent av noe. Når en vare er satt ned, er det den gamle prisen som er 100 %.",
        "Er halve prisen borte, betaler du den andre halvparten: 100 % − 50 % = 50 %. På samme måte er den nye prisen alltid det som er igjen når avslaget er trukket fra 100 %.",
        "Den gamle prisen kjenner vi ikke, så den kaller vi x. Da kan vi skrive det vi vet, som en likning, og finne x.",
        "Det går ikke å legge prosenten til den nye prisen, for avslaget ble regnet av den gamle.",
    )
    tips(
        "deleSkriftlig", "Hvordan deler vi på ark?",
        "Å dele er å fordele likt. 84 : 4 er som å dele 84 kroner på 4 personer.",
        "Vi begynner med det første sifferet, helt til venstre, og spør hvor mange ganger tallet vi deler på, går opp i det. Er sifferet for lite, tar vi med det neste også.",
        "Vi skriver hvor mange ganger det går, og trekker fra det vi har delt ut. Så trekker vi ned det neste sifferet og gjør det samme en gang til, helt til det ikke er flere sifre igjen.",
    )

    // Hoderegning
    tips(
        "plussTil100", "Hvordan legger vi sammen i hodet?",
        "Et tall med to sifre er tiere og enere. 47 er 40 + 7, altså 4 tiere og 7 enere.",
        "I hodet er det ofte lettest å ta tierne først og enerne etterpå. På ark gjør vi det motsatt.",
        "Er det ene tallet nesten en hel tier, kan du regne med tieren og rette det opp til slutt. Å legge til 9 er det samme som å legge til 10 og trekke fra 1.",
        "Du kan også fylle opp til nærmeste tier først, og så legge til resten.",
    )
    tips(
        "minusTil100", "Hvordan trekker vi fra i hodet?",
        MINUS_ER,
        "Ligger tallene nær hverandre, kan du telle oppover fra det minste til det største. Fra 98 til 103 er det først 2 opp til 100, og så 3 til.",
        "Ellers kan du ta bort i steg: først tierne, og så enerne.",
        "Du kan også legge til like mye på begge tallene. Da er forskjellen den samme: 31 − 9 = 32 − 10.",
    )
    tips(
        "gangetabellen", "Hva er det å gange?",
        "$GANGE_ER 3 · 2 er tre toere: 2 + 2 + 2.",
        "Rekkefølgen har ikke noe å si. 3 · 2 = 2 · 3, så bytt om hvis det er lettere den andre veien.",
        "Husker du ikke svaret, kan du gå ut fra noe du kan. Å gange med 4 er å doble to ganger. Å gange med 9 er å gange med 10 og trekke fra én gang.",
    )
    tips(
        "plussTresifret", "Hvordan legger vi sammen store tall i hodet?",
        "Et tall med tre sifre er hundrere, tiere og enere. 245 er 200 + 40 + 5.",
        "Ta hundrerne først, så tierne og til slutt enerne. Da har du bare ett tall å huske hele veien.",
        "Er det ene tallet nesten en hel hundrer, kan du regne med hundreren og rette det opp til slutt. Å legge til 99 er det samme som å legge til 100 og trekke fra 1.",
    )
    tips(
        "minusTresifret", "Hvordan trekker vi fra store tall i hodet?",
        MINUS_ER,
        "Er tallet du skal trekke fra, nesten en hel hundrer, kan du legge til like mye på begge tallene. Da er forskjellen den samme: 150 − 99 = 151 − 100.",
        "Ligger tallene nær hverandre, kan du telle oppover fra det minste til det største, og stoppe på hundreren underveis.",
        "Ellers kan du ta bort i steg: først hundrerne, så tierne og til slutt enerne.",
    )
    tips(
        "gangeTosifret", "Hvordan ganger vi større tall i hodet?",
        "$GANGE_ER 2 · 13 er to ganger 13.",
        "Et tall med to sifre kan deles opp i tiere og enere. 13 er 10 + 3. Da ganger du delene hver for seg og legger sammen: 2 · 10 + 2 · 3.",
        "Er tallet nesten en hel tier, kan du gange med tieren og rette det opp til slutt. 2 · 19 = 2 · 20 − 2, for da har du tatt med én for mye to ganger.",
    )
    tips(
        "deling", "Hva er det å dele?",
        "Å dele er å fordele likt. 12 : 3 spør hvor mye hver får når 3 deler på 12.",
        "Å dele er det motsatte av å gange. 3 · 4 = 12, og derfor er 12 : 3 = 4.",
        "Er tallet stort, kan du dele det opp i to tall som er lette å dele. Begynn gjerne med 10 ganger det du skal dele på.",
        "Skal du dele på 4, kan du halvere to ganger. Skal du dele på 8, halverer du tre ganger.",
    )
    tips(
        "overslag", "Hva er et overslag?",
        OVERSLAG,
        "Bytt ut tallene med runde tall som ligner. 98 er nesten 100, og 100 er mye lettere å regne med.",
        "Runder du det ene tallet opp i pluss og gange, er det lurt å runde det andre ned. I minus og dele er det best å runde begge samme vei.",
        TILNAERMET,
    )
    tips(
        "plussDesimaltall", "Hva er et desimaltall?",
        DESIMALTALL,
        "10 tideler er 1 hel. Derfor er 0,5 + 0,5 = 1.",
        "Ta de hele for seg og tidelene for seg, og legg sammen til slutt.",
        "Er det ene tallet nesten helt, kan du regne med det hele tallet og rette det opp til slutt. Å legge til 0,9 er det samme som å legge til 1 og trekke fra 0,1.",
    )
    tips(
        "minusDesimaltall", "Hvordan trekker vi fra med komma?",
        DESIMALTALL,
        "Du kan ta bort i steg: først de hele, og så tidelene.",
        "Du kan også legge til like mye på begge tallene, så det du trekker fra, blir helt. Da er forskjellen den samme: 3 − 0,9 = 3,1 − 1.",
    )
    tips(
        "gangeNaerHundre", "Hvordan ganger vi med nesten 100?",
        "Å gange med 100 er lett: 5 · 100 = 500. Det bruker vi når tallet ligger nær 100.",
        "99 er én mindre enn 100. Da ganger du med 100 og trekker fra én gang: 5 · 99 = 500 − 5.",
        "101 er én mer enn 100. Da ganger du med 100 og legger til én gang: 5 · 101 = 500 + 5.",
    )
    tips(
        "delAvTall", "Hva skjer når vi ganger med mindre enn 1?",
        "Å gange med et tall mellom 0 og 1 er å ta en del av noe. Derfor blir svaret mindre enn tallet du begynte med.",
        "0,5 er en halv, 0,25 er en firedel, og 0,1 er en tidel.",
        "En halv finner du ved å dele på 2. En firedel finner du ved å halvere to ganger. En tidel finner du ved å dele på 10.",
        "De andre setter du sammen av disse: 0,75 er tre firedeler, og 0,2 er to tideler.",
    )
    tips(
        "overslagDesimaltall", "Hvordan gjør vi overslag med komma?",
        OVERSLAG,
        "Bytt ut tallene med hele eller runde tall som ligner. 1,9 er nesten 2, og 99,50 kr er nesten 100 kr.",
        TILNAERMET,
    )

    // Tallrekker
    tips(
        "fastHoppOpp", "Hva er en tallrekke?",
        TALLREKKE,
        "Finn ut hvor mye det øker fra ett tall til det neste. Det kaller vi hoppet. I 2, 4, 6, 8 er hoppet 2 hver gang.",
        "Sjekk at hoppet er like stort hele veien. Da legger du det samme til det siste tallet.",
    )
    tips(
        "fastHoppNed", "Hva gjør vi når rekka går nedover?",
        TALLREKKE,
        "Finn ut hvor mye det minker fra ett tall til det neste. Det kaller vi hoppet. I 8, 6, 4, 2 er hoppet 2 hver gang, men nedover.",
        "Sjekk at hoppet er like stort hele veien. Da trekker du det samme fra det siste tallet.",
    )
    tips(
        "voksendeHopp", "Hva gjør vi når hoppene ikke er like store?",
        TALLREKKE,
        "Hoppet er forskjellen fra ett tall til det neste. I 0, 1, 3, 6 er hoppene 1, 2 og 3. De blir 1 større hver gang.",
        "Finn hoppene først, og se etter mønsteret i dem. Da vet du hvor stort det neste hoppet er, og det legger du til det siste tallet.",
    )
    tips(
        "dobling", "Hva er det å doble?",
        TALLREKKE,
        "Å doble er å gange med 2. I 1, 2, 4, 8 er hvert tall dobbelt så stort som det foran.",
        "Et tegn på dobling er at hoppene vokser fort. Sjekk om det første tallet ganget med 2 blir det andre, og om det samme gjelder videre.",
    )
    tips(
        "kvadrattall", "Hva er et kvadrattall?",
        "Et kvadrattall er et helt tall ganget med seg selv. 9 er et kvadrattall, for 3 · 3 = 9.",
        "Navnet passer til figuren: Du kan legge 9 brikker i et kvadrat med 3 rader og 3 brikker i hver.",
        "Finn ut hvilket tall som er ganget med seg selv i hvert ledd. Da ser du hvilket som kommer etter.",
    )
    tips(
        "toRegler", "Hva er to regler på skift?",
        TALLREKKE,
        "Noen rekker har to regler som bytter på. I 0, 1, 2, 3, 6 legger vi først til 1, så dobler vi, og så begynner vi på nytt.",
        "Se på annethvert hopp. Passer den samme regelen på det første og det tredje, har du funnet den ene. Den andre står i mellom.",
        "Til slutt må du se hvilken av reglene det er sin tur.",
    )

    // Funksjoner
    tips(
        "koordinater", "Hva er koordinater?",
        "Et koordinatsystem er to tallinjer som krysser hverandre. Den vannrette heter x-aksen, og den loddrette heter y-aksen. Begge er 0 der de møtes.",
        "Koordinatene er adressen til et punkt. Det første tallet sier hvor langt du går til siden, og det andre hvor langt du går opp eller ned. (5, 2) er 5 til høyre og 2 opp.",
        "Går du til venstre eller nedover, er tallene negative.",
    )
    tips(
        "funksjonsverdi", "Hva er en funksjon?",
        FUNKSJON,
        "x er tallet du putter inn, og f(x) er tallet som kommer ut. f er bare navnet på funksjonen. Vi leser det «f av x».",
        "f(x) = 2x + 1 er oppskriften på hva maskinen gjør: Gang tallet med 2, og legg til 1. 2x betyr nemlig 2 · x.",
        "f(10) spør hva som kommer ut når du putter inn 10. Bytt ut x med 10, og regn: 2 · 10 + 1 = 21.",
    )
    tips(
        "leseGraf", "Hva er en graf?",
        FUNKSJON,
        "En graf er en tegning av funksjonen. Tallet du putter inn, heter x og står på den vannrette aksen. Tallet som kommer ut, heter y og står på den loddrette.",
        "Hvert punkt på linja viser en x og en y som hører sammen. Kjenner du x, finner du tallet på x-aksen, går rett opp til linja og så rett bort til y-aksen. Kjenner du y, går du motsatt vei.",
    )
    tips(
        "leddeneIFormelen", "Hva betyr tallene i formelen?",
        "$LINJEFORMEL x er det som endrer seg, og y er det du får ut.",
        "Tallet foran x heter stigningstallet. Det sier hvor mye y øker hver gang x øker med 1.",
        "Tallet uten x heter konstantleddet. Det er det samme uansett hva x er. Der krysser linja y-aksen.",
        "Et treningssenter tar 300 kr for å melde deg inn og 200 kr i måneden. Da er konstantleddet 300, for det betaler du bare én gang. Stigningstallet er 200, for det kommer på nytt hver måned.",
    )
    tips(
        "stigningIGraf", "Hva er stigningstallet?",
        "Stigningstallet sier hvor bratt linja er. Det er hvor mye y øker når x øker med 1.",
        "Finn et sted der linja går midt gjennom et hjørne i rutenettet. Gå én rute til høyre, og tell hvor mange ruter du må opp eller ned for å treffe linja igjen.",
        "Må du opp, er stigningstallet positivt. Må du ned, er det negativt.",
    )
    tips(
        "finnXIFunksjon", "Hvilket tall ble puttet inn?",
        FUNKSJON,
        "Tallet du putter inn, heter x, og tallet som kommer ut, heter f(x). Her vet vi hva som kom ut, og skal finne ut hva som ble puttet inn.",
        "Skriv formelen, og sett den lik tallet som kom ut. Da har du en likning med x.",
        "Så gjør du det samme på begge sider til x står alene. Ta først bort tallet som er lagt til eller trukket fra, og så tallet som er ganget med x.",
    )
    tips(
        "formelFraTekst", "Hvordan blir en tekst til en formel?",
        "En formel er en regel skrevet med tall og bokstaver. Her er x det som endrer seg, for eksempel antall måneder. y er det vi får ut, for eksempel prisen.",
        "Se etter to tall i teksten: ett som er der uansett, og ett som kommer én gang for hver x. Det siste skal ganges med x.",
        "Et treningssenter tar 300 kr for å melde deg inn og 200 kr i måneden. Da blir formelen y = 200x + 300.",
        "Blir det mindre for hver x, trekker vi fra i stedet for å legge til.",
    )
    tips(
        "stigningToPunkter", "Hvordan finner vi stigningstallet uten graf?",
        "Stigningstallet sier hvor mye y øker når x øker med 1.",
        "Et punkt skrives (x, y), så det første tallet er x, og det andre er y.",
        "Finn først ut hvor mye x øker fra det ene punktet til det andre, og så hvor mye y øker. Så deler du økningen i y på økningen i x. Da vet du hvor mye y øker for hver x.",
        "Blir y mindre, er stigningstallet negativt.",
    )
    tips(
        "nullpunkt", "Hva er et nullpunkt?",
        "En funksjon er en regel som gjør et tall om til et nytt tall. Tallet du putter inn, heter x, og tallet som kommer ut, heter f(x).",
        "Nullpunktet er tallet du må putte inn for å få ut 0. På en graf er det der linja krysser x-aksen.",
        "Sett formelen lik 0, så har du en likning. Gjør det samme på begge sider til x står alene.",
    )
    tips(
        "skjaeringspunkt", "Hva er et skjæringspunkt?",
        "Skjæringspunktet er punktet der to linjer krysser hverandre.",
        "I det punktet har linjene samme x og samme y. Derfor kan vi sette det y er i den ene formelen, lik det y er i den andre. Da får vi en likning med bare x.",
        "Samle x-ene på den ene siden og tallene på den andre. Gjør alltid det samme på begge sider.",
        "Dette kan du bruke til å sammenligne priser: Er to linjer to abonnementer, koster de like mye der linjene krysser hverandre.",
    )
    tips(
        "grafTilFormel", "Hvordan finner vi formelen til en linje?",
        LINJEFORMEL,
        "b heter konstantleddet. Det leser du av der linja krysser y-aksen.",
        "a heter stigningstallet. Begynn der linja krysser y-aksen, og gå én rute til høyre. Tell hvor mange ruter du må opp eller ned for å treffe linja igjen. Må du ned, er tallet negativt.",
        "Er stigningstallet 1, skriver vi bare x. Er det −1, skriver vi −x.",
    )

    // Mål og tid
    tips(
        "lengde", "Hvordan gjør vi om lengder?",
        "Den samme lengden kan måles i ulike enheter. Døra er like høy enten du måler den i meter eller i centimeter. Det er bare tallet som blir et annet.",
        "Disse er gode å kunne: 1 cm = 10 mm, 1 dm = 10 cm, 1 m = 100 cm, 1 km = 1000 m og 1 mil = 10 km.",
        TOMMELREGEL,
    )
    tips(
        "masseOgVolum", "Hva betyr kilo, desi og milli?",
        "Vi veier i gram og måler det som er flytende, i liter. Det lille ordet foran sier hvor stor enheten er.",
        "Kilo betyr tusen, og hekto betyr hundre. Desi er en tidel, centi er en hundredel, og milli er en tusendel.",
        "Derfor er 1 kg = 1000 g, 1 hg = 100 g, 1 l = 10 dl, 1 l = 100 cl og 1 l = 1000 ml.",
        TOMMELREGEL,
    )
    tips(
        "klokka", "Hvordan leser vi en klokke med visere?",
        VISERNE,
        "Se på den lange viseren først. Peker den på 12, er det hel time. Peker den på 3, er det kvart over, og peker den på 9, er det kvart på.",
        "Peker den på 6, er det halv, og da sier vi timen som kommer: «Halv tre» er en halv time før tre.",
        "Rett før og rett etter går vi ut fra halv. «Ti på halv tre» er 10 minutter før halv tre, og «ti over halv tre» er 10 minutter etter.",
    )
    tips(
        "timerOgMinutter", "Hvor mye er en time?",
        "En time er 60 minutter, og ett minutt er 60 sekunder. Et døgn er 24 timer. Det er ikke 10 eller 100, slik det er med meter og gram.",
        "Skal du gjøre timer om til minutter, ganger du med 60. To timer er 60 + 60 minutter.",
        "Er det noen minutter i tillegg, legger du dem til etterpå.",
    )
    tips(
        "lengdeMedKomma", "Hvordan flytter vi kommaet?",
        "Disse er gode å kunne: 1 cm = 10 mm, 1 dm = 10 cm, 1 m = 100 cm, 1 km = 1000 m og 1 mil = 10 km.",
        TOMMELREGEL,
        "Når du ganger med 10, flytter du kommaet én plass til høyre. Med 100 er det to plasser, og med 1000 er det tre. Når du deler, flytter du det like mange plasser til venstre.",
        "Mangler det sifre, fyller du på med 0: 6,5 · 100 = 650.",
    )
    tips(
        "masseOgVolumMedKomma", "Hvordan flytter vi kommaet?",
        "Kilo betyr tusen, og hekto betyr hundre. Desi er en tidel, centi er en hundredel, og milli er en tusendel. Derfor er 1 kg = 1000 g og 1 l = 10 dl.",
        TOMMELREGEL,
        "Når du ganger med 10, flytter du kommaet én plass til høyre. Med 100 er det to plasser, og med 1000 er det tre. Når du deler, flytter du det like mange plasser til venstre.",
        "Mangler det sifre, fyller du på med 0: 6,5 · 100 = 650.",
    )
    tips(
        "digitalklokke", "Hvordan leser vi en digital klokke?",
        "Timen står først, og så minuttene. Kl. 14.03 er 3 minutter over 14.",
        "Etter klokka 12 på dagen fortsetter den å telle: 13, 14, 15. Trekk fra 12, så har du timen vi sier. 14 − 12 = 2, så kl. 14.03 er 3 minutter over to.",
        "«Halv tre» er en halv time før tre, ikke etter. Rett før og rett etter går vi ut fra halv: «Ti på halv tre» er 10 minutter før halv tre.",
    )
    tips(
        "viserTilDigital", "Hvordan blir viserne til tall?",
        VISERNE,
        "En klokke med visere går rundt to ganger i døgnet, så den ser lik ut om morgenen og om kvelden. En digital klokke teller helt til 24.",
        "Er det etter klokka 12 på dagen, legger du til 12 timer. Er klokka 3 minutter over to om ettermiddagen, er det kl. 14.03, for 2 + 12 = 14.",
    )
    tips(
        "digitalTilViser", "Hvor skal viserne peke?",
        VISERNE,
        "Timen står først på en digital klokke, og så minuttene. Er timen større enn 12, trekker du fra 12.",
        "Den lange viseren peker på 3 når det har gått 15 minutter, på 6 når det har gått 30, og på 9 når det har gått 45.",
        "Den korte viseren flytter seg sakte mot neste time. Er det halv, står den midt mellom to tall.",
    )
    tips(
        "tidFram", "Hvordan regner vi oss fram i tid?",
        "En time har 60 minutter. Når minuttene kommer til 60, begynner en ny time, og minuttene starter på 0 igjen.",
        "Ta de hele timene først. Så går du fram til neste hele time, og til slutt legger du til minuttene som er igjen.",
        "Begynner du kl. 8.50 og skal 15 minutter fram, er det først 10 minutter til kl. 9.00. Da er det 5 minutter igjen, og til slutt er klokka 9.05.",
    )
    tips(
        "toEnheter", "Hvorfor må enhetene være like?",
        "20 m og 1 cm er ikke 21 av noe, for meter og centimeter er ikke like lange. Først må alt være i samme enhet.",
        "Gjør om den største enheten til den minste: 20 m = 2000 cm. Så legger du til resten: 2000 cm + 1 cm = 2001 cm.",
        "Kilo betyr tusen, så det er 1000 m i en kilometer og 1000 g i en kilo. Det er 100 cm i en meter og 10 dl i en liter.",
    )
    tips(
        "timerMedKomma", "Hva betyr timer med komma?",
        "0,5 timer er en halv time. Det er ikke 50 minutter, for en time har 60 minutter og ikke 100.",
        "Tallet rett bak kommaet er tideler av en time. En tidel av en time er 6 minutter, for 60 : 10 = 6.",
        "Ta de hele timene for seg. Hver av dem er 60 minutter. Så legger du til minuttene fra tidelene.",
    )
    tips(
        "tidMellom", "Hvordan finner vi ut hvor lang tid det tar?",
        "Vi kan ikke trekke klokkeslett fra hverandre som vanlige tall, for en time har 60 minutter og ikke 100.",
        "Tell oppover i steg i stedet: først til neste hele time, så hele timer, og til slutt minuttene som er igjen.",
        "Fra kl. 8.50 til kl. 9.05 er det 10 minutter til hel time, og så 5 minutter til. Det blir 15 minutter.",
    )

    // Kosthold har én type med regning
    tips(
        "naeringstabell", "Hva står i tabellen på pakka?",
        "Tabellen viser hvor mange gram det er av hvert næringsstoff i 100 g av maten. Alle bruker 100 g, og da kan vi sammenligne pakker som er ulike store.",
        "Spiser du mer eller mindre enn 100 g, må du regne om. 200 g er dobbelt så mye, 50 g er halvparten, og 10 g er en tidel.",
        "«Hvorav» betyr «og av dette». Sukkerartene er en del av karbohydratet, og ikke noe som kommer i tillegg.",
    )
}
