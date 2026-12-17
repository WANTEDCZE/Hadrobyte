# Vydávání Hadrobyte na GitHubu

`applicationId`: `cz.belohoubek.hadrobyte` · verze 1.4.1 · `versionCode 10` · Android 11+. Pro aktualizace používejte stejný distribuční certifikát a vyšší `versionCode`. Soukromý klíč nesmí být součástí repozitáře.

## Automatické vydání

Workflow **Hadrobyte Release** je v `.github/workflows/release.yml`. Spouští se ručně na výchozí větvi nebo pushem tagu `vX.Y.Z`, který odpovídá `versionName`. Ověří, že zdrojový commit patří do historie výchozí větve. Poté spustí kompletní Android CI (JVM, lint, build, instrumentace API 30 a 36). Pokud kontrola neprojde, APK nepodepisuje.

### Jednorázové nastavení v GitHubu

1. V repozitáři otevřete **Settings → Environments → New environment**. Název musí být `github-release`.
2. Nastavte ochranu **Required reviewers** (správce vydání) a povolte pouze důvěryhodnou výchozí větev a tagy `v*`. Pokud vydáváte sami, umožněte vlastní schválení. Chraňte také změny workflow, výchozí větev a tvorbu tagů. Nikdy neschvalujte job z nezkontrolovaného commitu.
3. V tomto prostředí vytvořte čtyři **Environment secrets**. Použijte původní distribuční klíč ze své bezpečné zálohy:

| Název | Hodnota |
| --- | --- |
| `HADROBYTE_KEYSTORE_BASE64` | Celý soubor keystore převedený do Base64 bez zalomení. |
| `HADROBYTE_KEYSTORE_PASSWORD` | Heslo keystore. |
| `HADROBYTE_KEY_ALIAS` | Alias původního klíče. |
| `HADROBYTE_KEY_PASSWORD` | Heslo původního klíče. |

Base64 není šifrování. Vytvořte hodnotu na vlastním počítači, nikoli pomocí online převodníku. Například v PowerShellu:

```powershell
$path = Read-Host "Cesta k puvodnimu keystore"
[Convert]::ToBase64String([IO.File]::ReadAllBytes($path)) | Set-Clipboard
```

Vložte ji do příslušného tajemství v prostředí `github-release` a poté vymažte schránku (`Set-Clipboard -Value ''`). Hesla a zálohu klíče neukládejte do repozitáře ani do Release assets. Nevytvářejte nový klíč pro aktualizaci existující aplikace.

### Každé další vydání

1. Zkontrolujte `versionName` a vyšší `versionCode` v `app/build.gradle` a aktualizujte `docs/RELEASE_NOTES.md`.
2. Po nahrání kódu zkontrolujte **Actions → Android CI**. Poté otevřete **Actions → Hadrobyte Release → Run workflow**, vyberte výchozí větev a spusťte workflow. Alternativně vytvořte odpovídající tag přes Git: `git tag v1.4.1` a `git push origin v1.4.1`.
3. Po dokončení testů schvalte důvěryhodný job pro prostředí `github-release` (Review deployments), pokud je vyžadováno.
4. Workflow stáhne nepodepsané APK z téhož ověřeného běhu, podepíše je pomocí `apksigner` a porovná certifikát s původním SHA-256. Podpis probíhá odděleně od Gradlu; keystore se po podpisu odstraní.
5. V **Actions → běh Hadrobyte Release → Artifacts → Hadrobyte-signed-release** stáhněte ZIP s podepsaným APK a kontrolním součtem. Ověřte instalaci jako aktualizaci předchozího oficiálního APK na telefonu (bez odinstalování).
6. V **Releases** otevřete připravený koncept, zkontrolujte poznámky, tag, přílohy a zvolte **Publish release**. Workflow samo veřejné vydání nepotvrdí a existující vydání nikdy nepřepíše.

Výsledný název pro 1.4.1 je `Hadrobyte-1.4.1-Android11.apk`. Přílohy obsahují APK, SHA256SUMS.txt a LICENSE.txt. Zdrojový archiv vytváří GitHub. Jestliže koncept již existuje, vyřešte ho před dalším spuštěním; nepřepisujte dříve zveřejněný tag.

## Lokální sestavení

Použijte JDK 17, Android SDK Platform 36 a Build Tools 36.0.0. Debug APK: `./gradlew assembleDebug`. Nepodepsaný distribuční výstup: `./gradlew assembleRelease`. Ve Windows použijte `gradlew.bat`.

Pro lokální podpis lze použít Android Studio: **Build → Generate Signed Bundle / APK → APK → app → release**. Použijte původní keystore. Gradle podporuje také proměnné prostředí `HADROBYTE_KEYSTORE_PATH`, `HADROBYTE_KEYSTORE_PASSWORD`, `HADROBYTE_KEY_ALIAS` a `HADROBYTE_KEY_PASSWORD`; všechny čtyři musí být nastavené současně. Keystore uchovávejte mimo repozitář.

Oficiální dokumentace: [GitHub environments](https://docs.github.com/en/actions/how-tos/deploy/configure-and-manage-deployments/manage-environments), [GitHub Releases](https://docs.github.com/en/repositories/releasing-projects-on-github/managing-releases-in-a-repository), [Android signing](https://developer.android.com/studio/publish/app-signing).
