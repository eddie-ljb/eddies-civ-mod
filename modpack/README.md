# Eddies Civ Welt – Modrinth-Modpack

`Eddies-Civ-Welt-1.1.0.mrpack` – Minecraft **26.3**, Fabric **0.19.5**, Eddies Civ Mod **1.1.0** (wird direkt vom GitHub-Release geladen) plus insgesamt 85 Mods (inkl. deinem) und 32 automatisch mitgezogene Bibliotheken bzw. Shader = 117 Dateien. Vollständige Liste: [MODLISTE.md](MODLISTE.md).

## Client
Modrinth App → *Add instance → Import from file* → `.mrpack` wählen. Java 25 wird von der App selbst besorgt. Shader (Complementary Reimagined) sind in Iris vorausgewählt.

## Server
Dieselbe Datei, z. B. mit [mrpack-install](https://github.com/nothub/mrpack-install):
```bash
mrpack-install Eddies-Civ-Welt-1.1.0.mrpack --server-file server.jar
```
Es werden nur Mods installiert, die serverseitig laufen (Client-Mods wie Sodium/Iris/REI-UI werden übersprungen). Java 25, mind. 8 GB RAM empfohlen. Die Mojang-EULA musst du selbst akzeptieren (`eula.txt`).

## Hinweise
- **OptiFine** gibt es für Fabric 26.3 nicht. Ersatz: Sodium + Iris + Sodium Extra + Entity Texture/Model Features + Continuity (Shader, Performance, Connected Textures).
- Nicht für 26.3 verfügbar (Stand heute): Create, Modern Industrialization, Applied Energistics 2, Botania, Hex Casting, Chipped, Handcrafted, Minecraft Transit Railway, Immersive Aircraft, Yung's Better Dungeons, Regions Unexplored. Ersatz: Tech Reborn, Wizards, Dungeons and Taverns, Terralith + Tectonic, Automobility + Minecart-Mods.
- Bewusst weggelassen (leicht ergänzbar in `tools/packlist.py`): Epic Knights, Mythic Upgrades, Daily Quests, Skills-Addons, CC: Tweaked, Copper Pipes, Spell-Addons u. a.
- **Nicht im Spiel getestet.** Geprüft wurde nur statisch: alle Mods für 26.3/Fabric, alle Pflicht-Abhängigkeiten enthalten, keine Fabric-`breaks`-Konflikte. Mögliche Reibung: *MCA Reborn* verändert Villager und kann mit den Villager-Bürgern/-Skins von Eddies Civ kollidieren; im Zweifel entfernen. Mehrere Mods sind Beta (u. a. MCA, Skills, Serene Seasons, Sodium).
- Neu bauen/aktualisieren: `modpack/tools/build.py` (Slugs in `packlist.py`; benötigt `civ.jar` im Arbeitsverzeichnis).
