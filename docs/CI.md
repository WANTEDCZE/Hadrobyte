# GitHub Actions

Workflow [Android CI](../.github/workflows/android.yml) běží při změnách ve větvích `main` a `master`, při pull requestu a po ručním spuštění **Run workflow**.

## Kontroly a výstupy

Prostředí: Ubuntu 24.04, JDK 17, Android SDK Platform 35 a Build Tools 35.0.0. Sestavení používá Gradle Wrapper z projektu.

1. Spustí JVM testy herních pravidel, vstupu a časování.
2. Provede Android `lintDebug`.
3. Sestaví debug APK, testovací APK a nepodepsané release APK.
4. Uloží výsledky a protokoly na 14 dní.

| Artefakt | Obsah |
| --- | --- |
| `Hadrobyte-debug-apk` | Vývojová varianta podepsaná klíčem CI. |
| `Hadrobyte-release-UNSIGNED` | Release APK k následnému podpisu. |
| `Hadrobyte-instrumentation-apk` | Runner pro testování na Androidu. |
| `Hadrobyte-reports` | Výsledky JVM testů a Android lint. |

Výstupy jsou v **Actions → konkrétní běh → Artifacts**. Stažení vyžaduje přihlášení a přístup k repozitáři; podrobnosti uvádí [dokumentace GitHubu](https://docs.github.com/en/actions/how-tos/manage-workflow-runs/download-workflow-artifacts).

Oficiální instalační APK používá distribuční podpis. Vývojový podpis CI se může mezi běhy změnit; pro aktualizace vydané aplikace je potřeba zachovat její podpisovou identitu. Postup publikování je v [RELEASING.md](RELEASING.md).

Běhové testy na zařízení se spouštějí samostatně podle [TESTING.md](TESTING.md).

## Verze akcí

Akce jsou připnuté na konkrétní commity. Při aktualizaci je potřeba zkontrolovat oficiální vydání a změnit SHA i poznámku verze ve workflow.

| Akce | Vydání | Commit |
| --- | --- | --- |
| `actions/checkout` | [v7.0.1](https://github.com/actions/checkout/releases/tag/v7.0.1) | `3d3c42e5aac5ba805825da76410c181273ba90b1` |
| `actions/setup-java` | [v6.3.0](https://github.com/actions/setup-java/releases/tag/v6.3.0) | `d1374f8ac74474200d16ef8ecee22c7ae7a51880` |
| `actions/upload-artifact` | [v7.0.2](https://github.com/actions/upload-artifact/releases/tag/v7.0.2) | `cf430e030ddbb5b0abf93d22962f4752f3646cd9` |

Workflow používá oprávnění `contents: read`; checkout neuchovává přihlašovací údaje v konfiguraci Gitu. Viz [zabezpečení GitHub Actions](https://docs.github.com/en/actions/reference/security/secure-use).

## Řešení chyb

| Krok | Kde hledat příčinu |
| --- | --- |
| Příprava SDK | Dostupnost Android SDK a Google repozitáře. |
| JVM testy | Konkrétní selhání v `engine-tests.txt`. |
| Gradle nebo lint | První chyba v logu a report v `Hadrobyte-reports`. |
| Uložení artefaktů | Zda předchozí sestavení vytvořilo očekávaný soubor. |
