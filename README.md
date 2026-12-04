<!-- AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang. -->

# PrepPal client

PrepPal is the client program for the StudyMate service. It lives in this folder as its own
Maven project and is independent of the service in `../study-mate`:

- it does not depend on or import any service code, and never touches the service's database;
- it talks to the service only through the documented HTTP API (see the main README, "API Reference");
- the service location is configuration (`STUDYMATE_BASE_URL`), so the client works with any
  service that implements the same endpoints.

> Status: work in progress. `studymate-client-core` is the layer every PrepPal front end builds on;
> `preppal-app` is the web app (study-group tab done, AI chat tab still a placeholder).

## Modules

| Module | What it does |
|---|---|
| `studymate-client-core` | Plain-Java wrapper around the StudyMate API (JDK HTTP client + Jackson). No UI, no AI. |
| `preppal-app` | Spring Boot web app on port 8081: a single-page UI plus the `/groups` backend that calls the wrapper. |

Inside `studymate-client-core`:

| Class | Role |
|---|---|
| `StudyMateApi` | One method per endpoint. Stateless: every authenticated call takes the API key. |
| `http.HttpStudyMateApi` | The HTTP implementation. Turns non-2xx answers into `StudyMateApiException` with a readable message. |
| `http.ApiPaths` | All endpoint paths in one place (the preference path is configurable). |
| `session.StudyMateSession` | The account of this client instance's user: remembers the API key and joined groups, checks input before sending it. Front ends call this class. |
| `session.ClientStateStore` | Saves that state as JSON (`~/.preppal/state.json` by default). |
| `session.ClientConfig` | Reads the settings below from environment variables. |

## Configuration

| Variable | Default | Meaning |
|---|---|---|
| `STUDYMATE_BASE_URL` | `http://localhost:8080` | Where the service runs. Set it to the cloud URL to use the deployed service. |
| `STUDYMATE_PREFERENCES_PATH` | `/api/` | Preference path. Create (`POST`) uses it exactly as given; read/update use it plus `/{id}`. The service creates at `POST /api/` (`POST /api` is 404), hence the slash. Use `/api/preferences` if the service moves them. |
| `PREPPAL_HOME` | `~/.preppal` | Folder for this instance's state file. |

## How the service tells client instances apart

Each client instance registers its user once (`POST /api/students`) and saves the returned API
key in its own state file. Every later request carries that key in the `X-API-KEY` header, and
the service identifies the student, and therefore the instance, by the key. Instances on
different laptops have different state files and keys. To run two instances on one machine,
give each its own `PREPPAL_HOME`.

The service has no "list my groups" endpoint, so each instance also keeps the ids of the groups
its user joined or created through it.

## Build and test

Requires Java 17+ and Maven.

```bash
cd client
mvn test
```

The tests run against `FakeStudyMateServer`, an in-memory HTTP test double that follows the
documented API contract, so they need neither the real service nor a database.

`RealServerSmokeTest` runs the same wrapper against a running service (register, preference,
create, find, join, leave, and the error statuses). It is skipped unless you point it at one:

```bash
STUDYMATE_IT_URL=http://localhost:8080 mvn -pl studymate-client-core test -Dtest=RealServerSmokeTest
```

It writes to the service's database; all its ids, courses and group names start with `test-`.

## Running the app

```bash
cd client
mvn -q -DskipTests package
STUDYMATE_BASE_URL=http://localhost:8080 java -jar preppal-app/target/preppal-app-0.0.1-SNAPSHOT.jar
# open http://localhost:8081
```

Or, without building a jar each time: install the modules once, then let Spring Boot compile and
run the app. Run `mvn install` again only after changing `studymate-client-core`.

```bash
cd client
mvn -q install -DskipTests                      # once (puts the core module in ~/.m2)
STUDYMATE_BASE_URL=http://localhost:8080 mvn -pl preppal-app spring-boot:run
```

- The StudyMate service must be running at `STUDYMATE_BASE_URL`.
- The jar is only rebuilt by `mvn package`. Restarting an old jar serves the old page.
- To try it as a throwaway user without touching your own `~/.preppal/state.json`, add
  `PREPPAL_HOME=$(mktemp -d)` in front of the command.
- `ANTHROPIC_API_KEY` is not needed yet: the app starts without it because the chat does not call
  the model. Once the chat is implemented, export your own key in the shell; never commit it.
  The tests set a fake key (`spring.ai.anthropic.api-key=test-not-a-real-key`) themselves.

### Backend endpoints (`preppal-app`)

The browser calls only these. The StudyMate API key stays in the backend's state file and is never
part of a response. Errors are always `{"error": "..."}`.

| Endpoint | Controller/Service method | Wrapper call |
|---|---|---|
| `POST /groups/register` | `register` | `session.register` |
| `GET /groups/me` | `me` | `session.state` (without the API key) |
| `POST /groups/find` | `findCompatibleGroups` | `session.savePreference`, then `session.findGroups` |
| `POST /groups` | `createStudyGroup` | `session.createGroup` |
| `POST /groups/{groupId}/join` | `joinStudyGroup` | `session.join` |
| `POST /groups/{groupId}/leave` | `leaveStudyGroup` | `session.leave` |
| `GET /groups/mine` | `myGroups` | `session.joinedGroupIds` |
| `GET /groups/styles` | `studyStyles` | none: the fixed choices `collaborative`, `focused`, `independent` |

Study styles are limited to those three values (find and create reject anything else with 400),
because StudyMate matches styles by exact string.

Error statuses: the StudyMate status is passed through (502 if the service cannot be reached),
invalid input is 400, "not registered yet" / "already registered" is 409.

## AI documentation

The code in this folder was written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) and
Claude Code (Anthropic), and reviewed by Hyunwoo Kang. Every AI-generated file says so in its
header comment.
