# Micronaut Pet Clinic

Micronaut PetClinic sample application built with Micronaut 5.

A modern **Micronaut PetClinic example** and implementation of the classic Spring PetClinic, demonstrating how to build fast, cloud-native Java applications using the Micronaut framework.

---

## What is Micronaut PetClinic?

Micronaut PetClinic is a **reference Micronaut application** that showcases how to build a real-world veterinary clinic system using Java and Micronaut.

This Micronaut PetClinic app allows you to:

- Manage pet owners (create, update, search)
- Register pets for owners
- Schedule veterinary visits
- View veterinarians and their specialities
- Switch between English, Spanish, and German

---

## Requirements

- Java 25 or higher
- Maven 3.9+ or Gradle 9+ (the included wrappers are recommended)
- Docker for the database integration suites and container-based database profiles; not needed for H2

---

## Quick Start

```bash
# Clone and run with in-memory H2 database (Maven)
git clone https://github.com/micronaut-projects/micronaut-petclinic.git
cd micronaut-petclinic

./mvnw mn:run

# Gradle alternative
./gradlew run
```

Open <http://localhost:8080>

---

## Running with Different Databases

### Oracle

```bash
cp .env.example .env
# Set ORACLE_DB_PASSWORD in .env, then:
set -a && source .env && set +a
docker-compose --profile oracle up
```

> **Note:** The Oracle profile uses the full Oracle AI Database 26ai Free image so it can configure TCPS. Set `ORACLE_IMAGE` if you need a different compatible image for your platform.

### Oracle Deep Data Security showcase

The repository also includes an opt-in Oracle Deep Data Security integration. It connects Micronaut Data JDBC through the Micronaut Security OJDBC extension, propagating the authenticated end-user access token to Oracle. Oracle maps Entra app roles to data roles and applies `DATA GRANT` policies at the row and column boundary.

The showcase mirrors the reference demo's Oracle path: Micronaut OAuth2 browser login with a signed application cookie, the Micronaut Security OJDBC end-user-context extension, an Entra service-principal JDBC token, and TCPS wallet settings. It requires an Oracle AI Database 26ai / 23.26.x-compatible image, an IAM provider, and two OAuth client flows: the incoming delegated end-user access token and the application's client-credentials database-access token. The demo maps the Entra `PET_OWNER` and `CLINIC_STAFF` app roles to Oracle data roles and filters/masks `OWNERS` by the signed-in user's role and email/UPN.

Follow [`docker/oracle/deepsec/README.md`](docker/oracle/deepsec/README.md) for the setup sequence. The short version is:

```bash
# Start Oracle, initialize the schema/data if needed, and apply DeepSec grants.
docker-compose --profile oracle-deepsec up -d

# Export the generated TCPS wallet for the host-launched application.
sh docker/oracle/export-wallet.sh

# Start the application from the terminal after loading .env.
MICRONAUT_ENVIRONMENTS=oracle-deepsec ./gradlew clean run --no-daemon

# Open the application in a browser and choose the Entra login link.
open http://localhost:8080/

# After login, Micronaut redirects to the Oracle Deep Sec query.
open http://localhost:8080/deepsec/owners
```

The DeepSec Compose setup runs the SQL migration in
[`docker/oracle/deepsec/00-initialize-petclinic.sql`](docker/oracle/deepsec/00-initialize-petclinic.sql)
before applying the Oracle security policy and optional identity fixture. The
normal PetClinic endpoints remain unchanged. The showcase endpoints are
available only in the `oracle-deepsec` environment:

- `GET /deepsec/owners` renders the owner cards and role-escalation explanation. A user with the Entra `PET_OWNER` role sees only the owner row whose `EMAIL` matches their UPN; the `CLINIC_STAFF` persona sees the expanded owner set.
- `GET /deepsec/owners.json` returns the same Oracle-filtered result as JSON.

The DeepSec page logs out through `/oauth/logout`, which signs the user out of
Microsoft Entra ID and then clears the local Micronaut cookie. Register
`http://localhost:8080/logout` as a Web post-logout redirect URI in the PetClinic
app registration.

The support-contact demonstration uses a local Oracle `PETCLINIC_SUPPORT` data
role. It is authorized for the application identity but disabled by default;
the `@RunAs` repository method enables it only for that operation. It does not
need to be assigned to an Entra user.

