# Kontrola vydání 1.2.0

Datum: **15. 12. 2026** · `versionCode 3`

## Výsledky

| Kontrola | Výsledek |
| --- | --- |
| JVM: pravidla, gesta a plánování kroků | **PASS — 23 případů, 65 277 ověření.** |
| JVM: historie a čas partie | **PASS — 15 případů, 3 087 ověření.** |
| JVM celkem | **PASS — 38 případů, 68 364 ověření.** [Výpis](engine-tests.txt) |
| Android 11 / API 30 | **PASS — 33 scénářů, 3 296 ověření.** [Výpis](android-smoke-test.txt) |
| Android 16 / API 36 | **NEÚPLNÉ — 26 dokončených scénářů, 3 181 ověření; běh skončil timeoutem při ukončování aktivity.** [Výpis](android-api36-test.txt) |
| Android lintDebug | **PASS — 0 problémů.** |
| Sestavení | **PASS** — debug, testovací APK, podepsané release APK a AAB. |
| Aktualizace Hadrobyte 1.1.0 → 1.2.0 | **PASS** — stejný podpis, `versionCode 2 → 3`, zachovaných 26 hodnot včetně všech 18 rekordů a rozehrané hry. |
| Zvukové prostředky | **PASS** — všech 8 WAV se načetlo bez chyby dekódování; samostatný přepínač zatáčení prošel. |
| Podpis APK | **PASS** — `apksigner verify`, původní distribuční certifikát. |
| Podpis AAB a struktura balíčku | **PASS** — `jarsigner -verify` a `bundletool validate`, stejný distribuční certifikát. |

Instrumentace běžela nad skutečným podepsaným release APK a testovacím APK se shodným podpisem. Úplná instrumentace na API 30 ověřila tlačítka a dotyková gesta, rychlé navazující zatáčky, odpočet a pauzu, návrat z pozadí, změnu jazyka a klávesnici. Nové scénáře pokrývají citlivost, motivy, nezávislý náhled ovládání, uložení nastavení, výsledek partie, opakování se stejnými pravidly a historii s filtry.

Celkem 36 rozložení v obou orientacích ověřilo všechny velikosti, polohy a vyšší umístění ovladače. Směrová tlačítka zůstala na obrazovce, nepřekrývala se a měla dotykové plochy alespoň 48 dp. Aktivní čas nezahrnuje odpočet ani pauzu; dokončení partie se do historie zapisuje pouze jednou.

## Aktualizace starší instalace

Na emulátoru Androidu 11 bylo nejprve nainstalováno vydané APK 1.1.0. Po načtení známých dat ve starém formátu následovala běžná aktualizace pomocí `adb install -r`, bez mazání dat aplikace. Kontrola ověřila přesnou shodu všech 26 původních hodnot, včetně 18 rekordů, jazyka, nastavení zvuku, rychlé odezvy a rozehrané pozice. Dokončení převzaté partie přidalo právě jeden výsledek a ponechalo její dříve neměřený úplný čas označený jako nedostupný.

## Testovací prostředí a rozsah

Úplný běh použil standardní obraz AOSP Androidu 11 / API 30. Částečný běh Androidu 16 / API 36 použil obraz Google APIs. Šlo o emulátory x86_64 s rozlišením 720 × 1280 px při 320 dpi; při otočení 1280 × 720 px. Zařízení běžela samostatně bez hardwarové akcelerace KVM.

Na API 36 prošlo prvních 26 scénářů včetně zvuků, nastavení, motivů, citlivosti, náhledu ovládání a všech 36 rozložení. Při dalším restartu aktivity test narazil na limit 15 sekund pro její ukončení. Systémový log současně obsahoval opakované ANR služeb Google, telefonu a launcheru a timeouty systémových přechodů. Běh proto není označen jako úspěšný.

Následně byl připraven čistý standardní obraz AOSP Androidu 16. Při prvním spuštění watchdog ukončil systémový proces; po automatickém restartu se opakovalo ANR System UI, ještě před instalací Hadrobyte. Dokončení bootu bylo nakonec hlášeno, plně odemčený stav uživatele ale nebyl potvrzen. Test aplikace na tomto obrazu nezačal. Celou sadu API 36 se v tomto prostředí nepodařilo dokončit. Její výsledek je potřeba doplnit z emulátoru s KVM nebo fyzického zařízení; tyto výsledky zatím nejsou k dispozici.

Náhledy v dokumentaci pocházejí z aplikace na Androidu 11; výsledková obrazovka a historie zobrazují ukázkové partie.

Zvukové testy ověřily dekódování a řízení přehrávače. Emulátory běžely bez zvukového výstupu. Poslech, vibrace, spotřeba a celková latence dotyku na fyzickém telefonu nebyly součástí tohoto měření. Úspěch automatických kontrol neznamená ověření na všech modelech telefonů.

GitHub Actions obsahuje sestavení APK/AAB a matici Android testů API 30 a 36. Výše uvedené výsledky pocházejí z místního sestavení a emulátorů; vzdálený běh GitHub Actions ani distribuce z Google Play nebyly součástí této kontroly.

## Identita distribuovaných souborů

| Údaj | APK | Android App Bundle |
| --- | --- | --- |
| Soubor | `Hadrobyte-1.2.0-Android11.apk` | `Hadrobyte-1.2.0-GooglePlay.aab` |
| Velikost | 370 500 bajtů | 297 134 bajtů |
| SHA-256 | `d48fb2ddade97d7d250fcc65dc8f06df99de8fb11f6b2e48613452ff358a7032` | `2f1be66940ec784cdfad56aac4b4ada0bb2b9467aaaa95c9a816c61bba4fb737` |
| Účel | Přímá instalace a aktualizace. | Nahrání do Google Play. |

Oba soubory mají identifikátor `cz.belohoubek.hadrobyte`, verzi `1.2.0` a `versionCode 3`. Jde o release varianty bez ladicího příznaku. Manifest nepožaduje žádná oprávnění. APK a AAB obsahují shodný kód DEX.

**SHA-256 podpisového certifikátu:** `3e6f324cc47ffb7f556b5d2cce1afdb15ce6425bebb63c53a9974289d7cd33cf`  
**Klíč:** RSA 3072. Podpisová identita je shodná s vydáním 1.1.0.

## Konfigurace sestavení

| Součást | Verze |
| --- | --- |
| Minimum Androidu | Android 11 / API 30 |
| Compile / target SDK | 36 / 36 |
| Build Tools | 36.0.0 |
| Android Gradle Plugin | 8.9.3 |
| Gradle Wrapper | 8.11.1 |
| JDK | 17 |

Postup opakování kontrol je v [TESTING.md](TESTING.md); podpis a publikování popisuje [RELEASING.md](RELEASING.md).
