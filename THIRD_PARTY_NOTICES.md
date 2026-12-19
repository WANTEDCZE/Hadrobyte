# Licence a původ součástí

## Hadrobyte

**Autor projektu: Martin Bělohoubek.** Programování a tvorba grafiky probíhaly s pomocí AI.

Herní kód, testy, dokumentace a vlastní prostředky projektu jsou poskytované pod [MIT licencí](LICENSE), v rozsahu práv, která lze udělit. Copyright © 2026 Martin Bělohoubek.

## Grafika a zvuky

Barevná ikona byla vytvořena pro Hadrobyte s pomocí AI. Zdrojové obrázky, Android vrstvy a postup exportu jsou popsané v [dokumentaci ikony](docs/icon-assets.md).

Třináct zvukových efektů vzniká syntézou v `tools/generate_audio.py`, který používá standardní knihovnu Pythonu. WAV soubory v `app/src/main/res/raw/` lze tímto generátorem znovu vytvořit.

Rozhraní používá systémové fonty a Android API Canvas a SoundPool.

## Gradle Wrapper — Apache License 2.0

Soubory `gradlew`, `gradlew.bat` a `gradle/wrapper/gradle-wrapper.jar` pocházejí z Gradlu 8.11.1 a zachovávají licenci **Apache License 2.0**. Původní licenční hlavičky a oznámení jsou součástí repozitáře:

- [Gradle-LICENSE.txt](licenses/Gradle-LICENSE.txt)
- [Gradle-NOTICE.txt](licenses/Gradle-NOTICE.txt)
- `META-INF/LICENSE` v Gradle Wrapper JARu

Zdroj: [Gradle 8.11.1 LICENSE](https://github.com/gradle/gradle/blob/v8.11.1/LICENSE).

## Vývojové nástroje

Android Gradle Plugin, Android SDK, JDK a další sestavovací nástroje mají vlastní licenční podmínky. Verze nástrojů a GitHub Actions používaných projektem popisuje [CI dokumentace](docs/CI.md).

Při přidání externí knihovny nebo prostředku doplň jeho původ, licenci a požadovaná oznámení do tohoto seznamu.