The pet-owner/clinic-staff row policy is generic: `PET_OWNER` compares the
owner row's `EMAIL` value with `ORA_END_USER_CONTEXT.username`, while
`CLINIC_STAFF` has no row predicate and can see the full owner set. The two
email values in `.env` are only used by the optional demo fixture to associate
sample rows with the two test identities.

### MySQL

```bash
docker-compose --profile mysql up
```

### PostgreSQL

```bash
docker-compose --profile postgres up
```

### H2 (In-Memory - Default)

No setup needed. Data is lost when you stop the application.

```bash
# Maven
./mvnw mn:run

# Gradle alternative
./gradlew run
```

---

## Docker Compose

The `docker-compose.yml` file manages the database containers and waits for
their health checks. The standard application profiles can be started as
separate services; the Oracle Deep Data Security application is launched from
the terminal so it can use the host's Entra credentials and exported TCPS
wallet.

> **Note:** The repository supports both Maven and Gradle for local development. The `Dockerfile` uses Maven for the container image.

To stop:
```bash
docker-compose --profile oracle down   # for Oracle
docker-compose --profile mysql down    # for MySQL
docker-compose --profile postgres down # for PostgreSQL
```

To remove data volumes:
```bash
docker-compose --profile oracle down -v
docker-compose --profile mysql down -v
docker-compose --profile postgres down -v
```

---

## Building a JAR or Distribution

```bash
# Build
./mvnw package

# Run
MICRONAUT_ENVIRONMENTS=h2 java -jar target/micronaut-petclinic-*.jar

# Gradle distribution with its dependencies and launch script
./gradlew build installDist
MICRONAUT_ENVIRONMENTS=h2 ./build/install/micronaut-petclinic/bin/micronaut-petclinic
```

`./gradlew build` includes `check`, which runs all database integration suites
and requires Docker. The Gradle distribution includes the application JAR and
its runtime dependencies; keep its `lib` and `bin` directories together. Set the
desired database environment explicitly when launching a packaged application;
the examples above use H2.

---

## GraalVM Native Image

If you have GraalVM installed:

```bash
# Build native executable (Maven)
./mvnw package -Pnative

# Run
MICRONAUT_ENVIRONMENTS=h2 ./target/micronaut-petclinic

# Gradle alternative
./gradlew nativeCompile
MICRONAUT_ENVIRONMENTS=h2 ./build/native/nativeCompile/micronaut-petclinic
```

---

## How to Use

### Managing Owners

1. Click "FIND OWNERS" in the navigation
2. Click "Add Owner" to register a new owner
3. Fill in the form and submit
4. Search owners by last name using the search form

### Adding Pets

1. Find an owner
2. Click "Add New Pet" on the owner's page
3. Select pet type (dog, cat, bird, etc.) and enter details
4. Submit the form

### Scheduling Visits

1. Go to an owner's page
2. Click "Add Visit" next to one of their pets
3. Enter visit date and description
4. Submit the form

### Viewing Veterinarians

Click "VETERINARIANS" in the navigation to see all vets and their specialities.

### Changing Language

Use the language selector in the top-right corner to switch between:

- English (default)
- Spanish (Español)
- German (Deutsch)

## Project Structure

```
src/main/java/
  └── io/micronaut/samples/petclinic/
      ├── model/           # Micronaut Data JDBC entities (Owner, Pet, Visit, Vet)
      ├── repository/      # Data access interfaces
      ├── service/         # Business logic
      ├── dto/             # Request, response, and form objects
      ├── controller/      # HTTP endpoints and view models
      └── system/          # Startup data, localization, and database initialization

src/main/resources/
  ├── views/              # JTE templates
  ├── static/             # JavaScript, CSS, and images
  ├── i18n/               # Message translations
  └── application*.yml    # Configuration files
```

---

## Configuration Files

- `application.yml` - Shared application configuration
- `application-h2.yml` - In-memory H2 settings (selected by the local run/test defaults)
- `application-oracle.yml` - Oracle settings
- `application-oracle-deepsec.yml` - opt-in Oracle Deep Data Security and IAM settings
- `application-mysql.yml` - MySQL settings
- `application-postgres.yml` - PostgreSQL settings

