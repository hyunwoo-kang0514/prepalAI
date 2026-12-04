<!-- AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang. -->

# PrepPal client

PrepPal is the client program for the StudyMate service. It lives in this folder as its own
Maven project and is independent of the service in `../study-mate`:

- it does not depend on or import any service code, and never touches the service's database;
- it talks to the service only through the documented HTTP API (see the main README, "API Reference");
- the service location is configuration (`STUDYMATE_BASE_URL`), so the client works with any
  service that implements the same endpoints.

> Status: work in progress. This first part is `studymate-client-core`, the layer every PrepPal
> front end builds on. The chat front end will be added as a second module.

## Modules

| Module | What it does |
|---|---|
| `studymate-client-core` | Plain-Java wrapper around the StudyMate API (JDK HTTP client + Jackson). No UI, no AI. |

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

## AI documentation

The code in this folder was written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) and
reviewed by Hyunwoo Kang. Every AI-generated file says so in its header comment.
