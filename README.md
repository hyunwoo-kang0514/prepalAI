<!-- AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang. -->

# PrepPal

PrepPal is a web app that helps students prepare for exams. It has two tabs:

| Tab | What it does | Status |
|---|---|---|
| **Study Groups** | Register, search for compatible study groups, start a new group, join and leave groups. Uses our team's **StudyMate API**. | Done |
| **AI Chat** | An AI exam tutor (Claude Haiku 5.5 through Spring AI): explains step by step with short examples and ends with a quick check question. Remembers the conversation. | Done |

PrepPal is a **client of the StudyMate service** ([team repository](https://github.com/hyunwoo-kang0514/COMSW4156-TeamProject)).
It is a separate project: it does not import any service code, never touches the service's
database, and talks to the service only through its documented HTTP API. The service location
is configuration, so PrepPal works with any deployment that implements the same API.

**Design rule:** the AI never changes StudyMate data. Every call that registers, joins, leaves or
creates goes through a form and a button in the UI, then the PrepPal backend, then the API
wrapper. The tutor's only StudyMate call is a read of the student's saved preference, to know
which course they study. The browser never sees the StudyMate or Anthropic API key.

---

## Contents

1. [Quick start](#1-quick-start)
2. [Using the app](#2-using-the-app)
3. [Configuration](#3-configuration)
4. [Running several client instances](#4-running-several-client-instances)
5. [Architecture](#5-architecture)
6. [Backend API (`/groups`)](#6-backend-api-groups)
7. [Testing](#7-testing)
8. [Code quality: style, static analysis, coverage, CI](#8-code-quality-style-static-analysis-coverage-ci)
9. [Known limitations](#9-known-limitations)
10. [Project structure](#10-project-structure)
11. [Third-party code and libraries](#11-third-party-code-and-libraries)
12. [AI documentation](#12-ai-documentation)

---

## 1. Quick start

**You need:** Java 17 or newer, a running StudyMate service, and an Anthropic API key for the AI
tutor. Maven is optional because the repository includes the Maven Wrapper (`./mvnw`, or
`mvnw.cmd` on Windows).

**1. Start the StudyMate service** (in the team repository, see its README "Build, Run and
Test"). By default it listens on `http://localhost:8080`. Check it:

```bash
curl http://localhost:8080/api/health        # -> StudyMate API is running
```

**2. Build PrepPal and start it** (port 8081):

```bash
git clone https://github.com/hyunwoo-kang0514/prepalAI.git
cd prepalAI
./mvnw -q install -DskipTests                 # once: builds both modules
export ANTHROPIC_API_KEY=sk-ant-...            # your own key; never commit it
STUDYMATE_BASE_URL=http://localhost:8080 ./mvnw -pl preppal-app spring-boot:run
```

**3. Open <http://localhost:8081>**: **AI Chat** for the tutor, **Study Groups** for groups.

Notes:
- Run `./mvnw -q install -DskipTests` again only after changing `studymate-client-core`.
  Changes in `preppal-app` (Java or `index.html`) are picked up by `spring-boot:run` directly.
- To build a standalone jar instead: `./mvnw -q -DskipTests package`, then
  `java -jar preppal-app/target/preppal-app-0.0.1-SNAPSHOT.jar`. A jar is only rebuilt by
  `package`; restarting an old jar serves the old page.
- **Try it as a throwaway user:** put `PREPPAL_HOME=$(mktemp -d)` in front of the run command.
  PrepPal then keeps its account in a temporary folder instead of `~/.preppal`
  (see [Configuration](#3-configuration)).
- Without `ANTHROPIC_API_KEY` the app still starts and **Study Groups** works fully; the tutor
  then answers every message with *"The AI tutor is not set up: start PrepPal with a valid
  ANTHROPIC_API_KEY."* The key is read from the environment only and never committed.
- The StudyMate database is shared. Please start test student ids and group names with `test-`.

---

## 2. Using the app

### AI Chat (tutor)

Open <http://localhost:8081> → **AI Chat** tab.

| What you do | What you should see |
|---|---|
| Click a suggestion, or type a question and press **Enter** (Shift+Enter for a new line, up to 1000 characters) | Your message on the right, *Thinking…*, then the tutor's answer on the left with headings, lists and code formatted. Answers end with a quick check question. |
| Ask a follow-up | The tutor remembers the conversation. |
| Reload the page | The conversation is still there (it is kept by the backend). |
| **New conversation** | The conversation is cleared. |
| Ask about study groups | The tutor points you to the Study Groups tab; it cannot join or create groups. |
| Ask something unrelated to studying | The tutor politely declines. |

- If you registered and searched for groups, the tutor knows your course (from your saved
  StudyMate preference) and mentions it.
- If the AI call fails, a red message explains why (no API key, busy, no internet) and your
  question goes back into the input box so you can send it again.
- A long answer that hits the token limit ends with *"My answer was cut off here. Ask me to
  continue."*

### Study Groups

Open <http://localhost:8081> → **Study Groups** tab.

| Step | What you do | What you should see |
|---|---|---|
| 1. Register | Fill in Student ID, Name, Email, School, Major, Year → **Register**. Shown only the first time. | Header shows **Registered as &lt;id&gt;**; the forms below appear. |
| 2. Set your conditions | Course, meeting mode (Online / In person / Hybrid), group size (2+), one or more weekly times (**+ Add time**), and one or more study styles (click the chips). | – |
| 3. Find groups | **Find groups** | Up to three matching groups, best first, each with members `n/max`, mode, times and style tags. If none match: *"No matching groups yet. Start one above."* |
| 4. Start a group | Type a name under **Start a new group** → **Create group**. Works whether or not the search found anything. | You are the first member; the group appears as **Joined** and under **My groups**. Group size is the maximum number of members. |
| 5. Join | **Join** on a result card. | Card changes to **Joined**, member count goes up, group added to **My groups**. Joining twice changes nothing. |
| 6. Leave | **Leave** next to a group in **My groups**. | Group removed from **My groups**; member count goes down. Leaving twice changes nothing. |

- **Study styles are fixed choices:** `collaborative`, `focused`, `independent`. StudyMate matches
  styles by exact string, so free text ("Focused", "focus") would silently miss groups. These are
  the values the StudyMate team uses, and its matching code assumes three styles.
- **Messages** appear at the bottom of the page: green for success, red for errors. Error text
  comes from the backend (`{"error": "..."}`), for example *"Group size must be 2 or more."* or
  *"joinGroup failed (HTTP 400): ... the group does not exist or is already full"*.
- **How matching works** (StudyMate): candidates are recruiting, not-full groups at your school
  with the same course and meeting mode; they are ranked by group size, shared styles and
  overlapping time. Searching saves your conditions as your StudyMate study preference.

---

## 3. Configuration

All settings are environment variables, so the client can point at another deployment without
code changes.

| Variable | Default | Meaning |
|---|---|---|
| `STUDYMATE_BASE_URL` | `http://localhost:8080` | Where the StudyMate service runs. Set it to the cloud URL to use the deployed service. |
| `STUDYMATE_PREFERENCES_PATH` | `/api/` | Preference path. Create (`POST`) uses it exactly as given; read/update use it plus `/{id}`. The service creates at `POST /api/` (`POST /api` is 404), hence the slash. Use `/api/preferences` if the service moves them. |
| `PREPPAL_HOME` | `~/.preppal` | Folder for this instance's state file (`state.json`: the StudyMate API key and joined group ids). |
| `ANTHROPIC_API_KEY` | – | Anthropic API key for the AI tutor. Without it the tutor reports that it is not set up. |
| `spring.ai.anthropic.chat.options.model` | `claude-haiku-5-5` | Tutor model (`application.properties`). |
| `spring.ai.anthropic.chat.options.max-tokens` | `1024` | Maximum length of one tutor answer (`application.properties`). |
| `server.port` (Spring) | `8081` | Change with `--server.port=...`, e.g. `-Dspring-boot.run.arguments=--server.port=8082`. |

---

## 4. Running several client instances

**How the service tells clients apart.** Each PrepPal instance registers its user once
(`POST /api/students`) and stores the returned API key in its own state file
(`$PREPPAL_HOME/state.json`). Every later request carries that key in the `X-API-KEY` header,
and StudyMate identifies the student, and therefore the instance, by the key. A key can only act
for its own student (the service answers `403` otherwise). Instances on different laptops have
different state files and keys.

**Two instances on one machine** (two students at once): build the jar once, then start it twice
with its own `PREPPAL_HOME` and port each.

```bash
./mvnw -q -DskipTests package

# terminal 1: student A on http://localhost:8081
PREPPAL_HOME=/tmp/preppal-a STUDYMATE_BASE_URL=http://localhost:8080 \
  java -jar preppal-app/target/preppal-app-0.0.1-SNAPSHOT.jar

# terminal 2: student B on http://localhost:8082
PREPPAL_HOME=/tmp/preppal-b STUDYMATE_BASE_URL=http://localhost:8080 \
  java -jar preppal-app/target/preppal-app-0.0.1-SNAPSHOT.jar --server.port=8082
```

Register A and B with different student ids. Let A create a group, then on B use the same course,
mode and a shared style, find the group and join it: B's card shows `2/max members`, and A sees
the new count on the next search.

The service has no "list my groups" endpoint, so each instance remembers the ids of groups its
user joined or created through it.

---

## 5. Architecture

```
Browser (static/index.html, vanilla JS)
   │  fetch /groups/... and /tutor/...   (no API key ever reaches the browser)
   ▼
preppal-app (Spring Boot, port 8081)
   GroupController   HTTP only: maps URLs to service calls, no try/catch
   GroupService      app logic: form → wrapper call → browser DTO; style validation
   ChatController    HTTP only: /tutor/chat, /tutor/history, /tutor/reset
   ChatService       tutor: system prompt + course context + conversation memory
                     → Spring AI ChatClient → Anthropic Messages API (Claude Haiku 5.5)
   ErrorHandler      every error → {"error": "..."} with a matching status
   │
   ▼
studymate-client-core (plain Java 17 + Jackson, no Spring, no AI)
   StudyMateSession  this instance's user: API key, joined groups, input checks
   HttpStudyMateApi  one method per StudyMate endpoint, JDK HttpClient
   ClientStateStore  $PREPPAL_HOME/state.json
   │  HTTP + X-API-KEY
   ▼
StudyMate service (team repository)
```

| Module | Contents |
|---|---|
| `studymate-client-core` | Reusable wrapper around the StudyMate API. Any front end (this web app, a CLI, a bot) can use it. `StudyMateApi` (interface, one method per endpoint), `http.HttpStudyMateApi` (implementation; non-2xx → `StudyMateApiException` with a readable message), `http.ApiPaths` (all paths in one place), `session.StudyMateSession` (the only class front ends call), `session.ClientStateStore`, `session.ClientConfig`, `model.*` (records). |
| `preppal-app` | Web app: `controller.GroupController`, `controller.ErrorHandler`, `service.GroupService`, `service.StudyStyles`, `config.AppConfig` (creates the session bean), `dto.*` (request/response records, none contains an API key), `static/index.html`. AI tutor: `controller.ChatController`, `service.ChatService`, `service.TutorUnavailableException`. |

Method names are the same in each layer, for example `joinStudyGroup` in the controller and the
service, which calls `session.join`.

---

## 6. Backend API (`/groups`, `/tutor`)

These are the only endpoints the browser calls. Errors are always JSON `{"error": "..."}`.

**AI tutor**

| Endpoint | Body / result |
|---|---|
| `POST /tutor/chat` | `{"message": "What is recursion?"}` → `200 {"response": "..."}`. `400` if the message is empty or longer than 1000 characters; `502` if the AI call fails (no key, rate limit, network), with the reason in `error`. |
| `GET /tutor/history` | `200 [{"role": "user" \| "tutor", "text": "..."}]`, oldest first |
| `POST /tutor/reset` | `204`; starts a new conversation |

**Study groups**

| Endpoint | Controller / Service method | Wrapper call | Success |
|---|---|---|---|
| `POST /groups/register` | `register` | `session.register` | `201` student (no API key) |
| `GET /groups/me` | `me` | `session.state` | `200` `{"registered", "studentDbId", "studentId", "joinedGroupIds"}` (no API key) |
| `GET /groups/styles` | `studyStyles` | – | `200` `["collaborative", "focused", "independent"]` |
| `POST /groups/find` | `findCompatibleGroups` | `session.savePreference`, then `session.findGroups` | `200` list of up to 3 groups |
| `POST /groups` | `createStudyGroup` | `session.createGroup` | `201` group |
| `POST /groups/{groupId}/join` | `joinStudyGroup` | `session.join` | `200` group |
| `POST /groups/{groupId}/leave` | `leaveStudyGroup` | `session.leave` | `200` group |
| `GET /groups/mine` | `myGroups` | `session.joinedGroupIds` | `200` `{"groupIds": [...]}` |

Request bodies:

```jsonc
// POST /groups/register
{"studentId": "test-ab1234", "name": "Ann", "email": "ann@example.com",
 "school": "Columbia", "major": "CS", "year": 3}

// POST /groups/find
{"course": "COMS4156", "meetingMode": "ONLINE", "groupSize": 4,
 "studyStyles": ["collaborative", "focused"],
 "times": [{"day": "MONDAY", "startTime": "14:00", "endTime": "16:00"}]}

// POST /groups
{"name": "test-midterm-prep", "course": "COMS4156", "meetingMode": "ONLINE", "maxMembers": 4,
 "studyStyles": ["collaborative"],
 "times": [{"day": "MONDAY", "startTime": "14:00", "endTime": "16:00"}]}
```

A group in a response: `{"groupId", "name", "course", "school", "numMembers", "maxMembers",
"meetingMode", "schedules", "studyStyles", "recruiting"}`.

Error statuses:

| Status | When |
|---|---|
| `400` | Invalid input: missing field, group size < 2, a time slot that ends before it starts, an unknown meeting mode or study style, malformed JSON, non-numeric `groupId`. Also StudyMate's own 400s, e.g. joining a full or missing group. |
| `409` | Not registered yet, or this instance is already registered. |
| StudyMate's status | Other StudyMate errors are passed through (`401`, `403`, `404`, `500`, ...). |
| `502` | StudyMate could not be reached. |

Try it with curl (PrepPal running on 8081):

```bash
curl -s -X POST localhost:8081/groups/register -H 'Content-Type: application/json' \
  -d '{"studentId":"test-ab1234","name":"Ann","email":"ann@example.com","school":"Columbia","major":"CS","year":3}'
curl -s localhost:8081/groups/me
curl -s -X POST localhost:8081/groups/find -H 'Content-Type: application/json' \
  -d '{"course":"test-COMS4156","meetingMode":"ONLINE","groupSize":4,"studyStyles":["focused"],"times":[{"day":"MONDAY","startTime":"14:00","endTime":"16:00"}]}'
curl -s -X POST localhost:8081/groups -H 'Content-Type: application/json' \
  -d '{"name":"test-group","course":"test-COMS4156","meetingMode":"ONLINE","maxMembers":4,"studyStyles":["focused"],"times":[{"day":"MONDAY","startTime":"14:00","endTime":"16:00"}]}'
curl -s -X POST localhost:8081/groups/1/join
curl -s localhost:8081/groups/mine
curl -s -X POST localhost:8081/groups/1/leave
```

---

## 7. Testing

```bash
./mvnw test        # all unit and controller tests (no service or database needed)
./mvnw verify      # tests + Checkstyle + PMD + JaCoCo coverage report
```

| Test class | What it checks | Tests | Test doubles |
|---|---|---:|---|
| `core: HttpStudyMateApiTest` | Paths, headers, bodies, status handling and error messages of every endpoint, including the preference paths verified against the real service | 14 | `FakeStudyMateServer` (in-memory HTTP server following the API contract) |
| `core: StudyMateSessionTest` | Registration, saved state, preference create-or-update, join/leave bookkeeping, input validation, two instances as two students | 9 | `FakeStudyMateServer`, temp state files |
| `core: ModelAndConfigTest` | Meeting-mode parsing, time slots, JSON time format, environment configuration | 6 | none |
| `core: RealServerSmokeTest` | Full flow against a **running** StudyMate (register → preference → create → find → join twice → leave twice) and its error statuses (409, 400, 401, 404) | 2 | none; skipped unless `STUDYMATE_IT_URL` is set |
| `app: GroupServiceTest` | Each service method calls the wrapper with the right values and order (`savePreference` before `findGroups`), style normalization and rejection, no API key in results | 14 | Mockito mock of `StudyMateSession` |
| `app: GroupControllerTest` | URL, method, JSON in/out of every endpoint; every error status and the `{"error"}` format; no `apiKey` in register/me responses | 15 | MockMvc, `GroupService` mocked |
| `app: ChatServiceTest` | The real Spring AI `ChatClient` and memory advisor: tutor rules in the system prompt, course context added only when a preference exists (and skipped if StudyMate is down), earlier messages sent again, history, reset, cut-off notice, failed questions removed from memory, model errors | 11 | fake `ChatModel` that records prompts; Mockito session |
| `app: ChatControllerTest` | `/tutor` JSON in/out, empty / missing / too-long messages rejected before the model, 1000 characters accepted, 502 `{"error"}` on model failure, history, reset | 6 | MockMvc, `ChatService` mocked |
| `app: PreppalAppApplicationTests` | The whole Spring context starts | 1 | session mocked, fake Anthropic key |

**Against the real service:**

```bash
STUDYMATE_IT_URL=http://localhost:8080 ./mvnw -pl studymate-client-core test -Dtest=RealServerSmokeTest
```

It writes to the service's database; all its ids, courses and group names start with `test-`,
and its state files go to a temporary folder.

**Manual end-to-end check** (StudyMate on 8080, PrepPal on 8081 with a fresh `PREPPAL_HOME`).
Last run on 2026-12-04 against the real service, all passed. The clicks were scripted in
headless Chrome (DevTools protocol) and checked on screenshots:

| # | Action | Expected |
|---|---|---|
| 1 | Open the page | Registration form only |
| 2 | Register `test-…` | "Registered as test-…" in the header |
| 3 | Deselect all styles → Find groups | Red: "Choose at least one study style." |
| 4 | New course name, two styles → Find groups | "No matching groups yet" |
| 5 | Enter a name → Create group | Card shows **Joined**; group in My groups |
| 6 | Another student creates a group with the same conditions → Find groups | Both groups listed; the other one has **Join** |
| 7 | Join | **Joined**, `2/4 members`, added to My groups |
| 8 | Leave it in My groups | Removed from My groups |

**AI tutor check** (same day, scripted headless Chrome). The model was replaced by a local
stand-in for the Messages API (`--spring.ai.anthropic.base-url=...`) so the requests PrepPal sends
could be inspected; StudyMate was the real service.

| # | Action | Expected |
|---|---|---|
| 1 | Open AI Chat | Greeting and three suggestions |
| 2 | Type a question, press Enter | *Thinking…*, then the answer with heading, list, bold and code formatted |
| 3 | Inspect the request sent to the model | `model: claude-haiku-5-5`, `max_tokens: 1024`, the system prompt, the question; no sampling parameters |
| 4 | Ask a second question | The request also carries the first question and answer |
| 5 | Register, search groups, then chat | System prompt ends with *"The student is currently studying &lt;course&gt;."* |
| 6 | Reload the page | Conversation still shown |
| 7 | Stop the AI service, send a message | Red *"The AI tutor cannot reach the AI service…"*; the question goes back into the input and is not kept in the conversation |
| 8 | New conversation | Greeting again |

Answers from the real Claude model have not been checked in this repository's tests (they need
an API key); run the app with your key and try the steps above.

---

## 8. Code quality: style, static analysis, coverage, CI

Both modules use the same gates as the StudyMate service. All run in `./mvnw verify`, and the
build fails on any finding:

| Tool | Configuration | Result (2026-12-04) |
|---|---|---|
| Checkstyle | Google Java Style (`google_checks.xml`), every warning is a violation, test code included | 0 violations |
| PMD | maven-pmd-plugin default rules | 0 violations |
| JaCoCo | report in `*/target/site/jacoco/index.html` | core: 89% lines, 70% branches; app: 96% lines, 75% branches |

**Continuous integration:** GitHub Actions (`.github/workflows/ci.yml`) runs `./mvnw -B verify`
on every push and pull request to `main`, on Java 17, and uploads the test, coverage, Checkstyle
and PMD reports as a build artifact. The real-service smoke test is skipped in CI because it
needs a running StudyMate service; run it locally as shown in [Testing](#7-testing).

---

## 9. Known limitations

- **The tutor's conversation is kept in memory** (last 20 messages, one conversation per running
  instance). Restarting PrepPal starts a new conversation.
- **Answer length:** `max-tokens` is 1024. Claude Haiku 5.5 thinks before answering by default
  and that thinking counts toward the limit, so long answers can be cut off (PrepPal then says
  so). Raise `spring.ai.anthropic.chat.options.max-tokens` if this happens often.
- **My groups** shows groups joined or created through this instance. The service has no "list
  my groups" or "get group" endpoint, so groups joined elsewhere are not shown, and names are
  shown only for groups seen during the current page session (otherwise `Group #id`).
- **Empty groups stay.** When the last member leaves, StudyMate keeps the group (team design),
  so an empty group can still appear in search results until someone joins it again.
- Groups created before the fixed style list may have other styles (e.g. `discussion`); they
  are shown as-is but match the fixed styles less well.

---

## 10. Project structure

```
prepalAI/
├── pom.xml                      parent build (modules below)
├── mvnw, mvnw.cmd, .mvn/        Maven Wrapper
├── .github/workflows/ci.yml     CI: ./mvnw verify
├── studymate-client-core/       StudyMate API wrapper (plain Java)
│   └── src/main/java/com/preppal/studymate/
│       ├── StudyMateApi.java, StudyMateApiException.java
│       ├── http/                HttpStudyMateApi, ApiPaths, Json
│       ├── model/               request/response records, MeetingMode, TimeSlot
│       └── session/             StudyMateSession, ClientState(Store), ClientConfig
└── preppal-app/                 Spring Boot web app
    └── src/main/
        ├── java/com/preppal/app/
        │   ├── config/          AppConfig
        │   ├── controller/      GroupController, ChatController, ErrorHandler
        │   ├── service/         GroupService, StudyStyles, ChatService, TutorUnavailableException
        │   └── dto/             request/response records
        └── resources/
            ├── application.properties   port 8081
            └── static/index.html        the whole UI
```

---

## 11. Third-party code and libraries

No third-party source code is copied into this repository. Libraries are declared in the
`pom.xml` files and downloaded from Maven Central at build time: Spring Boot 4.2 (web MVC,
test), Spring AI 2.1 (Anthropic starter for the tutor; it uses the official Anthropic Java SDK
internally), Jackson 2.18 (core module),
JUnit 5, Mockito, AssertJ/Hamcrest (tests). Build plugins: JaCoCo, Checkstyle, PMD, Maven
Wrapper. The UI uses no external JavaScript or CSS.

---

## 12. AI documentation

| Part | Tool | Reviewed by |
|---|---|---|
| `studymate-client-core` (wrapper, models, session, fake server, tests), first version, 2026-12-01 | Claude (Anthropic, Claude Opus 5.5 via claude.ai) | Hyunwoo Kang |
| Wrapper verification against the real service and fixes; `preppal-app` backend, UI, tests, quality gates, this README, 2026-12-04 | Claude Code (Anthropic, Claude Opus 5.5) | Hyunwoo Kang |
| AI tutor: structure of `ChatService`, its system prompt, conversation memory and course context, `ChatController`'s chat endpoint, request validation, 2026-12-04 | Written by Hyunwoo Kang | – |
| AI tutor completion: error handling, history/reset endpoints, chat UI, tests, 2026-12-04 | Claude Code (Anthropic, Claude Opus 5.5) | Hyunwoo Kang |

Every AI-generated or AI-modified file says so in its header comment
(`AI-generated: written with ... on <date>, reviewed by Hyunwoo Kang.`).

What the AI was asked to do, in short:
- Write a plain-Java wrapper for the documented StudyMate endpoints, with input checks and a
  fake server for tests.
- Run the wrapper against the real service, report and fix differences. It found and fixed the
  preference create path (`POST /api/`, not `POST /api`) and added readable messages for the
  service's empty-body `400` answers.
- Build the `/groups` backend (controller → service → wrapper), the single-page UI, unit and
  MockMvc tests, and set up Checkstyle/PMD/JaCoCo.
- Problems it found in the StudyMate service while testing were fixed in the team repository
  on a separate branch, not here.

Every change was reviewed by the author, and the tests above were run before each commit.