To use a specific database locally:

```bash
export MICRONAUT_ENVIRONMENTS=oracle   # for Oracle
export MICRONAUT_ENVIRONMENTS=mysql    # for MySQL
export MICRONAUT_ENVIRONMENTS=postgres # for PostgreSQL

# Maven
./mvnw mn:run

# Gradle alternative
./gradlew run
```

---

## Key Technologies

- **Micronaut 5.x** - Framework
- **Java 25** - Programming language
- **Micronaut Data JDBC** - Database access
- **JTE** - HTML template engine
- **HikariCP** - JDBC connection pooling
- **Caffeine** - Caching
- **Bootstrap 5** - CSS framework

---

## Testing

`./mvnw test` runs the integration suite against the default in-memory H2 database. `./mvnw verify` runs that H2 suite first, then reruns it against disposable PostgreSQL, MySQL, and Oracle databases managed by Micronaut Test Resources.

```bash
# H2 integration suite
./mvnw test

# H2 plus PostgreSQL, MySQL, and Oracle integration suites
./mvnw verify
```

Docker must be running for `verify`; Micronaut Test Resources provisions the disposable database containers and pulls missing images automatically. Oracle startup is typically slower than PostgreSQL and MySQL.

```bash
# Gradle equivalents
./gradlew test                  # H2 integration suite
./gradlew check                 # H2 plus all database integrations

# Run one database integration suite
./gradlew testPostgresIntegration
./gradlew testMysqlIntegration
./gradlew testOracleIntegration

# Generate coverage
./gradlew test jacocoTestReport
```

The former Maven database test profiles are no longer used.

Oracle-specific tests run only with the `oracle` environment active; the dedicated
Gradle task and Maven `verify` execution select it automatically. The profile's
`CREATE_DROP` setting drops and recreates tables in the configured application
schema. Use disposable databases. Setting
`DATASOURCES_DEFAULT_SCHEMA_GENERATE=NONE PETCLINIC_SAMPLE_DATA_ENABLED=false`
disables schema recreation and sample loading, but tests still write data and the
loyalty rollback tests temporarily alter check constraints.

`OracleTransactionPriorityIntegrationTest` and `OracleTransactionPriorityControllerTest` require `MICRONAUT_ENVIRONMENTS=oracle`; the default `CREATE_DROP` setting drops and recreates application tables in the `petclinic` schema.
Use a disposable database, or preserve an already-seeded schema with `DATASOURCES_DEFAULT_SCHEMA_GENERATE=NONE PETCLINIC_SAMPLE_DATA_ENABLED=false`.

---

## Migrating from Spring Boot

Main differences you'll encounter:

1. **Dependency Injection**: Use constructor injection, not `@Autowired`
2. **Form Binding**: Add `@Body` annotation to form parameters in controllers
3. **MessageSource**: Must configure manually (not auto-configured)
4. **Templates**: This application uses JTE templates with Java expressions instead of SpEL
5. **Configuration**: Use YAML format, different property names

See [migration-guide.md](migration-guide.md) for detailed comparisons and examples.

---

## Features

### Geospatial Clinic Search

The application also includes a Micronaut Data geospatial example. It stores sample clinic branches as WGS 84 `Point` values (SRID 4326) and exposes three derived repository methods through `ClinicRepository`: `findByLocationNear`, `findByLocationGeoWithin`, and `findByLocationGeoIntersects`. Micronaut Data translates those derived methods to the spatial functions/operators of the active dialect. For example, `Near` is compiled to Oracle `SDO_WITHIN_DISTANCE` when the Oracle profile is active.

Open <http://localhost:8080/clinics> to try the clinic search page.

Use the manual form or the map tab to search clinic locations. Use `nearby` for radius searches around a single point, `within` for clinics inside a bounding-box or drawn polygon, and `intersects` for clinics whose location intersects an open `LineString`. Using a line for `intersects` makes the example distinct from `within`, which uses a filled `Polygon`.

