# DevConnect - Spring Boot Lab 01
 
Group C  
Starter repo: https://github.com/ayushsharmasst/DevConnectGroupC
 
This is my completed version of the DevConnect API. Both the Developer and Project modules are done: create, list, get by id, PUT, PATCH, skill search, and projects by developer id. All of them go through DTOs and the service layer, and nothing returns an entity directly.
 
Built with Java 17, Spring Boot, Spring Data JPA and PostgreSQL.
 
## How to run
 
1. Install PostgreSQL and create an empty database called `devconnect` (I used pgAdmin). The tables get created automatically when the app starts.
2. The database password is not in the code. Set it as an environment variable before running. `DB_USER` (default `postgres`) and `DB_NAME` (default `devconnect`) can also be changed the same way.
 
PowerShell:
```powershell
$env:DB_PASSWORD='your_password'
./mvnw spring-boot:run
```
 
Mac/Linux:
```bash
export DB_PASSWORD='your_password'
./mvnw spring-boot:run
```
 
The app runs on `http://localhost:8080`. Don't add a trailing slash to the URLs, for example use `/api/v1/developers`, not `/api/v1/developers/`. The database URL uses port 5432, so change it in `application.properties` if your PostgreSQL uses a different one.
 
## Endpoints
 
**Developers** (`/api/v1/developers`)
 
| Method | Path | What it does |
|---|---|---|
| POST | `/api/v1/developers` | Create a developer (201) |
| GET | `/api/v1/developers` | List all |
| GET | `/api/v1/developers/{id}` | Get one (404 if not found) |
| PUT | `/api/v1/developers/{id}` | Full update |
| PATCH | `/api/v1/developers/{id}` | Partial update |
| GET | `/api/v1/developers/search?skill=java` | Search by skill |
 
**Projects** (`/api/v1/projects`)
 
| Method | Path | What it does |
|---|---|---|
| POST | `/api/v1/projects` | Create a project (201) |
| GET | `/api/v1/projects` | List all |
| GET | `/api/v1/projects/{projectId}` | Get one (404 if not found) |
| PUT | `/api/v1/projects/{projectId}` | Full update |
| PATCH | `/api/v1/projects/{projectId}` | Partial update |
| GET | `/api/v1/projects/search?skill=java` | Search by skill |
| GET | `/api/v1/projects/developer/{developerId}` | Projects a developer owns or is a member of |
 
Status codes: 201 on create, 404 when an id doesn't exist, 409 for duplicates, 400 for a bad request body. Lists and searches with no results return 200 with `[]`.
 
## Fields
 
**Developer request (POST and PUT)**
 
- Required: `name`, `email`, `phoneNumber`, `bio`, `yearsOfExperience`
- Optional: `city`, `githubUrl`, `linkedInUrl`, `skills` (list of skill names)
 
**Developer response:** `id`, `name`, `email`, `phoneNumber`, `bio`, `city`, `yearsOfExperience`, `githubUrl`, `linkedInUrl`, `skills`, `createdAt`, `updatedAt`
 
**Project request (POST and PUT)**
 
- Required: `title`, `description`, `ownerId`
- Optional: `githubUrl`, `skills` (list of strings), `memberIds` (list of developer ids)
 
**Project response:** `projectId`, `title`, `description`, `githubUrl`, `skills`, `owner` (`id` and `name` only), `memberIds`, `createdAt`
 
The PATCH requests have the same fields, but all of them are optional. `id`, `createdAt` and `updatedAt` are set by the server and can't be sent in a request.
 
## How updates work
 
- **PUT** needs all the required fields. Optional fields that are left out are cleared.
- **PATCH** only changes the fields that are sent. A field that is left out stays unchanged, and a field sent as `null` is treated the same way (also unchanged). Because of this, PATCH can't be used to clear a field. Use PUT for that.
- If `skills` or `memberIds` is sent in a PATCH, it replaces the whole list. Sending `[]` empties it.
- **Duplicates (409):** two developers can't have the same email or phone number. One owner can't have two projects with the same title (ignoring case).
- The project owner is not added to `memberIds`, even if their id is in the list.
 
## What I tested
 
I tested everything in Postman with a local PostgreSQL database. The collection is in `docs/DevConnect.postman_collection.json`.
 
- Create, get, list, PUT and PATCH for both Developer and Project, and checked that PATCH leaves the other fields unchanged
- Skill search with a matching skill and a non-matching skill
- Projects by developer id, for a developer who is an owner and one who is a member
- Unknown id (404) and duplicate email, phone and project title (409)
- Stopped and restarted the app and the data was still there
- Checked that the responses only have the DTO fields and no nested entities
 
## Incomplete work
 
Nothing from the required list is incomplete. Authentication, pagination and a global exception handler were not required, so I didn't add them.
 