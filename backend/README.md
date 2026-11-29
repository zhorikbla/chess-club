# Chess Club backend

Spring Boot REST API, PostgreSQL, Flyway, JWT and Swagger UI.

## First run with Docker Compose

From the repository root, copy `.env.example` to `.env`. Replace
`JWT_SECRET_BASE64` with the output of `openssl rand -base64 32` and set a
private temporary administrator password. Keep `.env` local; do not commit it.

```sh
docker compose --env-file .env --project-name chess-club \
  -f backend/docker-compose.yml up -d --build --wait
```

Flyway creates or updates the database schema when the backend starts. The
database data stays in the named Docker volume. To stop the services without
deleting the database, run:

```sh
docker compose --env-file .env --project-name chess-club \
  -f backend/docker-compose.yml down
```

Health: `http://localhost:8080/api/health`  
Swagger: `http://localhost:8080/swagger-ui/index.html`
If local port 8080 is already occupied, set `BACKEND_PORT=8081` in `.env`.

## Main endpoints

- `POST /api/auth/login`, `POST /api/auth/refresh`, `POST /api/auth/logout`
- `GET /api/auth/me`, `POST /api/auth/change-password`
- `GET /api/registrations`, `GET /api/registrations/{uuid}`
- `POST /api/registrations`, `PUT /api/registrations/{uuid}`
- `DELETE /api/registrations/{uuid}` archives; `POST /api/registrations/{uuid}/restore` restores;
  `DELETE /{uuid}/permanent` permanently deletes an archived request (admin only)
- `POST /api/registrations/bulk`
- `GET /api/registrations/export`
- `POST /api/registrations/import/preview` and `/apply` accept multipart fields
  `file` and `mode` (`NEW_ONLY` or `UPSERT_BY_CODE`)
- `GET /api/references` and `/api/tournaments`
- `GET /api/analytics/summary`
- `GET /api/admin/users`, `GET /api/admin/audit`

Registration CSV columns:
`registrationCode, playerId, tournamentId, status, archived, ratingEligible,
registeredAt, updatedAt, tags`. Tags are joined with `|`. Import recomputes
rating eligibility from the selected player and tournament; date columns are
read-only export fields.

Paged list endpoints accept `page`, `size` (capped at 100), and `sort`.
Registration filters include `search`, `status`, `tournamentId`, `archived`,
`ratingEligible`, `tag`, `minRating`, and `maxRating`.