```bash
curl -X POST http://localhost:8080/clinics/nearby \
  -H "Content-Type: application/json" \
  -d '{"latitude":43.0731,"longitude":-89.4012,"radiusMeters":5000}'

curl -X POST http://localhost:8080/clinics/within \
  -H "Content-Type: application/json" \
  -d '{"coordinates":[{"latitude":43.0000,"longitude":-89.5500},{"latitude":43.2000,"longitude":-89.5500},{"latitude":43.2000,"longitude":-89.2000},{"latitude":43.0000,"longitude":-89.2000},{"latitude":43.0000,"longitude":-89.5500}]}'

curl -X POST http://localhost:8080/clinics/intersects \
  -H "Content-Type: application/json" \
  -d '{"coordinates":[{"latitude":43.0753,"longitude":-89.5186},{"latitude":43.1020,"longitude":-89.3545},{"latitude":43.1836,"longitude":-89.2137}]}'
```

### Micronaut Cache showcase

By default, `ClinicService.findOwnerById()` caches owners with their pets and visits in
`owner-details`, keyed by owner ID. The `oracle-deepsec` profile sets
`petclinic.owner-details-cache.enabled` to `false` so Oracle evaluates the current user's
grants on every lookup. The `oracle` profile uses Oracle Database and other profiles use
Caffeine. Both limit the cache to 100 entries, with 60-second write expiry and 30-second access expiry.

`ClinicService.deleteOwner(owner)` removes loyalty data and calls
`OwnerRepository.deleteById(owner.id())`. The repository's `@CacheInvalidate`
uses that ID as the cache key. Other writes in `ClinicService` select the key
with `parameters = "ownerId"`.
The owner-care document endpoint evicts the updated owner after a successful request.
Vets stay uncached to keep ETags current. Pet-type
caching is deferred to keep this example focused on owner details.

This sample uses Micronaut's default eviction timing. If an annotated method returns
before the enclosing transaction commits, another request can read the old data
and cache it again. That entry can stay stale until it expires or another write evicts it.

**Updating callers for 1.0.0-SNAPSHOT.** Use `saveOwner(owner, null)` for creation and
`saveOwner(owner, ownerId)` for edits. Pass `ownerId` as the second argument to
`savePet`, `deletePet`, `saveVisit` and `deleteVisit`. These methods check ownership
and report missing records or mismatches with the checked `NotFoundEntityException`.

Start the Oracle profile:

```bash
MICRONAUT_ENVIRONMENTS=oracle ./gradlew run
```

In another terminal, request the same owner twice, replacing `1` with an existing ID:

```bash
curl http://localhost:8080/owners/1
curl http://localhost:8080/owners/1
```

Connect as `petclinic` to inspect entries, statistics, and cleanup:

```sql
SELECT COUNT(*) AS ENTRY_COUNT
FROM PETCLINIC_CACHE_ENTRY WHERE CACHE_NAME = 'owner-details';

SELECT HIT_COUNT, MISS_COUNT, PUT_COUNT, INVALIDATE_COUNT, UPDATED_AT
FROM PETCLINIC_CACHE_STATS
WHERE CACHE_NAME = 'owner-details';

SELECT JOB_NAME, STATE, NEXT_RUN_DATE
FROM USER_SCHEDULER_JOBS
WHERE JOB_NAME = 'PETCLINIC_CACHE_CLEANUP_OWNER_DETAILS';
```

Hits query Oracle's cache tables while avoiding the owner, pet, and visit queries.
Statistics update asynchronously and cleanup runs every 10 seconds. The Oracle profile
clears `owner-details` on startup when `CREATE_DROP` recreates the owner tables, since
new owners can reuse old IDs. With `schema-generate: NONE`, contexts using the same
database can share unexpired entries.

### Oracle semantic chunk retrieval

The Oracle profile also includes a retrieval-only vector search example based on Micronaut Data's [vector type support](https://github.com/micronaut-projects/micronaut-data/pull/3637). It seeds a small pet-care knowledge base, stores each chunk as a `FloatVector` in an Oracle `VECTOR(384, FLOAT32)` column, and uses the derived vector-search repository method with cosine distance.

Start the Oracle profile and open <http://localhost:8080/knowledge>. The demo uses vectors precomputed once with the all-MiniLM-L6-v2 model and checked into `src/main/resources/knowledge/pet-care-embeddings.tsv`; the runtime has no embedding model, ONNX Runtime, native tokenizer, LLM, or external API key. It returns ranked chunks with their source, topic, species, and distance. The HTTP API is:

