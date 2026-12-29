# Personvern og internett

## For deg som bruker appen

**Appen bruker internett bare til å sjekke om det finnes en ny versjon.** Alt annet virker uten nett.

- **Når:** én gang om dagen når du åpner appen, og hver gang du åpner «Om appen».
- **Hvordan:** Appen spør GitHub hvilken versjon som er den nyeste. Finnes det en nyere enn den du har, får du en knapp som åpner siden på GitHub. Appen laster ikke ned eller installerer noe selv.
- **Hva GitHub ser:** IP-adressen din, slik alle nettsteder gjør, og at det er Topplue som spør. Appen sender ikke med noe om deg, telefonen eller svarene dine.
- **Uten nett:** Appen hopper over sjekken og prøver igjen senere.
- **«Enheter i nærheten»:** På Android 17 kan denne tillatelsen stå under Topplue i innstillingene på telefonen. Android legger den til selv for apper som har tilgang til internett. Appen bruker den ikke, og du kan trygt slå den av.

Svarene, merkene og valgene dine lagres bare på telefonen. Appen har ingen konto, reklame eller sporing. Trykker du på en kilde, åpnes den i nettleseren, og da gjelder personvernreglene til den siden.

## For oss som lager appen

- Tillatelsen `android.permission.INTERNET` er der bare for `Versjonssjekk.kt`. Ingen annen kode skal bruke nettet.
- Sjekken er ett `HEAD`-kall til siden med den nyeste utgaven. Vi leser bare versjonen i adressen GitHub svarer med, og godtar bare adresser til våre egne utgaver.
- `User-Agent` er alltid `Topplue`. Ellers ville Android sendt med hvilken telefon det er.
- Android 17 legger til `ACCESS_LOCAL_NETWORK` fordi `targetSdk` er 36 og appen har internettilgang. Den blir borte når `targetSdk` er 37. Se [Androids forklaring](https://developer.android.com/privacy-and-security/local-network-permission).
- `PersonvernTest` stopper bygget hvis appen ber om flere tillatelser, eller hvis annen kode begynner å bruke nettet.
- Endrer vi noe av dette, må teksten her, i README og under «Om appen» (`PERSONVERN` i `Kilder.kt`) endres samtidig.
