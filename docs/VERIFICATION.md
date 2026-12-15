# Kontrola vydání 1.1.0

Datum: **15. 12. 2026** · `versionCode 2`

## Výsledky

| Kontrola | Výsledek |
| --- | --- |
| JVM testy pravidel, gest a časování | **PASS — 23 případů, 65 277 ověření.** [Výpis](engine-tests.txt) |
| Android instrumentace | **PASS — 19 případů, 330 ověření.** [Výpis](android-smoke-test.txt) |
| Android lintDebug | **PASS — 0 problémů.** |
| Čisté sestavení | **PASS** — debug, testovací APK a podepsané release APK. |
| Instalace release APK | **PASS** na Androidu 11 / API 30. |
| Souběžná instalace se Snake Retro | **PASS** — původní nastavení, rekord a uložená hra zůstaly zachované. |
| Zvukové prostředky | **PASS** — SoundPool načetl všech 7 WAV bez chyby dekódování. |

Instrumentace ověřila rychlá a navazující gesta, frontu zatáček, změnu aktivního prstu, tlačítka, odpočet, pauzu, návrat z pozadí, nastavení, CZ/EN a klávesnici. Otočení displeje zachovalo stav hry. Ovladače měly v obou orientacích nejméně 48 dp.

## Testovací prostředí

Android 11 / API 30, emulátor x86_64, displej 720 × 1280 px při 320 dpi; při otočení 1280 × 720 px. Instrumentace běžela nad release APK a testovacím APK se shodným podpisem.

Zvukové testy ověřily dekódování vzorků a řízení přehrávače. Emulátor běžel bez zvukového výstupu; poslech, vibrace, spotřeba a latence dotyku na fyzickém telefonu nebyly součástí tohoto měření.

## Identita APK

| Údaj | Hodnota |
| --- | --- |
| Soubor | `Hadrobyte-1.1.0-Android11.apk` |
| Varianta | Podepsané release APK bez ladicího příznaku. |
| Identifikátor | `cz.belohoubek.hadrobyte` |
| Verze | `1.1.0`, `versionCode 2` |
| Velikost | 304 068 bajtů |
| SHA-256 APK | `37044988f70594d984e1f0102fc2be0ee56b8a7c9180b166d045e40b81c50951` |
| SHA-256 podpisového certifikátu | `3e6f324cc47ffb7f556b5d2cce1afdb15ce6425bebb63c53a9974289d7cd33cf` |
| Podpis | RSA 3072; kontrola `apksigner verify` prošla. |
| Oprávnění | Manifest nepožaduje žádná oprávnění. |

## Konfigurace sestavení

| Součást | Verze |
| --- | --- |
| Minimum Androidu | Android 11 / API 30 |
| Compile / target SDK | 35 / 35 |
| Build Tools | 35.0.0 |
| Android Gradle Plugin | 8.9.3 |
| Gradle Wrapper | 8.11.1 |
| JDK | 17 |

Postup opakování kontrol je v [TESTING.md](TESTING.md); podpis a publikování popisuje [RELEASING.md](RELEASING.md).
