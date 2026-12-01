# Employee Management API: Learning Plan & Refactor Notes
 
> Living document. When the plan changes in chat, replace this whole file with the latest version.
> Last updated: 2026-12-01 (update tests done)
 
---
 
## 1. Where we are now
 
**Current step:** Lesson plan step 1, unit tests. Next: `delete` tests (last service tests).
 
### Done so far
- [x] Spring Boot project (Java 21, Maven) in VS Code
- [x] PostgreSQL in Docker (Colima), named volume `employee-data`
- [x] `.env` for DB secrets (git-ignored), read by `application.properties`
- [x] Flyway migration `V1__create_tables.sql` (departments, employees)
- [x] Entities: `Department`, `Employee` (`@ManyToOne` LAZY)
- [x] Repositories: Spring Data interfaces, derived queries (`existsByEmail`, `findByEmail`)
- [x] Service: CRUD, `@Transactional`, `applyRequest` / `toResponse` mapping
- [x] DTOs: `EmployeeRequest` (validation), `EmployeeResponse`, `ApiResponse<T>`, `PageResponse<T>`
- [x] Controller: full CRUD at `/api/v1/employees`
- [x] `GlobalExceptionHandler` (`@RestControllerAdvice`): 404 / 400 / 500 in `ApiResponse` shape
- [x] N+1 fixed with `@EntityGraph(attributePaths = "department")`
- [x] Pagination: `Pageable`, `@PageableDefault(size = 20, sort = "id")`, max page size 100
- [x] Swagger UI (springdoc) + `@ParameterObject` on `Pageable`
- [x] `requests.http` (REST Client) covering CRUD + error cases
- [x] devtools (auto-restart)
- [x] Git: pushed to GitHub, one commit per step
- [x] Unit tests: `findById` not found, `findById` found, `create` duplicate email, `create` missing department, `create` happy path (ArgumentCaptor)
- [x] Unit tests: `findAll` paged + totals, `findAll` empty page (uses `PageRequest`, `PageImpl`, test helper method)
- [x] Unit tests: `update` happy path, employee not found, department not found, duplicate email (11 tests total)
- [x] **TDD bug fix:** `update` had no duplicate-email rule. Test went red → added `existsByEmailAndIdNot(email, id)` to `EmployeeRepository` + check at top of `update` → green
---
 
## 2. Lesson plan (in order)
 
1. **Unit tests (service)**: JUnit 5 + Mockito + AssertJ
   - [x] `create`: happy path (+ ArgumentCaptor, hands-on: break `applyRequest`, watch captor catch it)
   - [x] `create`: missing department → `ResourceNotFoundException`, `save` never called
   - [x] `findAll`: page mapping, totals, empty page
   - [x] `update`: happy path, employee not found, department not found, duplicate email (TDD)
   - [ ] `delete`: happy path, not found
   - [ ] Learn `@BeforeEach` and `@ParameterizedTest` by using them
