[Home](Home.md) › MCA-Add-on

# MCA-Add-on (Eddies Civ Mod × MCA Reborn)

Ein eigenes Add-on, das [MCA Reborn](https://modrinth.com/mod/minecraft-comes-alive-reborn) (Minecraft Comes Alive) und Eddies Civ Mod verbindet. Ohne das Add-on laufen beide Mods nebeneinander, kennen sich aber nur halb: MCA-Dorfbewohner sind zwar Villager und damit schon Bürger, doch Name, Geschlecht, Ehen und Geburten stimmen nicht überein.

## Installation
- Datei `eddies-civ-mca-addon-<Version>.jar` zusätzlich in `mods/` des **Servers** legen (Clients brauchen sie nicht).
- Voraussetzungen: Eddies Civ Mod, MCA Reborn ab 8.2.0 für Minecraft 26.3, Fabric API, Java 25. Fehlt eine davon, startet Fabric mit klarer Fehlermeldung.

## Was das Add-on abgleicht
| Bereich | Verhalten |
|---|---|
| Name und Geschlecht | Ein MCA-Villager behält seinen MCA-Namen und sein MCA-Geschlecht – auch in Ausweisen, Zeitungen, Gerichtsakten, Menüs. Umbenennungen in MCA werden alle 10 s übernommen. |
| Ehen | MCA gewinnt: Heiratet oder trennt MCA zwei Erwachsene, folgt die Zivilisation. Verheiratet die Zivilisation zwei MCA-Villager (Partnersuche), heiratet MCA nach. Ehen mit Spielern bleiben bei MCA. |
| Geburten | Kinder, die die Zivilisation zur Welt bringt und deren Elternteil ein MCA-Villager ist, erscheinen als MCA-Baby mit gemischten Genen der Eltern. Bei Vanilla-Eltern bleibt alles wie bisher. |
| Tod | Stirbt ein MCA-Villager, endet seine Ehe in der Zivilisation (Witwenstand) – das erledigt der Kern. |

Nicht abgeglichen: Skins nach Beruf (MCA zeichnet eigene Modelle, Berufs-Kleidung des Kerns greift dort nicht), Stimmung, Geschenke, Verlobung.

## Grenzen
- Die Liste „war in MCA verheiratet" liegt nur im Speicher. Wurde eine MCA-Ehe geschieden, während der Server aus war, lebt sie nach dem Start in MCA wieder auf, statt in der Zivilisation zu enden.
- Namen aus MCA werden nicht in schon ausgestellten Ausweisen nachgetragen; neue Ausweise nutzen den MCA-Namen.

## Für Entwickler
- Modul `civ-mca-addon`, Pakete `de.etiennebader.civ.mca`: `McaAddon` (Einstieg, 10-s-Takt), `McaIdentity`, `McaMarriages`, `McaBirths`.
- Haken im Kern (Paket `api`): `CivApi.overrideVillagerIdentity/forgetVillagerIdentity` (Name/Geschlecht je UUID), `CivApi.registerBirthSpawner` und `CivApi.server()`.
- MCA ist nur `compileOnly` (Modrinth-Maven, Version `mca_version` in `gradle.properties`); beim Wechsel der Minecraft-Version muss sie mitwandern.
- Bauen: `./gradlew :civ-mca-addon:build` → `civ-mca-addon/build/libs/`.
