# Sajjilha · سجّلها

**A bilingual (Arabic / English) course-registration planner for university students.**
Add your courses and sections, say what kind of week you want, and Sajjilha builds every timetable with no time conflicts, ranks them, and walks you through registration day with backup sections ready.

**Live demo:** [sajjilha.onrender.com](https://sajjilha.onrender.com) (free hosting: the first visit after a quiet period can take about a minute to wake up) · custom domain `sajjilha.com` planned

![Generated schedules, best first](docs/screenshots/schedules.png)

---

## Why I built it

Registering for courses at my university means comparing dozens of sections by hand, under time pressure, while sections fill up. One clash or a full section and the whole plan falls apart. Sajjilha turns that into a few minutes of work: it checks every combination, explains its ranking, and keeps a fallback for each course.

## Features

| | |
|---|---|
| **Conflict-free schedules** | Generates every valid combination (one section per course) and ranks them with a 0–100 fit score. |
| **Explainable ranking** | Score = time window (30) + days off (25) + gaps (25) + compactness (20). Each schedule shows *why* it ranked where it did. |
| **Three ways to add sections** | Manual entry, a fixed **Excel template** (download, fill in, upload), or a **screenshot of the portal**, read for free with Tesseract OCR (or with Claude vision when an API key is set). Every import is a draft the student reviews before saving. |
| **Big-file picker** | Import a long list of sections, search it, and tick only the ones you want. |
| **Schedule builder** | Every section of every course in one list: click to put a section in the week, hover to preview it, see clashes flagged instantly, and mark ordered backup sections. |
| **Registration assistant** | Orders sections by priority on registration day; when one is full it offers your own backups first, then any other section that still fits the rest of the week. |
| **Export** | Download the chosen schedule as an Excel file. |
| **Bilingual UI** | Full Arabic (RTL) and English (LTR), switchable at any time. |
| **Guest mode** | Try it without an account; register later and keep everything. |
| **Owner statistics** | An admin-only page with aggregate usage numbers (no personal data). |

## Tech stack

| Layer | Technology |
|---|---|
| Backend | **Java 21, Spring Boot 4** (Spring Web, Spring Data JPA / Hibernate, Spring Security, Bean Validation) |
| Frontend | **Angular 22** (standalone components, signals, reactive forms), TypeScript, HTML, CSS |
| Database | **PostgreSQL 16**, schema versioned with **Flyway** |
| Files | Apache POI (Excel import and export) |
| OCR | Tesseract (free, in the Docker image); Claude API (vision + tool use) optional |
| DevOps | Docker (multi-stage build), Render (web) + Neon (managed PostgreSQL), Git / GitHub |

## Architecture

```mermaid
flowchart LR
  UI["Angular SPA<br/>(RTL / LTR)"] -- "REST + JSON<br/>session cookie + CSRF" --> C["Controllers"]
  subgraph Spring Boot
    C --> S["Services<br/>(business rules)"]
    S --> E["Schedule engine<br/>(plain Java)"]
    S --> R["Repositories<br/>(Spring Data JPA)"]
    S --> I["Import: Excel template / CSV"]
    S --> A["Screenshots → Tesseract OCR / Claude API"]
  end
  R --> DB[("PostgreSQL<br/>Flyway migrations")]
```

The backend follows a **clean layered structure**, one package per feature:

```
backend/src/main/java/com/sajjilha/
├── auth/        AuthController · AuthService · DTOs            (guest, register, login, sessions)
├── plan/        PlanController · PlanService · Plan entity     (a student's semester plan + preferences)
├── course/      CourseController · CourseService · Course, Section, MeetingTime entities · repositories · mapper
├── engine/      ScheduleGenerator · PreferenceScorer · ScheduleRanker · AlternativeFinder
├── schedule/    generated and saved schedules
├── registration/ registration-day assistant (priority order, fallbacks)
├── importing/   FileImporter · TemplateParser · TesseractReader · TextParser · ImportController
├── ai/          ClaudeClient · ScreenshotReader
├── export/      Excel exporter
├── admin/       owner statistics
├── common/      ApiException · GlobalExceptionHandler · ApiError · i18n messages
└── config/      SecurityConfig · AppProperties (typed, validated configuration)
```

- **Controllers** only map HTTP to calls and DTOs; no business logic.
- **Services** hold the rules and transactions; entities never leave the service layer (DTOs and mappers do).
- **The engine is plain Java** with no Spring annotations, so it can be read, reasoned about and unit-tested on its own.
- **Errors** go through one `GlobalExceptionHandler` and come back in a single JSON shape with a code and a translated message, in Arabic or English.

## How the schedule engine works

`ScheduleGenerator` uses **backtracking**:

1. **Filter** out closed sections and sections that break a strict preference. If a course has nothing left, say which one.
2. **Search**: pick a section for the first course, then the next, and so on. When a section clashes with one already picked, skip it right away instead of finishing that schedule.
3. **Explain** an empty result, for example two courses whose sections always overlap.

Limits on courses, results and time keep a single request bounded. `PreferenceScorer` then scores each schedule and `ScheduleRanker` breaks ties (fewer gaps, then fewer days, then the earlier finish).

## API overview

All endpoints are under `/api` and return JSON.

| Area | Examples |
|---|---|
| Auth | `POST /auth/guest` · `POST /auth/register` · `POST /auth/login` · `GET /auth/me` |
| Plans | `GET/POST /plans` · `PUT /plans/{id}/preferences` |
| Courses | `GET/POST /plans/{id}/courses` · `PUT/DELETE /courses/{id}` · `PUT /courses/{id}/picks` · `PATCH /sections/{id}/status` |
| Schedules | `POST /plans/{id}/schedules/generate` · `POST /schedules/{id}/select` · `GET /schedules/{id}/export/xlsx` |
| Import | `POST /import/file` (Excel template, CSV, PNG, JPEG) · `GET /import/template` · `GET /import/options` |
| Registration | `POST /schedules/{id}/registration` · `POST /registration/{sid}/items/{iid}/registered` · `GET …/alternatives` |

## Database design

PostgreSQL with a normalised schema: `app_user` → `plan` → `course` → `section` → `meeting_time`, plus saved schedules and registration sessions. Ownership cascades (deleting an account deletes its data), and every schema change is a numbered Flyway migration (`V1` … `V6`), so any environment can be rebuilt from scratch.

## Security

- Passwords hashed with **BCrypt**; sign-in uses a server session in an **HttpOnly, Secure, SameSite** cookie, with the session id rotated at login.
- **CSRF protection** on every state-changing request; strict **Content-Security-Policy** and frame headers.
- Every query is scoped to the signed-in owner, so one student can never read another's plan.
- **No secrets in the code**: database credentials and the AI key come from environment variables only. The AI key is never logged, and each account has an hourly limit on screenshot reads to control cost.

## Challenges I solved

- **Combinatorial explosion**: 8 courses with 8 sections each is over 16 million combinations. Skipping a branch as soon as it clashes cuts the search down, and limits on results and time keep every request bounded.
- **Real registration data**: sections come in different shapes, so input goes through one fixed Excel template (Arabic or English column names) or an AI screenshot reader, and everything is reviewed before saving.
- **Unreliable AI output**: the model must answer through a JSON schema (tool use), and every value is validated before it becomes a draft. Nothing is saved until the student reviews it.
- **Arabic everywhere**: RTL layout, Arabic day names, and times that stay readable inside right-to-left text.
- **Free hosting in 512 MB**: tuned JVM memory, thread and connection-pool settings so the app runs on a free instance.

## Run it locally

**With Docker** (easiest):

```bash
cp .env.example .env      # then set SAJJILHA_DB_PASSWORD
docker compose up --build # open http://localhost:8080
```

**Without Docker** (PostgreSQL running locally, database `sajjilha`):

```bash
cd backend && SPRING_PROFILES_ACTIVE=dev SAJJILHA_DB_PASSWORD=... ./mvnw spring-boot:run
cd frontend && npm install && npm start    # http://localhost:4200
```

Screenshot reading uses Tesseract when it is installed (it is in the Docker image). Set `ANTHROPIC_API_KEY` to use Claude instead, which reads Arabic tables more accurately.

## Screenshots

| Landing | AI import review |
|---|---|
| ![Landing page](docs/screenshots/landing.png) | ![Screenshot import, ready to review](docs/screenshots/import.png) |

## Author

**Norah Aldawood**, Computer Science student at Princess Nourah bint Abdulrahman University, Riyadh.
Open to Summer 2027 full-stack / software engineering internships · [GitHub](https://github.com/NorahAldawood)
