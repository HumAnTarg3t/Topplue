<p align="center"><img src="docs/logo/topplue-logo.svg" alt="Topplue" width="320"></p>

Topplue er en Android-app med små oppgaver som holder det grunnleggende ved like: matte, hoderegning, mål og tid, norsk, engelsk, sudoku, trafikkregler, muskler, kosthold og litt til. Den er for alle aldre.

- Appen sier ikke hva som er riktig før du sjekker svaret, og du får bare hint når du ber om det.
- Er temaet nytt, forklarer «Tips» hva regneoppgaven handler om, og viser et eksempel.
- Framgangsmåtene er de norske elever lærer på skolen.
- Alle oppgavene har en kilde du kan slå opp i.
- Ingen reklame, ingen konto og ingen sporing. Alt du gjør, blir på telefonen.
- Appen bruker internett bare til å sjekke om det finnes en ny versjon. Les mer om [personvern og internett](docs/personvern.md).

## Installere

Telefonen må ha Android 8 eller nyere.

1. Last ned `topplue-<versjon>.apk` fra [siste utgave](../../releases/latest) på telefonen, og åpne fila.
2. Første gang spør Android om du vil tillate installasjon fra appen du åpnet fila med. Slå det på, og gå tilbake.
3. Trykk på «Installer». Telefonen kan advare om at den ikke kjenner utvikleren.

Appen sier fra når det finnes en ny versjon. Gjør det samme for å oppdatere. Historikken og merkene blir værende. Du kan også lagre fremgangen i en fil nederst under «Statistikk», og hente den på en annen telefon.

## Feil og forslag

Har du funnet en feil, eller savner du noe? Skriv det under [Issues](../../issues). Ta med hva oppgaven spurte om, hva du svarte, og versjonen som står under «Om appen». Vi tar ikke imot kode fra andre.

## Bygge selv

Du trenger JDK 17 og Android SDK.

```bash
./gradlew :oppgaver:test :app:assembleDebug
```

- `oppgaver/` lager oppgavene, hintene og forklaringene. Den er ren Kotlin, og alle testene ligger her.
- `app/` er skjermbildene, laget med Jetpack Compose.
- [Metodeguiden](docs/metodeguide.md) sier hvordan alt skal forklares, og hvilke kilder det bygger på.

## Lisens

Topplue har lisensen [PolyForm Noncommercial 1.0.0](LICENSE.md). Kort sagt kan alle bruke, endre og dele appen og koden gratis, også skoler og ideelle organisasjoner, men ingen kan tjene penger på det. Teksten i lisensen er det som gjelder.

Appen er laget med Kotlin og Jetpack Compose, som har lisensen [Apache 2.0](app/src/main/assets/Apache-2.0.txt). Ordene i norskoppgavene er kontrollert mot [Norsk ordbank](https://www.nb.no/sprakbanken/ressurskatalog/oai-nb-no-sbr-110/) fra Språkbanken (CC BY).
