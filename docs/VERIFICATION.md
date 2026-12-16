# Ověření Hadrobyte 1.2.2

16. 12. 2026 · Android 11 (API 30) · emulátor AOSP · 720 × 1280 px · podepsané APK

## Ukončení hry

Počty úloh Hadrobyte v systémovém výpisu `adb shell dumpsys activity recents` po ovládání přes nabídku aplikace.

| Kontrolní bod | Počet úloh |
| --- | ---: |
| 1.2.1 po volbě Ukončit | 1 |
| 1.2.2 po volbě Ukončit | 0 |
| 1.2.2 po novém spuštění | 1 |
| 1.2.2 po stisknutí Domů | 1 |

Samostatný test v aplikaci kontroluje před opětovným spuštěním také zánik aktivity, uvolnění zvukového přehrávače a odebrání úlohy. Po novém spuštění ověřuje přesnou pozici a stav pauzy.

## Aktualizace a testy

| Kontrola | Výsledek |
| --- | --- |
| Aktualizace 1.2.1 → 1.2.2 bez odinstalování | Zachováno všech 38 testovaných hodnot včetně rozehrané partie, času hry, nastavení, 18 rekordů a tří záznamů historie. |
| Instrumentační testy | [Prošlo 35 scénářů, celkem 4507 kontrol.](android-1.2.2.txt) |
| Herní jádro, historie a palety | [Prošlo 68 427 kontrol ve třech sadách JVM.](jvm-1.2.2.txt) |
| Gradle | Sestavení vydání a instrumentace proběhlo úspěšně. |
| Android Lint | 0 chyb, 1 upozornění na nevyužitou ikonu `ic_gui_home`. |
| Podpis APK | `apksigner verify` i `zipalign -c 4` prošly. Stejný certifikát jako u 1.2.0 a 1.2.1. |

Starší vydání 1.2.1 bylo pro srovnání sestaveno z archivovaných zdrojů. Tato kontrola proběhla na emulátoru Androidu 11. Nezahrnuje fyzický telefon, Android 16 ani vzdálený běh GitHub Actions.

## Identita sestavení

- Balíček `cz.belohoubek.hadrobyte`, verze `1.2.2`, kód verze `5`, minimum API 30, cílové API 36.
- Distribuční sestavení bez ladicího příznaku a bez požadovaných oprávnění.
- SHA-256 certifikátu `3e6f324cc47ffb7f556b5d2cce1afdb15ce6425bebb63c53a9974289d7cd33cf`.
- SHA-256 lokálně podepsaného APK `e85897b298b6a25de9eecbb75488b88694dc3742007587292e655f14c6e49d9a`.

[Postup testování](TESTING.md) · [Starší ověření verze 1.2.0](VERIFICATION-1.2.0.md)
