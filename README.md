# kacka

**kacka** ist eine kleine Android-App, mit der du Freunde per einem einzigen Tipp über Alltagssituationen inklusive aktuellem Google-Maps-Standortlink per SMS informieren kannst – komplett lokal, ohne Anmeldung und ohne Cloud.

👉 **Neueste APK herunterladen:** [GitHub Releases](https://github.com/raphuchur/kacka/releases/latest)

---

## Funktionen

Zum Start bringt die App drei fertige Situationen mit:

- **🐕 Mein Hund hat Häufchen gemacht.** – Sendet deinen aktuellen Standort als Google-Maps-Link per SMS an eine vorher festgelegte Kontaktperson.
- **💩 Ich habe Häufchen gemacht.** – Sendet deinen aktuellen Standort als Google-Maps-Link per SMS an eine vorher festgelegte Kontaktperson.
- **🍺 Beer Me!** – Sendet deinen aktuellen Standort samt Bier-Einladung per SMS an deine definierte Freundesgruppe (z. B. *Bier-Crew*).

Zusätzlich kannst du:
- **Eigene Situationen erstellen & bearbeiten** (Titel, Nachrichtentext mit `{standort}`-Platzhalter, Emoji, Akzentfarbe, GPS an/aus, Einzelperson oder Gruppe).
- **Freundesgruppen verwalten** und Kontakte bequem über den Android-Kontakt-Picker oder manuell hinzufügen.
- **Im Sende-Verlauf nachsehen**, wann welche SMS mit welchem Standortlink ausgelöst wurde.
- **Schlankes Auto-Update:** Prüft maximal einmal täglich beim App-Start sowie jederzeit manuell über das Update-Symbol im Header auf neue GitHub Releases, lädt die neue APK direkt in der App herunter und löscht alte/ungenutzte APK-Dateien automatisch aus dem App-Cache.

---

## Anleitung

### 1. Installation
1. Öffne die [Releases-Seite](https://github.com/raphuchur/kacka/releases) auf deinem Android-Smartphone.
2. Lade die aktuelle Datei `kacka-v*.apk` unter **Assets** herunter.
3. Tippe auf die heruntergeladene APK-Datei. Falls Android fragt, erlaube einmalig das Installieren aus dieser Quelle (z. B. Browser/Dateimanager).

### 2. Einrichtung (dauert unter 1 Minute)
1. Öffne **kacka**.
2. Tippe bei **„Mein Hund hat Häufchen gemacht.“** oder **„Ich habe Häufchen gemacht.“** auf das Stift-Symbol (oder direkt auf die Karte) und wähle über **„Aus Kontakten wählen“** (oder manuell) deine gewünschte Person.
3. Wechsle unten auf den Tab **„Gruppen“**, öffne die **Bier-Crew** und füge deine Freunde hinzu.

### 3. Benutzen
- Ein Tipp auf eine Kachel ermittelt deinen aktuellen GPS-Standort, baut den Google-Maps-Link (`https://maps.google.com/?q=…`) in die Nachricht ein und versendet die SMS direkt im Hintergrund.
- Beim ersten Auslösen fragt Android nach der **Standort-** und **SMS-Berechtigung**.
- Falls du die direkte SMS-Berechtigung nicht erteilen möchtest, bietet die App automatisch an, deine Standard-SMS-App vorbefüllt zu öffnen.
- Über **„+ Neue Situation“** kannst du jederzeit weitere Kacheln anlegen.
- Über das **Update-Symbol** rechts oben kannst du jederzeit prüfen, ob auf GitHub eine neue Version bereitliegt.

---

## Hinweis: Privates Spaßprojekt & KI

Diese App ist ein **reines privates Spaßprojekt** ohne kommerzielle Absicht und wurde **mithilfe von KI erstellt**.

- Die Nutzung erfolgt auf eigene Verantwortung – es gibt keine Garantie auf Fehlerfreiheit oder dauerhafte Wartung.
- Beim Versand regulärer SMS können je nach deinem Mobilfunkvertrag Kosten entstehen (Standard-SMS-Tarif / Flatrate deines Anbieters).

---

## Datenschutz (kurz & knapp)

- **100 % lokal:** Alle deine Situationen, Kontakte, Gruppen und der Sende-Verlauf bleiben ausschließlich lokal auf deinem Gerät (SQLite/Room-Datenbank).
- **Keine eigenen Server, kein Tracking:** Es gibt kein Benutzerkonto, keine Cloud-Synchronisierung, keine Analyse-Tracker und keine Werbung. Lediglich für die optionale Update-Prüfung ruft die App einmal täglich (oder auf deinen Tipp) die öffentliche GitHub-Releases-API dieses Repositories auf.
- **Berechtigungen nur bei Bedarf:**
  - **Standort (GPS):** Wird nur in dem Moment abgefragt, in dem du eine Situation mit Standort auslöst, um den Google-Maps-Link in deine SMS einzufügen.
  - **SMS senden:** Wird nur genutzt, um deine ausgelöste Nachricht an die von dir festgelegten Empfänger zu schicken.
  - **Kontakte:** Die App fordert keinen Vollzugriff auf dein Adressbuch an – sie nutzt den Android-Kontakt-Picker, sodass immer nur der eine von dir ausgewählte Kontakt übergeben wird.
  - **Internet & App-Updates:** Nur zum Prüfen und Herunterladen neuer Releases von GitHub (`raphuchur/kacka`); temporäre APK-Dateien werden automatisch wieder aus dem App-Cache gelöscht.

---

## Automatische Builds & Versionierung

Das Repository (`https://github.com/raphuchur/kacka`) enthält einen GitHub-Actions-Workflow (`.github/workflows/android-release.yml`):

- **Trigger:** Jeder Push auf `main`/`master` (außer reine README-Änderungen), jeder Git-Tag (`v*`) oder ein manueller Start über *Actions → Run workflow*.
- **Versionierung:**
  - `version.properties` steuert `VERSION_MAJOR` und `VERSION_MINOR` (aktuell `1.0`).
  - Bei jedem Push entsteht automatisch `1.0.<GitHub-Run-Number>` als `versionName` (und `<GitHub-Run-Number>` als `versionCode`).
  - Bei einem Git-Tag wie `v1.2.0` wird exakt `1.2.0` verwendet.
- **Automatisches GitHub Release:** Die signierte Release-APK (`kacka-v*.apk`) wird automatisch mit `apksigner` verifiziert und samt SHA-256-Zertifikats-Fingerprint auf der [Releases-Seite](https://github.com/raphuchur/kacka/releases) veröffentlicht.
- **Update-fähige Release-Signierung (strikt):** Der Workflow nutzt verpflichtend diese GitHub Repository Secrets (bei fehlenden/falschen Secrets bricht der Build bewusst ab, damit keine inkompatible Debug-APK erscheint):
  - `ANDROID_KEYSTORE_BASE64` (Base64-codierte Keystore-Datei)
  - `ANDROID_KEYSTORE_PASSWORD` (Keystore-Passwort)
  - `ANDROID_KEY_ALIAS` (Key-Alias – falls leer, wird der Alias automatisch erkannt)
  - `ANDROID_KEY_PASSWORD` (Schlüssel-Passwort)
- **Hinweis für Updates:** Alle Release-APKs tragen dauerhaft dieselbe Signatur und eine steigende `versionCode`-Nummer, sodass neue Versionen direkt drüberinstalliert werden können. Falls vorher noch eine ältere Debug-Testversion installiert war, muss diese einmalig deinstalliert werden.
