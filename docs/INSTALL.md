# Instalace Hadrobyte

Hadrobyte podporuje telefony a tablety s **Androidem 11 a novějším**.

## Instalace APK

1. V sekci **Releases** tohoto repozitáře stáhni podepsané APK aktuální verze.
2. Otevři stažený soubor v telefonu.
3. Pokud Android požádá o povolení instalace, povol ji pro prohlížeč nebo správce souborů, ve kterém APK otevíráš.
4. Dokonči instalaci, spusť Hadrobyte a klepni na hrací plochu.

## Aktualizace a uložené hry

Novější oficiální APK instaluj přes stávající aplikaci. Aktualizace používají stejný identifikátor `cz.belohoubek.hadrobyte` a podpis. Odinstalování nebo vymazání dat odstraní místní rekordy, historii, nastavení i rozehranou hru.

Verze 1.2.0 zachová data z Hadrobyte 1.1.0. Nová historie se začne plnit dokončenými partiemi po aktualizaci. U hry rozehrané ve starší verzi nebude uveden úplný čas, protože jej tehdy aplikace neměřila.

Verzi 1.5.0 lze nainstalovat přímo přes oficiální 1.4.1. Zachová původní úspěchy a doplní [nové medaile](ACHIEVEMENTS.md) podle dostupných výsledků. Načte i pozice z původních režimů, jejich 18 rekordů a historii verze 1.2.2. Nové režimy mají vlastní rekordy.

## Přenos rekordů na jiný telefon

1. Na původním telefonu otevři **Nabídka → Záloha a obnova → Uložit zálohu**. Vyber umístění a ulož soubor.
2. Na druhém telefonu se stejnou verzí vyber **Nabídka → Záloha a obnova → Obnovit ze souboru**.
3. Vyber zálohu a zkontroluj počet neprázdných rekordů. Obnova po potvrzení nahradí všech 54 rekordů i nastavení. Nejdřív si můžeš uložit místní kopii.
4. Historie, úspěchy, statistiky ani rozehraná partie se nepřenášejí. Poškozenou nebo neúplnou zálohu hra odmítne.

Hadrobyte a původní Snake Retro jsou samostatné aplikace a mohou být nainstalované současně. Rekordy a rozehraná hra zůstávají v původní aplikaci; automatický přenos do Hadrobyte není k dispozici.

## Řešení potíží

| Situace | Řešení |
| --- | --- |
| APK nejde nainstalovat | Ověř Android 11+, dokončené stažení a použití podepsaného APK z Releases. |
| Android hlásí jiný podpis | Vývojové a oficiální sestavení mohou mít odlišný podpis. Použij aktualizaci ze stejného zdroje jako stávající instalaci. |
| Soubor obsahuje v názvu `unsigned` | Jde o vývojový výstup. Pro hraní stáhni podepsané APK z Releases. |
| Není slyšet zvuk | Klepni na ikonu reproduktoru a zapni zvuk ve hře a zkontroluj herní hlasitost, hlasitost médií telefonu a aktivní audio výstup. |
| Had po návratu stojí | Hra se při přerušení pozastaví. Klepni na hrací plochu nebo na **▶** a rovnou zatoč. Odpočet se zobrazí jen u nové hry. |
| Zatáčky mají jiné tempo | V Nastavení zvol **Rychlou odezvu**, nebo ji vypni pro klasické pravidelné kroky. |
| Krátké tahy se hůře rozpoznávají | V Nastavení zvyš citlivost tahu a vyzkoušej náhled ovládání. |
| Vibrace nejsou cítit | Zkontroluj hmatovou odezvu ve hře a systémové nastavení vibrací. |

Při hlášení chyby v GitHub Issues uveď verzi hry, model telefonu, verzi Androidu a postup, kterým lze problém zopakovat.

[Ovládání a funkce](../README.md) · [Soukromí](../PRIVACY.md) · [Výsledky testů](VERIFICATION.md)
