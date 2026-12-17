# DevConnect API (Lab 01)

Group: Group A (`DevConnect-2`)

## Setup & Database Instructions

1. Create the PostgreSQL database and user locally:
   ```sql
   CREATE USER devconnect_a WITH PASSWORD 'your_password';
   CREATE DATABASE devconnecta OWNER devconnect_a;
   ```
2. Set the database environment variables before running (no passwords are committed):
   ```bash
   export DB_URL=jdbc:postgresql://localhost:5432/devconnecta
   export DB_USERNAME=devconnect_a
   export DB_PASSWORD=your_password
   ```
3. Run the app:
   ```bash
   ./mvnw spring-boot:run
   ```
4. Insert sample skills into the `skills` table if it is empty so `skillIds` / `techStackIds` can be referenced:
   ```sql
   INSERT INTO skills (name, category) VALUES
   ('Java', 'Backend'),
   ('Spring Boot', 'Backend'),
   ('PostgreSQL', 'Database'),
   ('React', 'Frontend');
   ```

## Endpoints

### Developers (`/api/v1/developers`)
- `POST /api/v1/developers` - Create developer (`201`, `409` on duplicate email/phone, `404` on unknown skill ID)
- `GET /api/v1/developers` - List all developers (`200`)
- `GET /api/v1/developers/{id}` - Get developer by ID (`200`, `404`)
- `PUT /api/v1/developers/{id}` - Full update (`200`, `404`, `409`)
- `PATCH /api/v1/developers/{id}` - Partial update (`200`, `404`, `409`)
- `GET /api/v1/developers/search?skill=...` - Search developers by skill (`200`)

### Projects (`/api/v1/projects`)
- `POST /api/v1/projects` - Create project (`201`, `409` on duplicate title for same owner, `404` on unknown owner/skill/member ID)
- `GET /api/v1/projects` - List all projects (`200`)
- `GET /api/v1/projects/{id}` - Get project by ID (`200`, `404`)
- `PUT /api/v1/projects/{id}` - Full update (`200`, `404`, `409`)
- `PATCH /api/v1/projects/{id}` - Partial update (`200`, `404`, `409`)
- `GET /api/v1/projects/search?skill=...` - Search projects by skill (`200`)
- `GET /api/v1/projects/developers/{id}` - Get projects by developer ID (`200`, `404` if developer does not exist)

## Request & Response Fields

- **Developer requests (`Create` / `Update` / `Patch`):** `name`, `email`, `phoneNumber`, `bio`, `githubUrl`, `linkedInUrl`, `yearsOfExperience`, `skillIds`.
- **Developer response (`DeveloperResponseDTO`):** `id`, `name`, `email`, `bio`, `yearsOfExperience`, `githubUrl`, `linkedinUrl`, `skills`, `activeProjectCount`, `createdAt`, `updatedAt`.
- **Project requests (`Create` / `Update` / `Patch`):** `projectTitle`, `description`, `githubUrl`, `ownerId`, `techStackIds`, `memberIds`.
- **Project response (`ProjectResponseDTO`):** `id`, `projectTitle`, `description`, `githubUrl`, `techStack`, `owner` (`id`, `name`, `email`), `members` (`developerId`, `developerName`, `role`, `joinedAt`), `createdAt`.
- **PUT vs PATCH:** `PUT` replaces all fields and relationships. `PATCH` updates only non-null fields; omitted fields and explicit `null` values stay unchanged. Passing `[]` for `skillIds`, `techStackIds`, or `memberIds` clears those lists.

## Checks & Incomplete Work

- Postman collection included in [`DevConnect.postman_collection.json`](DevConnect.postman_collection.json).
- Verified `./mvnw test` (`DevConnectApplicationTests`: 1 passed, 0 failed) against PostgreSQL 18.7.
- Verified `POST`, `GET` (all, by ID, unknown ID `404`), `PUT`, `PATCH`, skill search (matching and nonmatching), projects by developer ID (owner, member, and unknown `404`), `409` duplicate checks, and data persistence across application restart against PostgreSQL 18.7.
- Incomplete / local setup note: on your local port `5432` PostgreSQL cluster, create the `devconnect_a` role and `devconnecta` database before running `./mvnw spring-boot:run`.
