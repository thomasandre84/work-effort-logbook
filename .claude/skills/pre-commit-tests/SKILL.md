---
name: pre-commit-tests
description: Prüft vor einem Commit, ob für die geänderten Dateien sinnvolle Unit Tests im Backend (Quarkus/JUnit) oder Frontend (Angular/Jasmine) fehlen, ergänzt sie und lässt die Tests laufen. Verwenden vor jedem git commit in diesem Projekt, oder wenn der Nutzer nach fehlenden Tests, Testabdeckung oder "Tests ergänzen" fragt.
---

# Unit Tests vor dem Commit prüfen und ergänzen

Ziel: Jede Änderung, die Logik enthält, ist durch Tests abgesichert, bevor sie committet wird.
Keine Tests um der Abdeckung willen – nur Tests, die echtes Verhalten prüfen und bei einer Regression fehlschlagen würden.

## 1. Änderungen ermitteln

```bash
git diff --cached --name-status      # gestaged
git diff --name-status               # nicht gestaged
git ls-files --others --exclude-standard
```

Ist etwas gestaged, nur die gestagten Änderungen betrachten, sonst alle Änderungen im Arbeitsbaum.
Danach die konkreten Diffs lesen (`git diff --cached -- <datei>`), nicht nur die Dateinamen.

Aufteilen in:
- **Backend:** `src/main/java/**/*.java`
- **Frontend:** `src/main/webui/src/**/*.ts` und `*.html` (ohne `*.spec.ts`)

Nur Tests, Doku oder Konfiguration geändert → kurz melden, dass keine Tests nötig sind, und aufhören.

## 2. Entscheiden, ob Tests sinnvoll sind

**Tests ergänzen**, wenn die Änderung enthält:
- Verzweigungen, Berechnungen, Defaults (z. B. Status-Default, Dauerberechnung, Summen)
- Mapping Entity → DTO bzw. Backend-DTO ↔ Frontend-Model
- Validierung, Fehlerfälle (unbekannte ID, null-Werte, ungültige Zeiträume)
- neue oder geänderte REST-Endpunkte (Statuscode, Body)
- Service-Methoden im Frontend (URL, HTTP-Methode, Signal-Update)
- Komponenten-Logik (Events/`output()`, Dialog-Ergebnis, Formatierung)

**Keine Tests** für: reine Getter/Setter, Records ohne Logik, reine Template-/Style-Änderungen, Imports, Logging, Konfiguration.

Vorher die vorhandenen Tests zur betroffenen Klasse lesen, damit nichts doppelt getestet wird und der Stil passt.

## 3. Backend-Tests (Quarkus, JUnit 5)

Testdateien spiegeln das Paket unter `src/test/java/com/github/thomasandre84/...`, Name `<Klasse>Test.java`.

Passende Testart wählen:
- **Domain-Logik** (`domain/*`, z. B. `WorkTime.getWorkTime()`, `isStartTimeBeforeEndTime()`): reiner JUnit-Test ohne `@QuarkusTest` – schnell.
- **Service-Logik** (`WorkService`): `@QuarkusTest` mit gemockten Repositories über `@InjectMock`. Benötigt `io.quarkus:quarkus-junit5-mockito` (Scope `test`). Fehlt die Dependency in der `pom.xml`, sie ergänzen und das im Bericht erwähnen.
- **REST-Endpunkte** (`api/*`): `@QuarkusTest` + RestAssured wie in `WorkResourceTest`. Neue Tests sollen **unabhängig** sein: eigene Testdaten mit eindeutigen Namen (z. B. `"test-" + UUID.randomUUID()`) anlegen, nicht auf `@Order` oder Daten anderer Tests verlassen.

Regeln:
- Ein Verhalten pro Testmethode, sprechender Name (`createWork_withoutStatus_defaultsToInProgress`).
- Erwartete Werte konkret prüfen (Statuscode **und** relevante Felder), nicht nur `notNullValue()`.
- Zeitabhängiges mit festen `Instant`s testen, nicht mit `Instant.now()`.

Ausführen:
```bash
./mvnw test                               # alle
./mvnw test -Dtest=WorkTimeTest           # einzelne Klasse
```
Immer `./mvnw` verwenden (Maven 4 funktioniert nicht mit dem Quarkus-Plugin). Die Tests brauchen kein Docker.
Endpunkte sind `@Authenticated`: in Tests `@TestSecurity(user = ...)` nutzen und den User vorher per `UserService.createUserIfMissing` anlegen, oder echten Login über `AuthTestSupport.login(...)`. Bei neuen Endpunkten immer auch prüfen: 401 ohne Login und 404 für Daten anderer Benutzer.

## 4. Frontend-Tests (Angular 19, Jasmine/Karma)

Spec-Datei liegt neben der Datei: `<name>.spec.ts`.

- **Services** (`work.service.ts`, `work-time.service.ts`): `provideHttpClient()` + `provideHttpClientTesting()`, mit `HttpTestingController` URL, Methode und Body prüfen und danach den Signal-Inhalt (`loadedWorks()` …). Am Ende `httpMock.verify()`.
- **Komponenten mit `input.required()`**: `fixture.componentRef.setInput('work', {...})` vor `detectChanges()`.
- **`output()`**: subscriben und prüfen, dass beim Klick/Methodenaufruf das richtige Objekt emittiert wird.
- **Dialoge**: `MAT_DIALOG_DATA` und `MatDialogRef` (Spy mit `close`) als Provider bereitstellen.
- **`AppComponent`**: braucht `provideHttpClient()`/`provideHttpClientTesting()` und `provideNoopAnimations()`.
- Bestehende `should create`-Specs, die wegen fehlender Provider kaputt sind, beim Anfassen reparieren.

Ausführen:
```bash
cd src/main/webui
CHROME_BIN=/usr/bin/chromium-browser npx ng test --watch=false --browsers=ChromeHeadless
```
Ist kein Chrome verfügbar, das im Bericht sagen statt den Lauf zu überspringen und Erfolg zu melden.

## 5. Ergebnis behandeln

- **Alle Tests grün:** neue und geänderte Testdateien (und ggf. `pom.xml`) mit `git add` zum Commit hinzufügen.
- **Ein neuer Test deckt einen echten Fehler im Produktivcode auf:** Test **nicht** an das falsche Verhalten anpassen und Produktivcode **nicht** ungefragt ändern. Dem Nutzer den Fehler mit Test-Output zeigen und fragen, ob er behoben oder der Test vorerst mit `@Disabled("Grund")` / `xit(...)` markiert werden soll.
- **Bestehende Tests schlagen fehl:** melden, nicht committen, bis der Nutzer entscheidet.

## 6. Bericht

Kurz zusammenfassen:
- welche geänderten Dateien geprüft wurden
- welche Tests ergänzt wurden (Datei + was geprüft wird) bzw. warum keine nötig waren
- Testergebnis Backend/Frontend (Anzahl, grün/rot, ggf. nicht ausgeführt und warum)

Erst danach den eigentlichen Commit ausführen – und nur, wenn der Nutzer einen Commit angefordert hat.
