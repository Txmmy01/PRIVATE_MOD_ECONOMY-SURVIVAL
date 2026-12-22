# Survival Economy – Installations- und Bedienungsanleitung

## Status

Diese Anleitung beschreibt den aktuellen Stand der Mod. Ein erfolgreicher Build und ein Test auf einem echten Minecraft-Server sind Voraussetzung, bevor die Mod als einsatzbereit gilt. Den letzten Build-Status findest du unter [GitHub Actions](https://github.com/Txmmy01/PRIVATE_MOD_ECONOMY-SURVIVAL/actions).

## Voraussetzungen

- Minecraft Java Edition **26.4.1**
- Fabric Loader **0.20.1**
- Fabric API **0.170.0+26.4.1**
- Java **25** auf dem Server und beim lokalen Build

Die Mod ist eine serverseitige Fabric-Mod. Installiere sie auf dem Server; Spieler benötigen sie für die serverseitigen Befehle und Menüs nicht zwingend clientseitig.

## Mod bauen und installieren

1. Repository herunterladen oder klonen.
2. Sicherstellen, dass Java 25 aktiv ist.
3. Im Repository ausführen:

   ```bash
   ./gradlew clean check build
   ```

   Unter Windows:

   ```powershell
   .\gradlew.bat clean check build
   ```

4. Die fertige Mod-JAR liegt nach erfolgreichem Build in `build/libs/`. Die Datei mit dem normalen Mod-JAR-Namen (nicht `-sources.jar`) in den Serverordner `mods/` kopieren.
5. Minecraft-Server mit Fabric starten.

Bei einem GitHub-Actions-Build liegt das JAR außerdem im Build-Artefakt des jeweiligen erfolgreichen Workflows.

## Erststart und Konfiguration

Beim ersten Start legt die Mod den Ordner `config/survival-economy/` an und kopiert diese Standarddateien hinein:

- `config.yml` – Währung und aktivierte Befehle
- `shop.yml` – Shop-Kategorien, Items und Kaufpreise
- `sell.yml` – Items und Verkaufspreise
- `messages.yml` – Nachrichten

Bearbeite die Dateien auf dem Server. Danach als Operator `/shop reload` ausführen. Die Mod liest die YAML-Dateien neu ein.

### Währung und Befehle – config.yml

Beispiel:

```yaml
economy:
  currency:
    name: Coins
    symbol: "⛃"
  commands:
    shop: true
    sell: true
    balance: true
    pay: true
    admin: true
```

Die Währung ist virtuell; es gibt kein physisches Coin-Item.

### Shop – shop.yml

Kategorien liegen unter `categories`. Der Schlüssel eines Items ist seine Minecraft-Identifier-ID. `icon` ist das Kategorie-Icon, `slot` der Inventarplatz (0–26), `price` der Kaufpreis.

```yaml
shop:
  title: "Shop"
  rows: 3
categories:
  food:
    name: "Essen"
    icon: minecraft:cooked_beef
    slot: 10
    items:
      minecraft:cooked_beef:
        price: 5
        slot: 11
      minecraft:golden_carrot:
        price: 12
        slot: 12
```

Der Spieler öffnet den Shop mit `/shop`, wählt eine Kategorie und klickt auf ein Item. Der Preis wird vom Kontostand abgezogen und das Item ins Inventar gelegt. Ist das Inventar voll, wird der Betrag zurückerstattet. Der Shop ist nur zum Kaufen da; Verkaufen läuft separat über `/sell`.

### Verkaufen – sell.yml

```yaml
sell:
  enabled: true
  scope: inventory
  items:
    minecraft:oak_log:
      price: 2
      enabled: true
    minecraft:iron_ingot:
      price: 5
      enabled: true
```

`/sell` verkauft alle aktivierten und konfigurierten Items, die im Spielerinventar gefunden werden. Der Gesamtbetrag wird dem Konto gutgeschrieben. Nicht konfigurierte oder deaktivierte Items bleiben erhalten.

### Nachrichten – messages.yml

Nachrichten werden unter `messages` gepflegt. Unterstützt werden derzeit unter anderem `sell_success`, `sell_empty` und `not_enough_funds`. Platzhalter für den Verkauf sind `{amount}`, `{total}` und `{currency}`. Farbcodes mit `&` werden in Minecraft-Farbcodes umgewandelt.

## Befehle

| Befehl | Beschreibung | Rechte |
| --- | --- | --- |
| `/balance` | Eigenen Kontostand anzeigen | Spieler |
| `/pay <spieler> <betrag>` | Coins an einen online Spieler überweisen | Spieler |
| `/shop` | Kauf-Shop öffnen | Spieler |
| `/shop reload` | Konfigurationen neu laden | Operator |
| `/sell` | Konfigurierte Inventaritems verkaufen | Spieler |
| `/eco give <spieler> <betrag>` | Coins vergeben | Operator |
| `/eco take <spieler> <betrag>` | Coins abziehen | Operator |
| `/eco set <spieler> <betrag>` | Kontostand setzen | Operator |

Admin-Befehle verwenden die Minecraft-Berechtigungsstufe für Operatoren (Level 2).

## Shop-Truhe

Die Truhen-Verknüpfung ist im Code vorbereitet, aber standardmäßig nicht aktiviert. Ergänze in `shop.yml` unter dem vorhandenen `shop:`-Abschnitt:

```yaml
shop:
  title: "Shop"
  rows: 3
  chest:
    enabled: true
    world: minecraft:overworld
    x: 100
    y: 64
    z: 100
```

Koordinaten durch die Position einer normalen oder Redstone-Truhe ersetzen. Die Welt-ID muss stimmen. Anschließend `/shop reload` ausführen. Beim Rechtsklick auf genau diese Truhe öffnet sich das Shop-Menü.

## Speicherung

Kontostände werden pro Spieler-UUID in der Welt unter `data/survival-economy/balances.json` gespeichert. Die Daten werden beim Start geladen und bei Änderungen sowie beim Stoppen gespeichert. Vor Mod-Updates oder Änderungen am Server immer ein Welt-Backup anlegen.

## Bekannte Einschränkungen des aktuellen Stands

- Der Shop ist derzeit fest auf ein 3-Reihen-Inventar ausgelegt; `rows` ist noch kein frei wirksamer Layout-Regler.
- `/sell` verkauft das gesamte Inventar nach der konfigurierten Itemliste. Der YAML-Wert `scope` schaltet aktuell keine weiteren Verkaufsmodi um.
- Es gibt noch keine Bestätigungsseite vor einem Verkauf und keine Mengen-Auswahl beim Einkauf.
- Die Mod wurde noch nicht durch einen erfolgreichen CI-Build und einen Test auf einem laufenden dedizierten Server bestätigt. Ein erfolgreicher Compile allein würde außerdem noch keinen vollständigen Gameplay-Test ersetzen.

## Was als Nächstes erledigt werden muss

1. **Build grün bekommen:** GitHub Actions nach der Gradle-Konfigurationsänderung erneut ausführen und alle Compilerfehler beheben.
2. **Server-Test:** Mod mit exakt Minecraft 26.4.1, Fabric Loader 0.20.1 und Fabric API 0.170.0+26.4.1 starten.
3. **Befehle testen:** Kontostand, Überweisung, Admin give/take/set, Verkauf und Reload mit zwei Spielern und Operator-Rechten prüfen.
4. **Shop testen:** Kategorien öffnen, Items kaufen, zu wenig Guthaben, volles Inventar und ungültige Item-IDs prüfen.
5. **Speicherung testen:** Server nach Kontostandsänderungen sauber stoppen und neu starten; Guthaben muss erhalten bleiben.
6. **Truhen-Shop testen:** Konfigurierte Koordinaten und Welt prüfen; andere Truhen dürfen das Menü nicht öffnen.
7. **Feinschliff:** Erst nach den Tests Layout-Konfiguration, Verkaufsmodus, Kaufmengen und zusätzliche Schutzprüfungen erweitern.

