# Ověření Hadrobyte 1.3.2

16. 12. 2026 · podepsané APK · emulátor AOSP s Androidem 11 (API 30) · 320 dpi

## Navigační lišta a ovladač

Na displeji 720 × 1600 px s velkým ovladačem končila šipka **Dolů** na souřadnici 1 492 px. [Vysunutá navigační lišta](screenshots/hadrobyte-navigation.png) začínala na 1 504 px. Mezi ovladačem a lištou zůstalo **12 px**. Zobrazení a skrytí lišty nezměnilo šířku panelu hry. Snímek zachycuje připravenou pozici v režimu Pevné okraje.

Na displeji 720 × 1280 px se standardním ovladačem měl panel Labyrintu v běžném režimu šířku 417 px a v režimu celé obrazovky 485 px. Test ověřuje stabilní velikost během odpočtu, po startu i po návratu z otočení telefonu.

Při samostatné simulaci geometrie prošlo 27 648 kombinací rozměrů displeje, hustoty, orientace, rozměrů systémové lišty a nastavení ovladače. Ve vyzkoušených rozloženích se ovladač vešel do vyhrazeného prostoru. Pro výsledkovou obrazovku prošlo dalších 1 536 kombinací.

## Návrat do hry

- Tlačítko Domů pozastavilo hru. Po opětovném otevření zůstala pozice beze změny. Stisk středu ovladače a hned poté šipky Dolů otočil hada při prvním kroku.
- Při ručním obnovení hry fungovalo okamžité zatočení doleva. V doplňkovém testu krátkého tahu doprava bez mezilehlé události pohybu had zatočil před dalším krokem dolů.
- Testy kontrolují časování prvního kroku, přerušená gesta i počáteční odpočet nové hry. Neměří fyzickou latenci dotykového panelu telefonu.

## Sestavení a aktualizace

| Kontrola | Výsledek |
| --- | --- |
| [Instrumentační testy Androidu](android-1.3.2.txt) | Prošlo 45 scénářů a 5 552 kontrol. |
| [Herní logika, historie, palety a režimy Arcade](jvm-1.3.2.txt) | Prošlo 85 334 kontrol na JVM. |
| Aktualizace z 1.3.1 | Po instalaci přes původní APK se shodovalo všech 16 testovaných hodnot včetně nastavení, rekordů a rozehraného Labyrintu. |
| Gradle a Android Lint | Sestavení pomocí Gradle 8.11.1 a JDK 17 prošlo. Lint bez chyb a upozornění. |
| Identita | Balíček `cz.belohoubek.hadrobyte`, verze 1.3.2, kód verze 8, minimum API 30, cílové API 36. |
| Podpis APK | Stejný certifikát jako u 1.3.1. Kontroly `apksigner verify` a `zipalign -c 4` prošly. |

SHA-256 distribučního APK `35af9a677090f3966193459a1da1241a1c0d2794e76988ea627efb8a0aea4b0c`.

Ověření proběhlo na emulátoru. Fyzický telefon, Android 16 ani vzdálený běh GitHub Actions nebyly součástí tohoto testu.

[Postup testování](TESTING.md) · [Ověření verze 1.3.1](VERIFICATION-1.3.1.md)
