# CLAUDE.md

## Projekt

**Work Effort Logbook** – Arbeitszeiterfassung zu Projekten.
Projekte heißen im Code **Work** (Name + Status), gebuchte Zeiträume heißen **WorkTime** (Start/Ende, Dauer in Minuten).
Ein Work hat beliebig viele WorkTimes. Eine WorkTime ohne `endTime` gilt als laufend (Dauer wird bis „jetzt“ berechnet).
Jedes Work gehört einem **User**. Nur angemeldete Benutzer sehen Daten, und zwar ausschließlich ihre eigenen.

- **Backend:** Quarkus 3.40, Java 25, Hibernate ORM Panache, H2, Quarkus REST + Jackson, Hibernate Validator, Security JPA (Form-Login), SmallRye OpenAPI/Health, Micrometer (Prometheus)
- **Frontend:** Angular 22 (TypeScript 6.0, Standalone Components, Signals, Angular Material) unter `src/main/webui`, eingebunden über **Quarkus Quinoa** (wird beim Maven-Build mitgebaut und von Quarkus ausgeliefert)

## Befehle

```bash
./mvnw quarkus:dev        # Backend (Port 8085) + Angular-Dev-Server (Port 4200) via Quinoa
./mvnw test              # Backend-Tests (RestAssured, H2)
./mvnw verify            # wie CI
./mvnw package -Dnative     # Native Build

cd src/main/webui
npm start                   # nur Frontend (ng serve, Port 4200)
npm test                    # Karma/Jasmine
npm run build
```

Immer den Maven Wrapper (`./mvnw`, Maven 3.10) nutzen – Maven 4 ist mit dem Quarkus-Plugin nicht kompatibel.
`quarkus-observability-devservices` startet im Dev-Modus einen LGTM-Container (Docker nötig). Ohne Docker: `./mvnw quarkus:dev -Dquarkus.observability.enabled=false`.
Im Dev-Modus wird der Benutzer `demo` / `demo` angelegt.

## Backend-Struktur (`src/main/java/com/github/thomasandre84`)

| Paket | Inhalt |
|---|---|
| `api` | JAX-RS-Resources: `WorkResource` (`/works`), `WorkTimeResource` (`/worktimes`), `AuthResource` (`/auth`) |
| `service` | `WorkService` – Geschäftslogik, Mapping Entity → DTO, Transaktionen; `CurrentUserService` (angemeldeter User), `UserService` (User anlegen, bcrypt), `UserBootstrap` (Start-User aus Config) |
| `repository` | Panache-Repositories (`PanacheRepositoryBase<…, UUID>`) |
| `domain` | JPA-Entities `User` (Tabelle `app_user`), `Work` (mit `owner`), `WorkTime`, Enum `WorkStatus` (IN_PROGRESS, PAUSED, FINISHED, CANCELED) |
| `dto` | Java Records: `WorkDto`, `UpdateWorkDto`, `WorkTimeDto`, `UpdateWorkTimeDto`, `UserDto` |

### REST-API

Alle Endpunkte außer dem Login erfordern eine Anmeldung (`@Authenticated`, sonst 401).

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
| POST | `/j_security_check` | Login (form-urlencoded: `j_username`, `j_password`) → 200 / 401 |
| GET | `/auth/me` | angemeldeter Benutzer |
| POST | `/auth/logout` | Logout (löscht Sitzungs-Cookie) |

OpenAPI/Swagger-UI im Dev-Modus unter `/q/swagger-ui`, Health unter `/q/health`, Metriken unter `/q/metrics`.

### Authentifizierung
- Quarkus Form-Authentifizierung ohne Redirects (Login-/Landing-/Error-Page leer) → passt zur SPA. Sitzung in verschlüsseltem HttpOnly-Cookie `quarkus-credential`.
- Benutzer liegen in der DB (`app_user`), Passwörter als bcrypt-Hash. Neue Benutzer: `UserService.createUserIfMissing(...)`, per Config (`logbook.bootstrap-user.username/password`) oder per SQL-Insert mit bcrypt-Hash.
- Besitz wird im Service geprüft (`findOwnWork`/`findOwnWorkTime`). Fremde und unbekannte IDs liefern beide 404.
- In Produktion `quarkus.http.auth.session.encryption-key` setzen, sonst sind Sitzungen nach jedem Neustart ungültig.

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
- `auth/` – `AuthService` (Login/Logout/Sitzung als Signals), `credentialsInterceptor` (sendet Cookie mit, setzt bei 401 auf abgemeldet)
- `login/` – Login-Formular; `AppComponent` zeigt es, solange niemand angemeldet ist
- `*.model.ts` – TypeScript-Interfaces, müssen zu den Backend-DTOs passen
- `environments/` – `apiUrl`: Dev `http://localhost:8085`, Prod `''` (gleicher Origin über Quinoa)

### Konventionen Frontend
- Nur Standalone Components, neue Control-Flow-Syntax (`@if`, `@for`), Signals statt BehaviorSubjects.
- UI mit Angular Material.

## Konfiguration

- `src/main/resources/application.properties`: H2 in-memory, `drop-and-create` (Daten gehen bei Neustart verloren), CORS im Dev-Modus offen, Quinoa-Einstellungen (Node 24, Build-Dir `dist/browser`).
- `src/test/resources/application.properties`: H2 über `H2DatabaseTestResource`, Test-Port 8086.

## Tests

- Backend: `src/test/java/.../api/*Test.java` – `@QuarkusTest` + RestAssured. Angemeldet wird per `@TestSecurity(user = ...)` (User vorher mit `UserService` anlegen) oder per echtem Login über `AuthTestSupport`. `WorkAccessTest` prüft die Trennung zwischen Benutzern.
- Tests laufen ohne Docker. Frontend: `CHROME_BIN=/usr/bin/chromium-browser npx ng test --watch=false --browsers=ChromeHeadless`.
- Frontend: `*.spec.ts` (Karma/Jasmine).

## CI

`.github/workflows/maven.yml`: GitHub Actions, JDK 21 (Temurin), `mvn verify` bei Push und PR.

## Workflow

Vor jedem Commit den Skill `pre-commit-tests` (`.claude/skills/pre-commit-tests/SKILL.md`) ausführen: er prüft, ob für die Änderungen Unit Tests fehlen, ergänzt sie und führt die Tests aus.
