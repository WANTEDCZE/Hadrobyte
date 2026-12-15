# Vydávání aplikace

Hadrobyte 1.2.0 používá `applicationId` a namespace `cz.belohoubek.hadrobyte`, `versionCode 3` a distribuční podpis. Aktualizace zachovává ID a podpisovou identitu a zvyšuje `versionCode`.

Sestavení používá JDK 17, Android SDK Platform 36 a Build Tools 36.0.0. Minimum zůstává Android 11 / API 30, cílová verze je Android 16 / API 36.

## Varianty sestavení

| Příkaz | Výsledek |
| --- | --- |
| `assembleDebug` | `app/build/outputs/apk/debug/app-debug.apk`, podepsané místním vývojovým klíčem. |
| `assembleRelease`, bez podpisových proměnných | `app/build/outputs/apk/release/app-release-unsigned.apk`, určené k následnému podpisu. |
| `assembleRelease`, se všemi podpisovými proměnnými | `app/build/outputs/apk/release/app-release.apk`, podepsané zadaným klíčem. |
| `bundleRelease` | `app/build/outputs/bundle/release/app-release.aab`; podepsané při nastavení všech podpisových proměnných, jinak nepodepsané. |

K přímé instalaci slouží podepsané APK. AAB je publikační formát pro Google Play a přímo se do telefonu neinstaluje. Podpisy a aktualizace popisuje [dokumentace Androidu](https://developer.android.com/studio/publish/app-signing).

## Podpis v Android Studiu

V nabídce **Build → Generate Signed Bundle / APK** vybrat **APK** pro přímou distribuci nebo **Android App Bundle** pro Google Play. Poté zvolit modul `app`, odpovídající keystore, alias a variantu `release`. Aktualizace existujícího vydání používá stejný distribuční klíč; nový klíč je vhodný pro samostatnou distribuční identitu.

## Podpis z příkazové řádky

Konfigurace v `app/build.gradle` načítá následující proměnné prostředí:

| Proměnná | Hodnota |
| --- | --- |
| `HADROBYTE_KEYSTORE_PATH` | Absolutní cesta ke keystore mimo repozitář. |
| `HADROBYTE_KEYSTORE_PASSWORD` | Heslo keystore. |
| `HADROBYTE_KEY_ALIAS` | Alias podpisového klíče. |
| `HADROBYTE_KEY_PASSWORD` | Heslo podpisového klíče. |

Nastavené musí být všechny čtyři proměnné, nebo žádná. Neúplná konfigurace sestavení zastaví. Keystore a hesla patří mimo repozitář, veřejné přílohy a výstupy CI.

### Windows — PowerShell 7.1+

```powershell
$env:HADROBYTE_KEYSTORE_PATH = Read-Host "Absolutni cesta ke keystore"
$env:HADROBYTE_KEY_ALIAS = Read-Host "Alias klice"
$env:HADROBYTE_KEYSTORE_PASSWORD = Read-Host "Heslo keystore" -MaskInput
$env:HADROBYTE_KEY_PASSWORD = Read-Host "Heslo klice" -MaskInput
try {
    .\gradlew.bat --no-daemon --no-configuration-cache assembleRelease bundleRelease
} finally {
    Remove-Item Env:HADROBYTE_KEYSTORE_PATH, Env:HADROBYTE_KEY_ALIAS, Env:HADROBYTE_KEYSTORE_PASSWORD, Env:HADROBYTE_KEY_PASSWORD -ErrorAction SilentlyContinue
}
```

Windows PowerShell 5.1 nepodporuje `Read-Host -MaskInput`; v tomto prostředí lze použít průvodce Android Studia. Viz [Read-Host](https://learn.microsoft.com/en-us/powershell/module/microsoft.powershell.utility/read-host).

### Linux / macOS — Bash

```bash
(
    read -r -p "Absolutni cesta ke keystore: " HADROBYTE_KEYSTORE_PATH
    read -r -p "Alias klice: " HADROBYTE_KEY_ALIAS
    read -r -s -p "Heslo keystore: " HADROBYTE_KEYSTORE_PASSWORD
    printf '\n'
    read -r -s -p "Heslo klice: " HADROBYTE_KEY_PASSWORD
    printf '\n'
    export HADROBYTE_KEYSTORE_PATH HADROBYTE_KEY_ALIAS HADROBYTE_KEYSTORE_PASSWORD HADROBYTE_KEY_PASSWORD
    ./gradlew --no-daemon --no-configuration-cache assembleRelease bundleRelease
)
```

Hesla se zadávají skrytě. Bash příklad používá samostatný subshell, takže proměnné po jeho ukončení nezůstávají v nadřazeném shellu.

## Kontrola vydání

1. Upravit `versionName`, zvýšit `versionCode` a doplnit [changelog](../CHANGELOG.md).
2. Spustit [testy a lint](TESTING.md), instrumentaci na Androidu 11 a 16 a sestavit podepsané release APK a AAB.
3. Ověřit instalaci, aktualizaci předchozí verze a zachování uložených dat.
4. Zapsat výsledky a SHA-256 distribuovaných souborů do [protokolu vydání](VERIFICATION.md).
5. Zkontrolovat podpis APK pomocí `apksigner verify --verbose --print-certs` z Android Build Tools a podpis AAB pomocí `jarsigner -verify -verbose -certs` z JDK.

Veřejný otisk distribučního certifikátu je uvedený v protokolu vydání. Soukromý klíč je potřeba bezpečně zálohovat pro další aktualizace.

## GitHub Releases

V **Releases → Draft a new release** vytvořit tag nad odpovídajícím commitem, například `v1.2.0`, a název vydání `Hadrobyte 1.2.0`. Doplnit změny z changelogu a přiložit podepsané APK, licenci a kontrolní součty. Po kontrole příloh vydání zveřejnit přes **Publish release**.

Vývojové a nestabilní verze označit jako **pre-release**. Zdrojový archiv příslušného tagu vytváří GitHub. Podrobnosti jsou v [dokumentaci GitHub Releases](https://docs.github.com/en/repositories/releasing-projects-on-github/managing-releases-in-a-repository).

## Google Play

1. V Play Console založit aplikaci s identifikátorem `cz.belohoubek.hadrobyte` a nastavit **Play App Signing**.
2. Nahrát podepsaný `app-release.aab` do testovacího kanálu a ověřit instalaci z Google Play, ovládání a aktualizace.
3. Doplnit stránku obchodu, hodnocení obsahu a údaje o zpracování dat podle skutečného chování aplikace. Podklady jsou v [README](../README.md), [zásadách soukromí](../PRIVACY.md) a [poznámkách k vydání](RELEASE_NOTES.md).
4. Dokončit testování a požadavky zobrazené pro daný vývojářský účet v Play Console a připravit produkční vydání.

Pro vzájemné aktualizace instalací z GitHubu a Google Play musí být kompatibilní aplikační podpis. Při prvním nastavení Play App Signing proto použít existující distribuční klíč aplikace. Samostatný **upload key** lze následně zaregistrovat pro podepisování nahrávaných AAB; APK pro přímou distribuci dál používá aplikační klíč. Pokud je upload key odlišný, sestavení AAB a přímo distribuovaného APK se provádějí samostatně s odpovídajícími podpisovými proměnnými.

Oficiální postupy: [Play App Signing](https://developer.android.com/studio/publish/app-signing), [Android App Bundle](https://developer.android.com/guide/app-bundle) a [cílová verze Androidu pro Google Play](https://developer.android.com/google/play/requirements/target-sdk).
