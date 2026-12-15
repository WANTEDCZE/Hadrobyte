# Ikona Hadrobyte

![Ikona Hadrobyte](../branding/hadrobyte-icon-512.png)

Zelený pixelový had se zlatým soustem navazuje na retro vzhled hry. Tmavé pozadí používá barvu `#101923`.

Barevný motiv byl vytvořen pro projekt Martina Bělohoubka s pomocí AI. Součástí grafiky je také samostatný upravitelný vektor pro monochromatické ikony. Licenční informace jsou v [oznámeních třetích stran](../THIRD_PARTY_NOTICES.md) a v [licenci projektu](../LICENSE).

## Zdrojové soubory

| Soubor | Účel |
| --- | --- |
| `branding/hadrobyte-generated-original.png` | Původní obrázek, 1254 × 1254 px, s průhledným pozadím. |
| `branding/hadrobyte-master-1024.png` | Vycentrovaný průhledný master 1024 × 1024 px. |
| `branding/hadrobyte-icon-512.png` | Ikona 512 × 512 px, 32bitové PNG s neprůhledným pozadím. |
| `branding/export-icons.sh` | Export velikostí pomocí ImageMagick 7. |
| `app/src/main/res/mipmap-*/ic_launcher_foreground.png` | Průhledná popředí adaptivní ikony pro jednotlivé hustoty displeje. |
| `app/src/main/res/mipmap-anydpi/ic_launcher.xml` | Definice adaptivní ikony. |
| `app/src/main/res/drawable/ic_hadrobyte_monochrome.xml` | Vektorová monochromatická vrstva. |

## Adaptivní ikona

Ikona má samostatné pozadí a průhledné popředí. Každá vrstva odpovídá 108 × 108 dp a hlavní motiv je široký 54 dp. Výsledný tvar určuje launcher. Monochromatická vrstva slouží pro systémově tónované ikony na podporovaných launcherech Androidu 13 a novějšího.

| Hustota | Rozměr vrstvy |
| --- | --- |
| mdpi | 108 × 108 px |
| hdpi | 162 × 162 px |
| xhdpi | 216 × 216 px |
| xxhdpi | 324 × 324 px |
| xxxhdpi | 432 × 432 px |

## Opětovný export

Exporty jsou uložené v repozitáři. K jejich vytvoření je potřeba ImageMagick 7 s příkazem `magick` v `PATH`. Z kořene projektu spusť:

```bash
bash branding/export-icons.sh
```

Skript z původního obrázku vytvoří master, ikonu s pozadím a průhledné vrstvy pro Android. Při výměně zdrojového obrázku uprav ořez ve skriptu a zkontroluj umístění motivu v maskách launcheru. Monochromatický vektor se upravuje samostatně.

## Dokumentace Androidu

- [Adaptivní ikony](https://developer.android.com/develop/ui/compose/system/icon_design_adaptive)
- [Specifikace ikon Google Play](https://developer.android.com/distribute/google-play/resources/icon-design-specifications)
