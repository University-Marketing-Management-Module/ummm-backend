# UMMM - University Marketing Management Module
IN 2901 Software Development Project, Team Sonic. A modular monolith: one repo, one Spring Boot app, one Next.js app, one PostgreSQL database.

## Structure
```
ummm/
├── backend/src/main/java/com/ummm/
│   ├── shared/    config, exception, response, enums, events, security, permissions (Dev1)
│   └── dev1/ ... dev5/   README.md + feature modules, each: api controller service repository entity dto
├── backend/src/main/resources/  application.yml, db/migration/dev1 ... dev5
├── backend/src/test/            ArchitectureTest (blocks cross-module misuse)
├── frontend/src/                app, shared, dev1 ... dev5 (same module names)
├── docs/    API_CONTRACT.md  ARCHITECTURE.md  DATABASE_DESIGN.md  DEVELOPMENT_GUIDELINES.md  adr/
├── .github/ workflows/ci.yml  CODEOWNERS  pull_request_template.md
└── docker-compose.yml  .env.example  .gitignore
```

## Ownership
| Dev | Modules | Your README |
|---|---|---|
| Dev1 | identity, retention | [README](backend/src/main/java/com/ummm/dev1/README.md) |
| Dev2 | catalog, enquiry | [README](backend/src/main/java/com/ummm/dev2/README.md) |
| Dev3 | communication, lead, offer | [README](backend/src/main/java/com/ummm/dev3/README.md) |
| Dev4 | application, payment, marketing | [README](backend/src/main/java/com/ummm/dev4/README.md) |
| Dev5 | routing, audit, registration | [README](backend/src/main/java/com/ummm/dev5/README.md) |

Read first: docs/DEVELOPMENT_GUIDELINES.md, docs/API_CONTRACT.md, then your own README.

## Setup (every member)
Install JDK 21, Maven 3.9+, Node 20+, Docker, Git.
```bash
git clone <repo-url> && cd ummm
cp .env.example .env                 # or set the variables in your IDE run configuration
docker compose up -d                 # PostgreSQL :5432
cd backend && mvn spring-boot:run    # API :8080, Flyway applies dev1..dev5 migrations
cd ../frontend && cp .env.example .env.local && npm install && npm run dev   # :3000
```
- Swagger: http://localhost:8080/swagger-ui.html (groups dev1..dev5). OpenAPI JSON: http://localhost:8080/v3/api-docs (import into Postman).
- Run the architecture check: `cd backend && mvn test`.
- Config values are in `application.yml`, read from environment variables. Never commit `.env`.

## GitHub (team leader, once)
1. Create a private repo, add the 5 members as collaborators.
2. `git init -b main && git add . && git commit -m "chore: initial template" && git remote add origin <url> && git push -u origin main`; then `git checkout -b develop && git push -u origin develop`.
3. Settings > Branches: protect `main` and `develop` (pull request, 1 approval, CODEOWNERS review, CI must pass).
4. Replace `@devN-github` in `.github/CODEOWNERS`.
5. Daily: `git checkout develop && git pull && git checkout -b devN/feature` -> commit -> push -> PR to `develop`.

## Database migration number ranges

Each member keeps their migrations in their own folder and number range. Use each number once. Never edit a migration that is already merged: add a new file with the next number.

| Owner | Folder | Range | Next free number |
|---|---|---|---|
| Dev1 (identity, retention) | `db/migration/dev1` | V101 to V199 | V105 |
| Dev2 (catalog, enquiry) | `db/migration/dev2` | V201 to V299 | V203 |
| Dev3 (communication, lead, offer) | `db/migration/dev3` | V301 to V399 | V304 |
| Dev4 (application, payment, marketing) | `db/migration/dev4` | V401 to V499 | V406 |
| Dev5 (routing, audit, registration) | `db/migration/dev5` | V501 to V599 | V504 |

Flyway runs with `out-of-order: true`, so numbers from different folders can merge in any order.
After pulling new migrations, run `docker compose down -v` and `docker compose up -d` if Flyway reports a checksum mismatch.