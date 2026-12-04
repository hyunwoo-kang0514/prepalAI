/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.studymate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.preppal.studymate.http.ApiPaths;
import com.preppal.studymate.http.HttpStudyMateApi;
import com.preppal.studymate.model.NewStudyGroup;
import com.preppal.studymate.model.RegisteredStudent;
import com.preppal.studymate.model.StudentRegistration;
import com.preppal.studymate.model.StudyGroup;
import com.preppal.studymate.model.StudyPreference;
import com.preppal.studymate.model.TimeSlot;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the HTTP wrapper against {@link FakeStudyMateServer}: paths, headers, bodies, errors. */
class HttpStudyMateApiTest {

  private static final TimeSlot MONDAY_2_TO_4 =
      new TimeSlot(DayOfWeek.MONDAY, LocalTime.of(14, 0), LocalTime.of(16, 0));

  private FakeStudyMateServer server;
  private HttpStudyMateApi api;

  @BeforeEach
  void startServer() throws Exception {
    server = new FakeStudyMateServer();
    api = new HttpStudyMateApi(server.baseUrl() + "/");
  }

  @AfterEach
  void stopServer() {
    server.close();
  }

  private RegisteredStudent register(String studentId) {
    return api.registerStudent(
        new StudentRegistration(studentId, "Alex", studentId + "@columbia.edu", "Columbia",
            "Computer Science", 3));
  }

  @Test
  void healthReturnsPlainText() {
    assertEquals("StudyMate API is running", api.health());
  }

  @Test
  void registerReturnsIdAndKeyWithoutSendingKey() {
    RegisteredStudent student = register("ab1234");

    assertNotNull(student.id());
    assertNotNull(student.apiKey());
    assertEquals("ab1234", student.studentId());
    assertEquals(List.of("POST /api/students"), server.requestLog());
  }

  @Test
  void duplicateRegistrationSurfacesConflictAndServiceMessage() {
    register("ab1234");

    StudyMateApiException e = assertThrows(StudyMateApiException.class, () -> register("ab1234"));

    assertEquals(409, e.status());
    assertEquals("Student ID already registered", e.serviceMessage());
    assertTrue(e.getMessage().contains("registerStudent"));
  }

  @Test
  void jsonErrorBodyIsReducedToItsMessage() {
    RegisteredStudent s = register("ab1234");
    NewStudyGroup tooSmall =
        new NewStudyGroup(s.id(), "G", "COMS4156", 1, List.of(MONDAY_2_TO_4), List.of("focused"),
            "ONLINE");

    StudyMateApiException e =
        assertThrows(StudyMateApiException.class, () -> api.createGroup(s.apiKey(), tooSmall));

    assertEquals(400, e.status());
    assertEquals("maxMembers must be at least 2.", e.serviceMessage());
  }

  @Test
  void unknownKeyIsReportedAsUnauthorized() {
    StudyMateApiException e =
        assertThrows(StudyMateApiException.class, () -> api.findCompatibleGroups("not-a-key", 1));

    assertTrue(e.isUnauthorized());
  }

  @Test
  void blankKeyIsRejectedBeforeAnyRequest() {
    assertThrows(IllegalArgumentException.class, () -> api.getPreference(" ", 1));
    assertTrue(server.requestLog().isEmpty());
  }

  @Test
  void timesAreSentAsHoursAndMinutesAndNullsAreOmitted() {
    RegisteredStudent s = register("ab1234");
    StudyPreference pref =
        new StudyPreference(s.id(), "COMS4156", "ONLINE", null, List.of("focused"),
            List.of(MONDAY_2_TO_4));

    api.createPreference(s.apiKey(), pref);

    String body = server.lastBody();
    assertTrue(body.contains("\"startTime\":\"14:00\""), body);
    assertTrue(body.contains("\"day\":\"MONDAY\""), body);
    assertFalse(body.contains("preferredGroupSize"), body);
  }

