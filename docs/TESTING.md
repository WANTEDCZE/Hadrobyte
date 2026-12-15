# Testování

Pro sestavení jsou potřeba JDK 17, Android SDK Platform 35 a Build Tools 35.0.0. Příkazy se spouštějí v kořeni projektu.

## Herní pravidla, gesta a časování

Linux / macOS:

```bash
./scripts/test-engine.sh
```

Windows:

```bat
scripts\test-engine.cmd
```

Samostatné JVM testy pokrývají herní pravidla, validaci uložených dat, vstupní frontu, gesta a plánování kroků. Nevyžadují emulátor.

## Android build a lint

```bash
./gradlew --no-daemon lintDebug assembleDebug assembleDebugAndroidTest assembleRelease
```

Ve Windows použít `gradlew.bat`. Release APK bez podpisových proměnných zůstane nepodepsané; postup podpisu je v [RELEASING.md](RELEASING.md).

## Instrumentační testy

**Runner na začátku maže nastavení, rekordy a uloženou hru Hadrobyte.** Testy proto patří na vyhrazený emulátor nebo testovací zařízení s Androidem 11+.

Aplikace a testovací APK musí mít shodný podpis. Následující příkazy používají debug varianty sestavené na stejném počítači:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w cz.belohoubek.hadrobyte.test/cz.belohoubek.hadrobyte.SmokeInstrumentation
```

Výsledek určuje závěrečný výpis `PASS` nebo `FAIL` a počet dokončených případů; samotný návratový kód `adb` nemusí selhání runneru vyjádřit. Případné pády aplikace ukáže `adb logcat -b crash -d`.

Testy pokrývají start a odpočet, pauzu, návrat z pozadí, tlačítka, vstřikované dotykové události, nastavení, jazyk, klávesnici a obě orientace. Regrese gest zahrnují krátký tah bez MOVE, historii sloučených pohybů, plnou frontu zatáček, změnu aktivního prstu a zrušení dotyku. Zvuková část ověřuje načtení vzorků, vypnutí/zapnutí a životní cyklus přehrávače.

Debug podpis se liší od distribučního. Pro debug testy použít prostředí bez oficiální release instalace nebo zařízení určené k vývoji.

## Aktualizace a zachování dat

Tuto kontrolu provést před instrumentací, která data aplikace resetuje:

1. V předchozí verzi vytvořit známý rekord, upravit nastavení a pozastavit rozehranou hru.
2. Nainstalovat novou verzi se stejným `applicationId`, distribučním podpisem a vyšším `versionCode`.
3. Ověřit zachování rekordů a nastavení a obnovení hry v pozastaveném stavu.
4. Zaznamenat verze a výsledek kontroly.

## Kontrola na telefonu

Na fyzickém zařízení ověřit zvuk při různých hlasitostech, hmatovou odezvu, rychlé zatáčky, systémová gesta, návrat z pozadí a otočení displeje. Pro změny rozložení zkontrolovat menší displeje, zvětšené písmo a přístupnost ovladačů.

Výsledky konkrétního vydání jsou v [VERIFICATION.md](VERIFICATION.md). [GitHub CI](CI.md) spouští JVM testy, lint a sestavení; instrumentace běží samostatně na zařízení.
