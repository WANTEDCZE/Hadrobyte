# Architektura

Hadrobyte používá nativní Android Views a Canvas. Herní pravidla jsou oddělená od rozhraní a lze je testovat bez Androidu. Aplikace nemá externí běhové knihovny.

| Součást | Odpovědnost |
| --- | --- |
| `MainActivity.java` | Ovládání, nabídky, nastavení, životní cyklus a místní data. |
| `GameBoardView.java` | Vykreslení hrací plochy a příjem dotykových událostí. |
| `RetroLayout.java` | Rozložení plochy a ovladače podle prostoru okna. |
| `game/SnakeEngine.java` | Pohyb, potrava, kolize, skóre, fronta zatáček a validace uloženého stavu. |
| `game/SwipeTracker.java` | Zpracování směrových gest. |
| `game/StepClock.java` | Plánování herních kroků. |
| `SoundEffects.java` | Načítání a přehrávání zvuků, hlasitost a uvolnění prostředků. |
| `app/src/main/res/raw/` | Sedm krátkých zvukových efektů. |
| `app/src/androidTest/` | Instrumentační testy pro Android. |

Java zdroje jsou v `app/src/main/java/cz/belohoubek/hadrobyte/`.

## Herní smyčka a vstup

Herní stav se mění na hlavním vlákně; vykreslení ho pouze čte. Základní interval pohybu určuje rychlost a počet snědených soust. `StepClock` používá monotónní čas, takže změna hodin telefonu neovlivní průběh hry.

Při zapnuté rychlé odezvě může přijatá změna směru zkrátit čekání na další krok. Mezi kroky plánovač zachovává odstup alespoň 50 ms. Po zdržení provede jeden krok a pokračuje v časování bez série doháněcích pohybů.

Dotyková vrstva zpracovává průběžný pohyb, historii sloučených událostí i poslední polohu při zvednutí prstu. Při změně aktivního prstu znovu nastaví počátek tahu; zrušené gesto nevyvolá klepnutí. Tah odmítnutý plnou frontou se může přijmout při pokračování gesta po jejím uvolnění.

Engine blokuje otočení přímo zpět a uchovává nejvýše dvě platné zatáčky.

## Zvuk

Efekty vytváří [generátor zvuků](../tools/generate_audio.py) ve standardním Pythonu 3. WAV soubory mají 44,1 kHz, 16 bitů, jeden kanál a délku 28–483 ms.

`SoundEffects` používá `SoundPool` na samostatném vlákně. Událost s dosud nenačteným vzorkem přeskočí, aby nepozdržela hru. Hlasitost ve hře se kombinuje s hlasitostí médií telefonu; výchozí úroveň je 70 %. Vypnutí zvuku a přechod na pozadí zastaví přehrávání.

## Uložená data

Identifikátor aplikace i namespace jsou `cz.belohoubek.hadrobyte`. Nastavení používá soubor SharedPreferences `snake_retro`; rozehraná hra má verzovaný textový formát `SNAKE1`.

Při načtení engine ověřuje rozměry plochy, tělo hada, potravu, skóre a konzistenci stavu. Běžící hra se obnoví pozastavená. Uložené nastavení má přednost před výchozími hodnotami nové instalace.

Hadrobyte má vlastní datový prostor. Import ze samostatné aplikace Snake Retro není implementovaný.

Změna formátu uložení vyžaduje migraci a test starších stavů. Nové režimy a rychlosti musí mít jednoznačné klíče rekordů.
