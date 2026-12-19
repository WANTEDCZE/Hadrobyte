# Zásady soukromí Hadrobyte

**Autor a správce projektu:** Martin Bělohoubek  
**Verze aplikace:** 1.5.0

Hadrobyte je offline hra. Neodesílá osobní ani herní údaje na server, neobsahuje reklamy ani analytické SDK a nevyžaduje uživatelský účet.

## Místní data

V soukromém prostoru aplikace v telefonu se ukládají:

- jazyk, herní režim a rychlost;
- vzhled hada a plochy, barevný motiv, citlivost tahů, velikost a poloha ovladače, režim pouze gesty, celá obrazovka a LCD mřížka;
- nastavení zvuků, hlasitosti a hmatové odezvy;
- rekordy a rozehraná hra;
- posledních 20 dokončených výsledků včetně data, režimu, rychlosti, skóre, soust, délky hada a dostupné doby hraní;
- souhrnné statistiky včetně času hry, nasbíraných diamantů, dokončených Sprintů a postupu k úspěchům.

Tyto údaje slouží k zachování nastavení, pokračování ve hře a přehledu vlastních výsledků. Starší jednotlivé výsledky se při překročení limitu 20 her odstraní z historie; souhrnné statistiky zůstávají zachované. Identifikátor partie slouží pouze k místnímu ukládání a zabránění dvojímu započítání výsledku.

Hra nepřistupuje k poloze, kontaktům ani mikrofonu. Zvuky jsou součástí aplikace a přehrávají se místně.

## Úspěchy

Hra v telefonu uchovává postup k 32 medailím a označení nově získaných medailí. U rozehrané hry si pamatuje počet přejezdů přes okraj do dosažení cíle 20 a informaci, zda hráč sebral diamant v poslední sekundě. Neukládá trasu pohybu, jednotlivé dotyky ani časy odemčení medailí. Postup můžeš vynulovat v nabídce **Statistiky a úspěchy → Statistiky → Vynulovat úspěchy**.

## Odstranění dat a zálohování

Místní údaje lze odstranit v nastavení Androidu volbou pro vymazání dat aplikace nebo odinstalováním hry. Automatické zálohování dat aplikace je vypnuté. Hadrobyte neposkytuje cloudovou synchronizaci.

Volba **Nabídka → Záloha a obnova** umožňuje na tvůj pokyn uložit rekordy a nastavení do nešifrovaného textového souboru. Umístění vybíráš v systémovém správci souborů. Pokud vybereš cloudového poskytovatele, soubor zpracovává jeho služba. Export nezahrnuje historii, úspěchy, statistiky ani rozehranou hru. Odinstalování hry neodstraní samostatně uložené kopie. Ty lze smazat v místě, kam jsi je uložil.

## Kontakt a hlášení chyb

Dotazy k soukromí lze směřovat na autora prostřednictvím GitHub Issues tohoto repozitáře. Snímky obrazovky, videa a logy přidané k hlášení chyby jsou dobrovolným obsahem příspěvku na GitHubu.

GitHub, Android a distribuční služba zpracovávají vlastní provozní údaje podle svých zásad soukromí.

## English summary

Hadrobyte is an offline game by **Martin Bělohoubek**. It does not transmit personal or gameplay data, use advertising or analytics SDKs, or require an account. Settings, high scores, the saved session, the latest 20 results, achievements and aggregate gameplay statistics are stored locally. Medal progress stays on the device. It includes a capped edge-crossing count and a last-second diamond flag for the current game. Resetting achievements leaves statistics and scores intact. You can export settings and high scores to a plain text file using the system file picker. Your chosen storage provider handles this copy, which survives uninstallation. Remove it separately in the selected location. Result details include completion date, game rules, score, food, snake length and available play time. Older individual results leave the history when its 20-game limit is exceeded; aggregates remain. Clearing the app's data or uninstalling it removes its local data. Automatic app data backup is disabled. The game does not access location, contacts or the microphone. Privacy questions can be raised through this repository's GitHub Issues.
