# Ověření Hadrobyte 1.3.1

16. 12. 2026 · podepsané APK · emulátor AOSP s Androidem 11 (API 30) · 720 × 1280 px

## Celá obrazovka

Na stejném emulátoru, se stejnou uloženou pozicí v Labyrintu a se standardní velikostí ovladače byly změřeny rozměry panelu hry včetně rámečku a skóre. Jde o rozměry nativního prvku `game_board`. Samotná mřížka má ve všech případech 24 × 24 polí.

| Režim | Rozměry panelu |
| --- | ---: |
| 1.3.1 v běžném režimu | 417 × 488 px |
| 1.3.0 na celou obrazovku | 540 × 632 px |
| 1.3.1 na celou obrazovku | 577 × 675 px |

Kontrola Labyrintu porovnává šířku panelu před startem, při odpočtu, za hry, po opětovném spuštění i po otočení telefonu zpět na výšku. Ověřuje také původní pozici v pauze a dostupnost ovládání.

## Výsledky

Testy ověřují dostupnost skóre, statistik a všech akcí bez posouvání po běžné partii i po vypršení Sprintu. Samostatný scénář ověřuje přepínání osmi ukázkových úspěchů, otočení telefonu s otevřenými výsledky a přechod do výběru map. Ukázkové snímky v dokumentaci používají připravené pozice na emulátoru.

## Sestavení a aktualizace

| Kontrola | Výsledek |
| --- | --- |
| [Instrumentační testy Androidu](android-1.3.1.txt) | Prošlo 42 scénářů a 5 531 kontrol. |
| [Herní logika, historie, palety a režimy Arcade](jvm-1.3.1.txt) | Prošlo 85 231 kontrol na JVM. |
| Aktualizace z verze 1.3.0 | Po instalaci přes předchozí APK zůstalo všech 16 testovaných hodnot včetně nastavení, rekordů a rozehraného Labyrintu. |
| Gradle a Android Lint | Sestavení pomocí Gradle 8.11.1 a JDK 17 prošlo. Lint nenašel žádné chyby ani upozornění. |
| Identita | Balíček `cz.belohoubek.hadrobyte`, verze 1.3.1, kód verze 7, minimum API 30, cílové API 36. |
| Podpis APK | Stejný certifikát jako u 1.3.0. Kontroly `apksigner verify` a `zipalign -c 4` prošly. |

SHA-256 distribučního APK `92c43c166e296c183768525407a231731c5fe904c2dbb8a7517a9874f8ebc21a`.

Ověření proběhlo na emulátoru. Fyzický telefon, Android 16 ani vzdálený běh GitHub Actions nebyly součástí tohoto testu.

[Postup testování](TESTING.md) · [Ověření verze 1.3.0](VERIFICATION-1.3.0.md)
