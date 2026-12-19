# GitHub Actions

Workflow [Android CI](../.github/workflows/android.yml) běží při změnách ve větvích `main` a `master`, při pull requestu, po ručním spuštění **Run workflow** a jako ověřovací část workflow Hadrobyte Release.

## Sestavení a kontrola kódu

Prostředí: Ubuntu 24.04, JDK 17, Android SDK Platform 36 a Build Tools 36.0.0. Sestavení používá Gradle Wrapper z projektu.

1. Spustí JVM testy herních pravidel, vstupu, časování, uložených výsledků i úspěchů.
2. Provede Android `lintDebug`.
3. Sestaví debug APK, testovací APK, nepodepsané release APK.
4. Uloží výsledky a protokoly na 14 dní.

| Artefakt | Obsah |
| --- | --- |
| `Hadrobyte-debug-apk` | Vývojová varianta podepsaná klíčem CI. |
| `Hadrobyte-release-UNSIGNED` | Release APK k následnému podpisu. |
| `Hadrobyte-instrumentation-apk` | Runner pro testování na Androidu. |
| `Hadrobyte-reports` | Výsledky JVM testů a Android lint. |

## Testy na Androidu

Po úspěšném sestavení běží samostatná matice emulátorů **Android 11 / API 30** a **Android 16 / API 36**. Každý job používá čerstvé testovací zařízení s hardwarovou akcelerací KVM a rozlišením 720 × 1280 px při 320 dpi. Před instalací ověřuje dokončení startu systému i stav uživatele `RUNNING_UNLOCKED`, aby byly dostupné soukromé soubory aplikace. Čekání má časový limit; při selhání se uloží diagnostika a job skončí chybou.

Na emulátoru s API 36 workflow před testem potvrdí systémovou nápovědu k režimu celé obrazovky. Zkontroluje uloženou hodnotu, aby systémové okno nepřerušilo odpočet při prvním spuštění Labyrintu. Toto nastavení platí pouze pro testovací emulátor.

Workflow sestaví a nainstaluje debug aplikaci a testovací APK se shodným podpisem. Poté přímo spustí `SmokeInstrumentation` přes `adb shell am instrument`. Úspěch vyžaduje současně `passed=true`, výpis `PASS`, nenulový počet dokončených případů i ověření a závěrečný `INSTRUMENTATION_CODE: -1`. Samotný návratový kód `adb` nestačí.

Runner používá testovací data a na začátku maže místní data Hadrobyte. Ruční spuštění proto patří jen na vyhrazený emulátor nebo testovací telefon. Další postupy jsou v [TESTING.md](TESTING.md).

Výsledky, log emulátoru, Logcat a poslední snímek obrazovky jsou v artefaktech `Hadrobyte-device-api-30` a `Hadrobyte-device-api-36`. Emulátory běží bez zvukového výstupu; poslech a hmatová odezva se ověřují na telefonu.

Výstupy jsou v **Actions → konkrétní běh → Artifacts**. Stažení vyžaduje přihlášení a přístup k repozitáři; podrobnosti uvádí [dokumentace GitHubu](https://docs.github.com/en/actions/how-tos/manage-workflow-runs/download-workflow-artifacts).

Oficiální instalační APK používá distribuční podpis. Samostatné workflow Hadrobyte Release podepisuje až ověřené APK v chráněném prostředí a vytváří koncept vydání. Vývojový podpis CI se může mezi běhy změnit; pro aktualizace vydané aplikace je potřeba zachovat její podpisovou identitu. Postup publikování je v [RELEASING.md](RELEASING.md).

## Verze akcí

Akce jsou připnuté na konkrétní commity. Při aktualizaci je potřeba zkontrolovat oficiální vydání a změnit SHA i poznámku verze ve workflow.

| Akce | Vydání | Commit |
| --- | --- | --- |
| `actions/checkout` | [v7.0.1](https://github.com/actions/checkout/releases/tag/v7.0.1) | `3d3c42e5aac5ba805825da76410c181273ba90b1` |
| `actions/setup-java` | [v6.3.0](https://github.com/actions/setup-java/releases/tag/v6.3.0) | `d1374f8ac74474200d16ef8ecee22c7ae7a51880` |
| `actions/download-artifact` | [v8.0.2](https://github.com/actions/download-artifact/releases/tag/v8.0.2) | `9000827ccba6bdab643e8b6fd33ac0654aef8333` |
| `actions/upload-artifact` | [v7.0.2](https://github.com/actions/upload-artifact/releases/tag/v7.0.2) | `cf430e030ddbb5b0abf93d22962f4752f3646cd9` |

Workflow používá oprávnění `contents: read`; checkout neuchovává přihlašovací údaje v konfiguraci Gitu. Viz [zabezpečení GitHub Actions](https://docs.github.com/en/actions/reference/security/secure-use). Emulátory spouští přímo nástroje Android SDK; zapnutí KVM vychází z [návodu GitHubu](https://github.blog/changelog/2024-04-02-github-actions-hardware-accelerated-android-virtualization-now-available/).

## Řešení chyb

| Krok | Kde hledat příčinu |
| --- | --- |
| Příprava SDK | Dostupnost Android SDK a Google repozitáře. |
| JVM testy | Konkrétní selhání v `engine-tests.txt`. |
| Gradle nebo lint | První chyba v logu a report v `Hadrobyte-reports`. |
| Spuštění emulátoru | Dostupnost KVM a `emulator.log` příslušného API. |
| Instrumentace | Výpis runneru a `logcat.txt`; při pádu se úspěch nepředpokládá. |
| Uložení artefaktů | Zda předchozí sestavení vytvořilo očekávaný soubor. |
