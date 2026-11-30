[Home](Home.md) › Architektur

# Architektur

Das Projekt ist ein Gradle-Multi-Modul-Build (`settings.gradle`), nach klassischer Schichtenarchitektur getrennt, damit sich die Spiellogik ohne Minecraft testen lässt:

| Modul | Inhalt |
|---|---|
| `civ-domain` | Fachlogik ohne Abhängigkeiten (Entitäten, Value Objects, reine Regeln – z. B. `Parliament`, `LawRecognizer`, `VotingMethod`) |
| `civ-application` | Use Cases und Persistenzschnittstellen (z. B. `ParliamentSession`, `ProposeMotion`, `TallyProposals`, `CivApplication`) |
| `civ-persistence` | SQLite-Anbindung, Schema-Migrationen (`db/migration/V###__*.sql`) |
| `civ-server` | Server-Ablauf, Befehle (`CivCommands`) und Menülogik, ohne Minecraft-Abhängigkeit – darum per Hand/Unit-Test gut prüfbar |
| `civ-fabric` | dünner Adapter zu Minecraft und Fabric (Blöcke, Items, Mixins, Client-Screens, Brigadier-Befehlsbaum inkl. `EnglishCommands`) |
| `civ-mca-addon` | eigenständige Zusatz-Mod (eigene `fabric.mod.json`) für MCA Reborn; hängt per Third-Party-API am Kern, siehe [MCA-Add-on](Admin-MCA-Addon.md) |
| `civ-sim` | deterministische Simulation (für Balancing/Property-Tests über mehrere Spieltage) |

## Konventionen
- Sprache im Code und in Commit-Messages: überwiegend Deutsch (Projekt richtet sich an eine deutschsprachige Community), Paketnamen englisch (`de.etiennebader.civ.*`).
- Jeder deutsche Slash-Befehl bekommt über `EnglishCommands.WORDS` automatisch ein englisches Pendant – neue Befehlswörter sollten dort ergänzt werden, nicht durch eine zweite Implementierung.
- Persistenz-Änderungen laufen über eine neue, nummerierte Migration in `civ-persistence/src/main/resources/db/migration/`, nie über Änderungen an bestehenden Migrationen.
- Tests liegen modulweise unter `src/test/java`; `civ-domain` und `civ-application` sind reine JVM-Tests ohne Minecraft, `civ-sim` prüft über simulierte Spieltage.

## Build
```
./gradlew build          # alles bauen und testen
./gradlew :civ-domain:test
./gradlew :civ-fabric:runServer   # Testserver lokal starten
```

Siehe `README.md` für das Feature-Set aus Spielersicht und dieses Wiki für die ausführliche, nach Zielgruppe sortierte Dokumentation.

## Third-Party-Mod-API (#51)

Fremde Fabric-Mods können eigene Gesetze anmelden, die Gemeinden per Abstimmung oder Verordnung setzen
(`/civ recht setzen <modid.name> ja|nein`, Gesetzeseditor, Gesetzbuch), und an ihren Stellen abfragen, ob das
geltende Recht eine Handlung erlaubt. Beispiel Applied Energistics 2: „ME-Systeme sind verboten“.

**1. Entrypoint** in der `fabric.mod.json` der fremden Mod (Eddies Civ Mod als Abhängigkeit/Compile-Only):

```json
"entrypoints": { "eddies-civ-mod:api": [ "com.example.Ae2Compat" ] }
```

**2. Gesetz anmelden** (`onCivApi` läuft beim Start von Eddies Civ Mod, unabhängig von der Ladereihenfolge):

```java
public final class Ae2Compat implements CivModApi {
    public static CivLaw ME_SYSTEMS;
    public void onCivApi() {
        ME_SYSTEMS = CivApi.registerLaw("ae2", "me_systems_allowed", CivLaw.Scope.TERRITORY);
    }
}
```

**3. Abfragen** an der Stelle im Mod-Code:

```java
if (!Ae2Compat.ME_SYSTEMS.permitsOrNotify(player, level, pos, Component.translatable("ae2compat.forbidden"))) {
    return InteractionResult.FAIL;
}
```

**Scope** legt fest, wessen Recht gilt: `TERRITORY` = Gemeinde, auf deren Gebiet `pos` liegt (für alle dort);
`CITIZENSHIP` = Gemeinde des Spielers (überall). In der Wildnis bzw. ohne Gemeinde gilt kein Recht, die Handlung
ist erlaubt; Admins mit `/civ admin umgehen` ebenfalls.

**Regeln:** ID `modid.name` (a-z, 0-9, `_`), Standard ist „erlaubt“, sodass eine neu installierte Mod nichts
verbietet. Anmeldung nur vor dem Serverstart. Anzeigename: Sprachschlüssel `eddies-civ-mod.law.<id>` in der
Sprachdatei der fremden Mod. Wird die Mod entfernt, verwirft der Spielstand ihre Gesetze beim Laden statt
abzubrechen. Das Paket `de.etiennebader.civ.api` ist die stabile Oberfläche; alles andere ist intern.