```bash
curl -X POST http://localhost:8080/knowledge/search \
  -H "Content-Type: application/json" \
  -d '{"query":"What vaccinations does my puppy need?"}'
```

The vector service is intentionally an interface, making it straightforward to replace the checked-in catalog with another vector source while keeping Oracle retrieval unchanged. The sample query vectors are cataloged alongside the chunk vectors, so queries outside the demo catalog return no matches.

### Veterinarian ETags

Manage vets at `/vets` and specialities at `/vets/specialities`. Edit forms
submit JSON and display errors inline.

`Vet` uses Micronaut Data's `@GeneratedETag`. Send the returned ETag in an
`If-Match` header for `PUT /vets/{id}` and `DELETE /vets/{id}`; do not put it in
the request body. Create a vet with `POST /vets` and a JSON body containing
`firstName`, `lastName`, and `specialityIds`; creation does not require an ETag.
Create and update responses include the vet and its ETag; delete has no body and
returns 204. Missing and stale ETags return 428 and 412 respectively. Reload after
a conflict.

Oracle uses `SYS_ROW_ETAG`; other profiles define a local equivalent. The name
is arbitrary outside Oracle; it is shared so the single `@GeneratedETag`
mapping also resolves to Oracle's built-in function. The ETag includes a
SHA-256 hash of each veterinarian's sorted, comma-separated
speciality IDs, persisted in `VETS.SPECIALITIES_ETAG_HASH`. Assignment changes
update that hash with the links, so stale assignment updates are rejected.
Renaming a speciality does not change the veterinarian's ETag.
MySQL prerequisite: startup replaces `SYS_ROW_ETAG`, so the application database
user needs `CREATE ROUTINE` and `ALTER ROUTINE`. If binary logging is enabled, set
`log_bin_trust_function_creators=ON` or grant the required `SUPER` privilege;
startup fails if MySQL rejects function creation. Docker Compose and Test
Resources enable the trust setting for their local MySQL servers. Configure the
same prerequisite on external MySQL servers before starting the app.

### Oracle booking transactions: priority and sessionless holds

With the Oracle profile running, open <http://localhost:8080/oracle/transaction-priority>.
Sample data provides two appointments for transaction priority and two separate
appointments for sessionless holds. Each scenario has its own reset. Resetting one
leaves the other unchanged. The page lists available appointments in display order
without calendar or time-slot management.

1. Choose an available appointment and start **regular booking (LOW)**. It locks
   the row and pauses for 15 seconds to simulate checkout.
2. Start **emergency booking (HIGH)** during that pause. With the Docker settings,
   Oracle can roll back LOW after HIGH waits about 3 seconds, letting HIGH commit.
3. LOW reports the rollback when its pause ends and it tries to save again.
   The booked appointment disappears from the choices; retry with the remaining one.
   Without HIGH, LOW commits normally after its pause.

Each button sends an independent request to an `@OracleTransactional` method.
`SELECT … FOR UPDATE` acquires the lock; `save()` persists changes inside that
transaction, without committing it. `WAIT 10` limits lock acquisition to 10 seconds,
not how long the lock is held. Both transactions have a 30-second timeout.
The countdown is approximate; the pause is demo-only, not a production booking pattern.
The booking request is `POST /oracle/transaction-priority/book?appointmentId=ID&type=regular|emergency`.

Micronaut Data 5.2 translates Oracle's `ORA-63300` / `ORA-63302` errors into
`OracleTransactionPriorityException`, which the controller maps to HTTP 409 Conflict.
HIGH arriving before LOW locks the row, or too late to displace LOW, does not
demonstrate it. A timeout is not proof of priority rollback, and a committed
booking cannot be displaced.

[The Oracle startup script](docker/oracle/01-init-user.sql) sets
`PRIORITY_TXNS_MODE=ROLLBACK` and the HIGH/MEDIUM wait targets to 3 seconds.
To apply script changes to an existing container, restart it without deleting volumes:

```bash
docker compose --profile oracle restart oracle
docker compose --profile oracle logs oracle
```

Check for `Oracle Priority Transactions enabled`; unsupported images and setup
errors are reported in the startup logs.

