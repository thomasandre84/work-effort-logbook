# CLAUDE.md

## Projekt

**Work Effort Logbook** – Arbeitszeiterfassung zu Projekten.
Projekte heißen im Code **Work** (Name + Status), gebuchte Zeiträume heißen **WorkTime** (Start/Ende, Dauer in Minuten).
Ein Work hat beliebig viele WorkTimes. Eine WorkTime ohne `endTime` gilt als laufend (Dauer wird bis „jetzt“ berechnet).

- **Backend:** Quarkus 3.20, Java 21, Hibernate ORM Panache, H2, Quarkus REST + Jackson, Hibernate Validator, SmallRye OpenAPI/Health, Micrometer (Prometheus)
- **Frontend:** Angular 19 (Standalone Components, Signals, Angular Material) unter `src/main/webui`, eingebunden über **Quarkus Quinoa** (wird beim Maven-Build mitgebaut und von Quarkus ausgeliefert)

## Befehle

```bash
mvn quarkus:dev          # Backend (Port 8085) + Angular-Dev-Server (Port 4200) via Quinoa
mvn test                 # Backend-Tests (RestAssured, H2)
mvn verify               # wie CI
mvn package -Dnative     # Native Build

cd src/main/webui
npm start                   # nur Frontend (ng serve, Port 4200)
npm test                    # Karma/Jasmine
npm run build
```

Hinweis: `quarkus-observability-devservices` startet in Dev/Test einen LGTM-Container – Docker muss laufen.

## Backend-Struktur (`src/main/java/com/github/thomasandre84`)

| Paket | Inhalt |
|---|---|
| `api` | JAX-RS-Resources: `WorkResource` (`/works`), `WorkTimeResource` (`/worktimes`) |
| `service` | `WorkService` – gesamte Geschäftslogik, Mapping Entity → DTO, Transaktionen (`@Transactional`) |
| `repository` | Panache-Repositories (`PanacheRepositoryBase<…, UUID>`) |
| `domain` | JPA-Entities `Work`, `WorkTime`, Enum `WorkStatus` (IN_PROGRESS, PAUSED, FINISHED, CANCELED) |
| `dto` | Java Records: `WorkDto`, `UpdateWorkDto`, `WorkTimeDto`, `UpdateWorkTimeDto` |

### REST-API

| Methode | Pfad | Zweck |
|---|---|---|
| GET | `/works` | alle Works |
| GET | `/works/{id}` | ein Work |
| POST | `/works` | Work anlegen (Status default `IN_PROGRESS`) |
| PATCH | `/works/{id}` | Name/Status ändern |
| DELETE | `/works/{id}` | Work löschen |
| GET | `/works/status` | mögliche Status-Werte |
| GET | `/worktimes/work/{workId}` | WorkTimes eines Works |
| GET | `/worktimes/work/{workId}/summary` | Summe in Minuten |
| POST | `/worktimes` | WorkTime anlegen |
| PUT | `/worktimes/{id}` | WorkTime ändern |
| DELETE | `/worktimes/{id}` | WorkTime löschen |

OpenAPI/Swagger-UI im Dev-Modus unter `/q/swagger-ui`, Health unter `/q/health`, Metriken unter `/q/metrics`.

### Konventionen Backend
- Constructor Injection mit `@Inject`, Services `@ApplicationScoped`.
- Resources geben `Response` zurück und enthalten keine Logik – alles läuft über `WorkService`.
- DTOs sind Records; Entities verlassen nie den Service.
- IDs sind `UUID` (`GenerationType.UUID`), Zeitstempel `java.time.Instant` (UTC).

## Frontend-Struktur (`src/main/webui/src/app`)

- `app.component.*` – Hauptseite: Work-Liste, Anlegen von Works, Anzeige der WorkTimes des ausgewählten Works
- `work/`, `work-time/` – Darstellungskomponenten (`input()`/`output()`)
- `work-editor-dialog/`, `work-time-creation-dialog/` – Material-Dialoge
- `work.service.ts`, `work-time.service.ts` – HTTP-Zugriff, State als Signals (`loadedWorks`, `loadedWorkTimes`, …)
- `*.model.ts` – TypeScript-Interfaces, müssen zu den Backend-DTOs passen
- `environments/` – `apiUrl`: Dev `http://localhost:8085`, Prod `''` (gleicher Origin über Quinoa)

### Konventionen Frontend
- Nur Standalone Components, neue Control-Flow-Syntax (`@if`, `@for`), Signals statt BehaviorSubjects.
- UI mit Angular Material.

## Konfiguration

- `src/main/resources/application.properties`: H2 in-memory, `drop-and-create` (Daten gehen bei Neustart verloren), CORS im Dev-Modus offen, Quinoa-Einstellungen (Node 22, Build-Dir `dist/browser`).
- `src/test/resources/application.properties`: H2 über `H2DatabaseTestResource`, Test-Port 8086.

## Tests

- Backend: `src/test/java/.../api/*ResourceTest.java` – `@QuarkusTest` + RestAssured, Reihenfolge über `@Order`, Zustand in statischen Feldern.
- Frontend: `*.spec.ts` (Karma/Jasmine).

## CI

`.github/workflows/maven.yml`: GitHub Actions, JDK 21 (Temurin), `mvn verify` bei Push und PR.

## Workflow

Vor jedem Commit den Skill `pre-commit-tests` (`.claude/skills/pre-commit-tests/SKILL.md`) ausführen: er prüft, ob für die Änderungen Unit Tests fehlen, ergänzt sie und führt die Tests aus.
