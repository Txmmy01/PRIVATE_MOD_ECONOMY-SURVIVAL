# Survival Economy

Fabric-Economy-Mod für Minecraft 26.4.1 mit virtuellen Coins.

## Funktionen

- Dauerhafte Kontostände pro Spieler in der Weltdatei `data/survival-economy/balances.json`
- YAML-Konfigurationen für Economy, Shop, Verkauf und Nachrichten
- Kauf-Shop als 3-Reihen-Inventar mit konfigurierbaren Items und Preisen
- Ein Shop-Aufruf über `/shop` und optional über eine festgelegte Truhe
- Getrennter Verkauf über `/sell`
- Spielerüberweisungen und Admin-Werkzeuge

## Befehle

| Befehl | Funktion |
| --- | --- |
| `/balance` | Eigenen Kontostand anzeigen |
| `/pay <spieler> <betrag>` | Coins überweisen |
| `/shop` | Shop-Inventar öffnen |
| `/sell` | Alle konfigurierten Items im Inventar verkaufen |
| `/shop reload` | YAML-Konfiguration neu laden |
| `/eco give <spieler> <betrag>` | Coins vergeben (Berechtigungsstufe 2) |
| `/eco take <spieler> <betrag>` | Coins abziehen (Berechtigungsstufe 2) |
| `/eco set <spieler> <betrag>` | Kontostand setzen (Berechtigungsstufe 2) |

## Konfiguration

Beim ersten Serverstart werden diese Dateien nach `config/survival-economy/` kopiert:

- `config.yml`: Währung und aktivierbare Befehle
- `shop.yml`: Shop-Titel, Kategorien, Item-IDs, Preise und Inventarplätze
- `sell.yml`: Verkaufspreise und aktivierbare Items
- `messages.yml`: Nachrichten

Für die Truhen-Verknüpfung in `shop.yml` unter `shop.chest` `enabled: true` setzen und Welt sowie `x`, `y`, `z` der Truhe eintragen. Der Block muss eine normale oder eine Trapped Chest sein. Nach Änderungen `/shop reload` ausführen.

Kontostände werden in der jeweiligen Welt gespeichert und beim Serverstart geladen.

## Entwicklung

- Minecraft: 26.4.1
- Fabric Loader: 0.20.1
- Fabric API: 0.170.0+26.4.1
- Java: 25

Build:

```sh
./gradlew clean check build
```

Das Mod-JAR liegt anschließend in `build/libs/`.