Use one browser and a disposable database. **Reset makes priority-scenario appointments
available** and leaves sessionless appointments alone. The UI disables reset while its requests run.
Wait for bookings in any other tabs or clients to finish too. Reset uses plain
`@Transactional`, so it runs at Oracle's default HIGH priority. With priority
rollback enabled, a reset blocked by a LOW booking can cause Oracle to roll that
booking back after the configured 3-second HIGH wait target. Reset can also clear
a booking that commits while it waits for the row lock.

#### Sessionless appointment holds

On the same page, use **Hold an appointment, then confirm**:

1. Choose a sessionless appointment and select **Hold appointment**. The request
   returns after Oracle suspends the transaction, releasing the JDBC connection
   to Hikari. Oracle retains the uncommitted hold and its row lock.
2. Select **Refresh committed state**. The row still reads `AVAILABLE` because
   another transaction cannot see the uncommitted `HELD_FOR_CONFIRMATION` status.
   A competing hold waits for the row lock for up to ten seconds, then reports a conflict.
3. Within 60 seconds, select **Confirm booking** to resume the original transaction
   and commit `BOOKED_AFTER_CONFIRMATION`, or **Cancel hold** to resume it and roll
   back the original change. Both requests finish after the transaction completes.
4. Alternatively, abandon the hold. Oracle rolls it back after the 60-second
   suspension timeout, releasing the lock. A later completion reports that the
   transaction is unavailable; this can also mean it already completed.

The countdown is approximate. Refresh does not resume or extend the transaction.
Pending hold details are kept in `sessionStorage` so reloading the same tab, including
after a priority reset, preserves Confirm/Cancel. Closing the tab can lose the
handle; Oracle's timeout still releases the hold. Reset confirmed bookings resets
only completed sessionless bookings; pending holds must be cancelled or expire.