  @Test
  void groupResponsesAreParsedIncludingRecruitingFlag() {
    RegisteredStudent s = register("ab1234");
    StudyGroup group =
        api.createGroup(
            s.apiKey(),
            new NewStudyGroup(s.id(), "DB Grind", "COMS4111", 4, List.of(MONDAY_2_TO_4),
                List.of("problem-solving"), "ONLINE"));

    assertNotNull(group.groupId());
    assertEquals(1, group.numMembers());
    assertTrue(group.recruiting());
    assertTrue(group.hasMember("ab1234"));
    assertTrue(group.hasOpenSpot());
    assertEquals(MONDAY_2_TO_4, group.schedules().get(0));
  }

  @Test
  void findSendsStudentIdAsQueryParameter() {
    RegisteredStudent s = register("ab1234");
    api.createPreference(
        s.apiKey(),
        new StudyPreference(s.id(), "COMS4111", "ONLINE", 4, List.of("focused"),
            List.of(MONDAY_2_TO_4)));

    List<StudyGroup> groups = api.findCompatibleGroups(s.apiKey(), s.id());

    assertTrue(groups.isEmpty());
    assertTrue(server.requestLog().contains("GET /api/find?studentId=" + s.id()));
  }

  @Test
  void defaultPreferencePathsMatchTheRealService() {
    // Verified against the running service on 2026-12-04: POST /api/ creates (POST /api is 404),
    // GET/PUT /api/{id} read and update.
    StudyPreference pref =
        new StudyPreference(7L, "COMS4156", "ONLINE", 4, List.of("focused"),
            List.of(MONDAY_2_TO_4));

    assertThrows(StudyMateApiException.class, () -> api.createPreference("key", pref));
    assertThrows(StudyMateApiException.class, () -> api.getPreference("key", 7));
    assertThrows(StudyMateApiException.class, () -> api.updatePreference("key", 7, pref));

    assertEquals(List.of("POST /api/", "GET /api/7", "PUT /api/7"), server.requestLog());
  }

  @Test
  void movedPreferencePathIsUsedAsIsForCreateAndGetsIdForItem() {
    // Regression: the create path used to get a trailing slash appended, so a configured
    // "/api/preferences" became "POST /api/preferences/", which a Spring service answers 404.
    HttpStudyMateApi moved =
        new HttpStudyMateApi(
            server.baseUrl(), ApiPaths.defaults().withPreferences("/api/preferences"),
            Duration.ofSeconds(5));
    StudyPreference pref =
        new StudyPreference(7L, "COMS4156", "ONLINE", 4, List.of("focused"),
            List.of(MONDAY_2_TO_4));

    assertThrows(StudyMateApiException.class, () -> moved.createPreference("key", pref));
    assertThrows(StudyMateApiException.class, () -> moved.getPreference("key", 7));
    assertThrows(StudyMateApiException.class, () -> moved.updatePreference("key", 7, pref));

    assertEquals(
        List.of("POST /api/preferences", "GET /api/preferences/7", "PUT /api/preferences/7"),
        server.requestLog());
  }

  @Test
  void trailingSlashOnMovedPathIsKeptForCreateButNotDoubledForItem() {
    HttpStudyMateApi moved =
        new HttpStudyMateApi(
            server.baseUrl(), ApiPaths.defaults().withPreferences("/api/preferences/"),
            Duration.ofSeconds(5));

    assertThrows(StudyMateApiException.class, () -> moved.getPreference("key", 7));

    assertEquals(List.of("GET /api/preferences/7"), server.requestLog());
  }

  @Test
  void emptyBodyErrorsGetHintMatchingRealService() {
    RegisteredStudent s =
        api.registerStudent(
            new StudentRegistration("hint1", "Hint", "hint@example.com", "Columbia", "CS", 2));

    StudyMateApiException noPref =
        assertThrows(
            StudyMateApiException.class, () -> api.findCompatibleGroups(s.apiKey(), s.id()));
    StudyMateApiException noGroup =
        assertThrows(StudyMateApiException.class, () -> api.joinGroup(s.apiKey(), s.id(), 999));

    assertEquals(400, noPref.status());
    assertEquals("save a study preference before searching", noPref.serviceMessage());
    assertEquals(400, noGroup.status());
    assertEquals("the group does not exist or is already full", noGroup.serviceMessage());
  }

  @Test
  void unreachableServiceHasStatusZero() {
    server.close();

    StudyMateApiException e = assertThrows(StudyMateApiException.class, () -> api.health());

    assertEquals(StudyMateApiException.UNREACHABLE, e.status());
  }
}