2. **Controller tests**: `@WebMvcTest` + MockMvc (status codes, `@Valid` → 400, JSON shape, paging params, size cap)
3. **Integration tests**: Testcontainers + real Postgres (UNIQUE email, sorting, N+1 fix holds)
   - Rollback proof: `update` with missing department must leave the DB row unchanged (`@Transactional` rollback can't be proven in a unit test)
   - Derived query check: `existsByEmailAndIdNot` really excludes the employee's own row
4. **Code quality**: JaCoCo coverage report → SonarQube scan + quality gate
5. **Department endpoints**: finish CRUD for departments
6. **Enterprise refactor**: work through section 3 below, one problem at a time
7. **Spring profiles + Docker + deployment**
   - `application-dev/test/staging/prod.properties`, `SPRING_PROFILES_ACTIVE`
   - Dockerfile (multi-stage), `docker-compose.yml`, loading DB dumps / seed data
   - AWS: ECR → ECS Fargate → ALB → RDS, Secrets Manager, CloudWatch, CI/CD
8. **Spring Security + JWT + roles**, on a feature branch with a PR (learn branching / rebase / merge here)
   - User story + acceptance criteria first: HR admin creates/deletes, manager view-only
   - 401 (no/invalid token) vs 403 (wrong role); tests like `create_asManager_returns403`
   - Lock Swagger + Actuator in prod
9. **Emails + async**: `@Async` → outbox + queue (SQS), Mailpit locally, SES in prod
10. **Keycloak**: external login server issuing JWTs with roles
11. **Mock interview + CV final fixes**
Optional later: JHipster try-out, small React frontend.
 
---
 
## 3. Refactor list: problem → solution
 
Teaching rule: **show the problem in the simple version first, then fix it.**
 
| # | Problem now | Planned solution |
|---|-------------|------------------|
| 1 | Base path `/api/v1` written in each controller | Shared `ApiPaths.V1` constant in `common` |
| 2 | Mapping (`applyRequest`, `toResponse`) lives inside the service | Dedicated mapper class, MapStruct |
| 3 | Every controller method calls `ApiResponse.ok(...)` | Automatic wrapping with `ResponseBodyAdvice` |
| 4 | Duplicate email returns 400 via `IllegalArgumentException` | Custom `EmailAlreadyExistsException` → **409 Conflict** |
| 5 | Layer folders (`controller/`, `service/`, …) | Feature folders (`employee/`, `department/`, `common/`) |
| 6 | Unpaged `findAll()` still in `EmployeeRepository` (unused) | Delete it (or keep only for a real export need) |
| 7 | Mockito JDK warning ("self-attaching… dynamic agent") | Register Mockito as `-javaagent` in Maven Surefire config |
| 8 | No shared formatter config, so formatting noise in team diffs | `.editorconfig` and/or Spotless Maven plugin |
| 9 | `show-sql=true` in shared config | Move to `application-dev.properties` (profiles) |
| 10 | No security, all endpoints public | Spring Security + JWT (lesson plan step 8) |
 
---
 
## 4. How to plan tests (use for every method)
 
1. **Happy path**: what should happen when everything is valid?
2. **Rule breaks**: which business rules can this break?
3. **Missing things**: what if a dependency (record) doesn't exist?
4. **Side effects**: what must be saved, or *not* saved?
Flow: user story → acceptance criteria (BA) → **you add technical cases** → test names → write tests → **break the code to see them fail** → green.
 
Which check to use:
- Method **returns** data (get) → assert the response
- Method passes a **new object to a mock** (create → `save`) → `ArgumentCaptor`
- Method **changes a loaded entity** without `save` (update, dirty checking) → keep a reference to the entity and assert it directly
- Any **failure** → it throws + nothing saved / entity unchanged
Test name pattern: `method_result_whenCondition`
Test shape: **Arrange → Act → Assert**
 
---
 
## 5. Naming rules (Java)
 
| Thing | Style | Example |
|-------|-------|---------|
| Packages / folders | lowercase | `service`, `io.github.kanchalvinod.ems` |
| Classes / records / files | PascalCase | `EmployeeService.java` |
| Methods / fields | camelCase | `findByEmail`, `firstName` |
| Constants | UPPER_SNAKE_CASE | `V1`, `MAX_PAGE_SIZE` |
| DB tables / columns | snake_case | `first_name`, `department_id` |
| Flyway files | `V<n>__description.sql` | `V1__create_tables.sql` |
| Test classes | `<ClassName>Test` | `EmployeeServiceTest` |
| Git branches | lowercase-kebab with prefix | `feature/jwt-security`, `fix/n-plus-one` |
 
---
 
## 6. Daily commands
 
```bash
# Start
colima start --memory 2 --cpu 2
docker start employee-db
./mvnw spring-boot:run
 
# Tests
./mvnw test
 
# Stop (frees RAM, keeps data)
docker stop employee-db
colima stop
```
 
Never: `docker volume rm employee-data`, `docker volume prune`, `colima delete` (these wipe data).
 
VS Code: **Shift + Option + F** = format, **Shift + Option + O** = organize imports.
 