### Als Abhängigkeit einbinden (JitPack)
Alle Module werden per `maven-publish` als Maven-Artefakte veröffentlicht; [JitPack](https://jitpack.io) baut sie aus einem Git-Tag (`jitpack.yml`, JDK 25). In der `build.gradle` einer Zusatz-Mod:

```groovy
repositories { maven { url 'https://jitpack.io' } }
dependencies {
    // Version = Git-Tag, z. B. 1.1.0
    compileOnly 'com.github.eddie-ljb.eddies-civ-mod:civ-fabric:1.1.0'
    // nur wenn die Mod domain-/server-Klassen direkt nutzt:
    compileOnly 'com.github.eddie-ljb.eddies-civ-mod:civ-domain:1.1.0'
    compileOnly 'com.github.eddie-ljb.eddies-civ-mod:civ-server:1.1.0'
}
```
Die POMs führen die Kern-Module nur als `runtime`, Minecraft, Loader und Fabric API deklariert die Zusatz-Mod selbst. Lokal geht auch `./gradlew publishToMavenLocal` und `mavenLocal()`. Die ersten Namen-/Geburts-Haken für Zusatz-Mods sind `CivApi.overrideVillagerIdentity`, `CivApi.forgetVillagerIdentity` und `CivApi.registerBirthSpawner`.

## Neu: Wegebau, Namen, Logos
- `civ-server/.../road/RoadService` verwaltet Wegebauten (`roads.tsv`); `civ-fabric/.../RoadSites` legt die Felder in die Welt. Das Bauamt aus Dorfbewohnern gründet Straßen in `construction/TownPlanning`.
- `civ-application/.../population/FoundingNames` erzeugt alle Namen von Dorfbewohner-Gründungen (rein, ohne Zahlen, je UUID fest).
- Bauabsperrung: Block `construction_barrier` (`content/BarrierBlock`, ein Zaun im Tag `minecraft:fences`); `ConstructionService.sites()` meldet die Baufelder, `ConstructionSites` stellt die Zäune auf und trägt das Gelände ab. `Blueprint.door()` liefert die Haustür für Ausrichtung und Höhe.
- Logos: `LogoMaps` bildet PNGs auf Kartenfarben ab, `LogoDisplays` zeigt Wappen als Item-Display über dem Gemeindehaus; Upload über `POST /api/image`, Liste über `GET /api/logos`.
- Religion: `ClergyRole` (Ämter mit Rechten) und Schrift-Texte liegen im `ReligionService`/`ReligionStore`, nicht im Domänen-Record.
- Befehlsvorschläge: `CivCommandTree.arg(...)` hängt je Argumentname passende Vorschläge mit Erklärung an.
- Menüs: `Canvas.fillRow` füllt nur noch freie Plätze; zuvor überschrieb der Rahmen Knöpfe, die vorher in dieselbe Zeile gesetzt wurden.

## Polizei und Militär (#84)
- `civ-domain/.../police`: `PoliceRegistry` (Dienstgrade, Anzeigen, Zellen, Haft, Handschellen, `CaseLink`), `Criminality`; reines Java, darf nur `shared` und `actor` nutzen (`PackageDependencyRulesTest`).
- `civ-server/.../police`: `PoliceService` (Befehle, Tagesablauf, Streife) und `PoliceStore` (`police.tsv`); implementiert `CaseListener` und wird vom `JusticeService` über Eröffnung, Haft, Berufung und Rechtskraft benachrichtigt.
- `civ-server/.../justice`: `CourtStaffing` (Verfassungsautomatik `court_staffing`) und `CourtCandidacies` (`court_candidacies.tsv`).
- `civ-domain/.../war`: `MilitaryRank` mit `level()` (Befehlskette), `WarRegistry.promote`; `WarService` führt das Schlachtenbuch (`LOG` in `war.tsv`) und leitet Kriegsberichte an die Zeitungen weiter.
- `civ-fabric`: Item `handcuffs` (`HandcuffItems`), Durchsetzung in `ProtectionListener`, Stillstand gefesselter Dorfbewohner in `VillagerCensus`.

## Neu: Villager-Skins nach Beruf
- `Occupation` (civ-domain, `population`) listet die Berufe samt Vorrang und festem Netzwerkcode; `civ-server/.../villager/VillagerOccupations` leitet den Beruf eines Dorfbewohners aus Ämtern, Parlament, Gericht, Garnison, Polizei, Bank, Firma, Zeitung und Anstellung ab (`CivServer.villagerOccupations()`).
- `civ-fabric/.../VillagerCensus` sendet die Berufe alle 10 s als `VillagerOccupationsPayload` (clientbound, nur an Spieler mit dem Mod). Der Client hält sie in `VillagerOccupationsClient`; `VillagerSkins` malt mit `look/OutfitPainter` die Kleidung auf die Vanilla-Textur. Einen neuen Beruf ergänzen: siehe `docs/villager-skins-nach-beruf.md`.