`OracleSessionlessBookingTransactionsService` uses `@OracleTransactional(sessionless = SUSPEND,
timeout = 60)` for Hold and `REQUIRES_SUSPENDED` for Confirm/Cancel. The booking service
creates explicit `OracleSessionlessTransactionPropagationOperations.withPropagation`
scopes, exports the encoded GTRID after suspension, and imports it on completion.
Controllers delegate to services; missing appointments, unavailable bookings, and
invalid transaction IDs are reported through checked domain exceptions. Transaction
boundaries roll back on checked failures before those errors reach the controller.
These are top-level transaction boundaries on an injected bean, outside any other
transaction, using default `REQUIRED` propagation. They are not combined with
`@OracleTransactional.Recoverable`. See the [Micronaut Data sessionless transaction documentation](https://micronaut-projects.github.io/micronaut-data/latest/guide/#oracleSessionlessTransactions).

The API base is `/oracle/transaction-priority/sessionless`:

- `POST /hold?appointmentId=ID`: 201 with `appointmentId`, `transactionId`,
  `holdSeconds`, outcome `HELD`, committed `databaseStatus`, and sessionless `appointments`.
- `POST /confirm` or `/cancel`: JSON body `{"appointmentId":ID,"transactionId":"..."}`;
  200 after completion, with outcome `CONFIRMED` or `CANCELLED` and no transaction ID.
- `GET /appointments`: committed sessionless appointment states.
- `POST /reset`: reset confirmed sessionless bookings and return their committed states.

Malformed input returns 400, missing/wrong-scenario appointments 404, and busy or
unavailable appointments/transactions 409. The encoded GTRID is an opaque bearer
handle for this anonymous local showcase: keep it out of URLs, logs, and shared
screenshots. This example does not add production booking authorization or recovery
for ambiguous completion responses. Refresh committed state before retrying a failed
completion. A short hold reduces connection use, but still retains a database row lock.

The existing Data 5.2.4, Oracle JDBC 23.26.3, and Oracle 23.26.x profile support this
example without new dependencies. The local profiles generate the `SCENARIO` column
with the schema. Persistent installations must add that non-null string column to
`APPOINTMENTS`, default existing rows to `PRIORITY`, and add their sessionless fixtures
before deploying; there is no automatic production migration. Oracle-specific
HTTP integration tests cover suspension, pool release with one connection,
confirmation, cancellation, expiry, contention, fixture isolation, and localization.

### Owner care summary export with generated records

The owner details page exports contact details, pets, and visits as JSON on
H2, MySQL, PostgreSQL, and Oracle. Normal builds generate the `OwnerCareSummary`
record from [`src/main/resources/jsonschema/owner-care-summary.schema.json`](src/main/resources/jsonschema/owner-care-summary.schema.json),
so compilation does not need a database. Exports use the same owner, pet, and
visit data on every database.

Choose **Export care summary** on an owner's page, or use:

```bash
curl -fOJ "http://localhost:8080/owners/1/care-summary"
```

Replace `1` with the ID from the owner's page. The response downloads as
`owner-{ownerId}-care-summary.json`.

For optional Oracle discovery, connect to a database containing
`PETCLINIC.OWNER_CARE_DV`. Export its connection settings in the terminal used
for discovery (local Compose example):

```bash
export DATASOURCES_DEFAULT_URL='jdbc:oracle:thin:@localhost:1521/FREEPDB1'
export DATASOURCES_DEFAULT_USERNAME=petclinic
export DATASOURCES_DEFAULT_PASSWORD=petclinic
export DATASOURCES_DEFAULT_DRIVER_CLASS_NAME=oracle.jdbc.OracleDriver
```

The driver-class setting prevents Test Resources from starting an unused Oracle
container during application initialization.

If the view already exists, run discovery directly with either build tool:

```bash
./gradlew -PoracleSchemaDiscovery generateFromJsonSchemaSources
# Or Maven
./mvnw -PoracleSchemaDiscovery io.micronaut.jsonschema:micronaut-json-schema-maven-plugin:2.3.1:generate-from-json-schema-sources
```

Gradle does not read connection settings from your application's IDE run configuration.
Discovery writes a separate schema and model under `build/` or `target/` for
inspection. It uses the existing database without Test Resources. The exporter
always uses the resource schema; compilation never starts the app or changes
the database.

If the view is missing, initialize a **disposable demo database** first. Follow
the `.env` preparation steps in [Oracle setup](#oracle) and export the connection
settings above. PetClinic's `@JsonView` mapping creates the view at startup;
`CREATE_DROP` recreates the mapped tables and view on each startup. Start Compose,
then initialize with either build tool:

```bash
docker-compose --profile oracle up -d oracle
MICRONAUT_ENVIRONMENTS=oracle ./gradlew run
# Or Maven
MICRONAUT_ENVIRONMENTS=oracle ./mvnw -Dmicronaut.environments=oracle mn:run
```

After startup succeeds, stop the app with Ctrl+C and keep Oracle running.
The schema remains available; run the discovery commands above.

### Oracle JSON duality showcase

In the `oracle` environment, open an owner and select the **Owner Care Record** tab
(for example, <http://localhost:8080/owners/1?tab=care-record> to open it
directly). The owner document API is available at `/owners/{ownerId}/care-record`.
View that owner, their pets, and visit history together as one JSON document.
Edit existing owner, pet, or visit details and save; the changes also appear in Petclinic's
regular forms. If the record changed since it was loaded, saving reports a
conflict so you can reload the latest version. Adding or removing pets and
visits is not supported in this showcase.

### Oracle owner loyalty points (lock-free reservations)

The `oracle` profile adds a loyalty card to owner details. Create an owner and
pet, then add four visits: each new visit earns 25 points. Select **Redeem 100
points** to issue a `PET_CARE_REWARD` voucher. Visit edits earn no additional
points, and historical visits are not backfilled. The feature is disabled in
`oracle-deepsec` and non-Oracle profiles.

The separate loyalty account uses Micronaut Data's `@Reservable` delta operations.
Oracle applies the deltas at commit and prevents overspending with a nonnegative
balance constraint. Visit creation and its credit commit together; redemption
commits the debit and voucher together.
See [Micronaut Data's reservable columns documentation](https://micronaut-projects.github.io/micronaut-data/latest/guide/#sqlReservable)
and the [Oracle Lock-Free Reservation guide](https://guides.micronaut.io/micronaut-data-oracle-lockfree-reservation-gradle-java/)
for details.

- `GET /owners/{ownerId}/loyalty`: balance and ten newest vouchers.
- `POST /owners/{ownerId}/loyalty/redemptions`: redeem 100 points; returns 201,
  or 409 for insufficient points.

The local profile uses `CREATE_DROP`. Persistent installations need additive DDL
for the account and voucher tables; no loyalty migration is included.
An existing owner's next new visit creates a missing account; until then,
owner details remain available without the loyalty card.
See [OracleOwnerLoyaltyIntegrationTest](src/test/java/io/micronaut/samples/petclinic/service/OracleOwnerLoyaltyIntegrationTest.java)
for concurrency, rollback, schema, and localization coverage.

### Clinic service offering upsert

The application also demonstrates Micronaut Data's `@Upsert` feature.

Each clinic has its own service catalog at `/clinics/{clinicId}/services`. From the clinic search results, click **Services**, or open the first sample clinic directly at <http://localhost:8080/clinics/1/services>.

The sample-data loader seeds a curated catalog for every clinic, with offerings tailored to its neighborhood and patient profile. For example, Downtown Madison starts with `WELLNESS_CHECK`, `SENIOR_PET_SCREENING`, `SAME_DAY_SICK_VISIT`, and `DENTAL_SPARKLE`, while Capitol Square starts with `RABIES_EXPRESS`, `APARTMENT_PET_BEHAVIOR`, and `PUPPY_SOCIAL_START`.

To demonstrate the behavior:

1. Create an offering with a code such as `WELLNESS_CHECK`.
2. Submit the same code again with a different price, duration, or description. The existing offering for that clinic is updated rather than duplicated.
3. Open another clinic, such as `/clinics/2/services`, and create `WELLNESS_CHECK` there. It is a separate offering because the catalog key is derived from that clinic and the local service code.

The same flow is available over HTTP:

```bash
curl -X POST http://localhost:8080/clinics/1/services \
  -H "Content-Type: application/json" \
  -d '{"serviceCode":"WELLNESS_CHECK","name":"Wellness check","description":"Annual check","price":45.00,"durationMinutes":30}'

curl -X POST http://localhost:8080/clinics/1/services \
  -H "Content-Type: application/json" \
  -d '{"serviceCode":"WELLNESS_CHECK","name":"Extended wellness check","description":"Includes screening","price":65.00,"durationMinutes":45}'
```

The implementation is explicit: `ClinicServiceOffering` has a generated id and a many-to-one `Clinic` relationship; `Clinic` exposes the inverse one-to-many `serviceOfferings` collection. `ClinicServiceOfferingRepository.upsert` declares `@Upsert(conflictsOn = {"clinic", "serviceCode"})`, so the generated clinic id and clinic-local service code identify the row to update. The entity also declares the clinic/code uniqueness constraint. The H2, PostgreSQL, MySQL, and Oracle repository adapters exercise the dialect-specific SQL generated by Micronaut Data
---

## Troubleshooting

### Application won't start with Oracle/MySQL/PostgreSQL

Make sure the database is running before starting the app. With docker-compose, this is handled automatically. If running manually:

```bash
# Start database first
docker-compose --profile oracle up -d oracle
docker-compose --profile mysql up -d mysql
docker-compose --profile postgres up -d postgres

# Wait for database to be ready (longer for Oracle, 10s for MySQL/PostgreSQL)
export MICRONAUT_ENVIRONMENTS=oracle  # or mysql, postgres

# Maven
./mvnw mn:run

# Gradle alternative
./gradlew run
```

### Oracle-specific issues

**Image architecture mismatch:** Set `ORACLE_IMAGE` in `.env` to a compatible
full Oracle AI Database 26ai Free image built for your host architecture. The
Compose setup expects the full image's TCPS configuration and
`/opt/oracle/scripts/startup` support; changing to an image with a different
startup layout also requires adapting the mounts and initialization scripts.

**Oracle takes long to start:** Oracle Free needs 2-3 minutes on first startup. The healthcheck waits for it automatically.

### Port 8080 already in use

```bash
# Find what's using the port
lsof -i :8080

# Kill it or use a different port
export MICRONAUT_SERVER_PORT=8081

# Maven
./mvnw mn:run

# Gradle alternative
./gradlew run
```

### Database connection errors

Check your `application-{database}.yml` file has the correct:

- URL
- Username
- Password

---

## Links

- [Micronaut Documentation](https://docs.micronaut.io)
