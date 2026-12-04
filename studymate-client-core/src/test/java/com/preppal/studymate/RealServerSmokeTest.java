/*
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.studymate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.preppal.studymate.http.HttpStudyMateApi;
import com.preppal.studymate.model.RegisteredStudent;
import com.preppal.studymate.model.StudentRegistration;
import com.preppal.studymate.model.StudyGroup;
import com.preppal.studymate.model.StudyPreference;
import com.preppal.studymate.model.TimeSlot;
import com.preppal.studymate.session.ClientConfig;
import com.preppal.studymate.session.ClientStateStore;
import com.preppal.studymate.session.StudyMateSession;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

/**
 * Runs the wrapper against a real StudyMate service. Skipped unless STUDYMATE_IT_URL is set:
 *
 * <pre>STUDYMATE_IT_URL=http://localhost:8080 mvn -pl studymate-client-core test</pre>
 *
 * <p>It writes to the service's database. Every student id, course and group name starts with
 * "test-" so the rows are easy to find and remove. State files go to a temporary folder, never
 * to ~/.preppal.
 */
@EnabledIfEnvironmentVariable(named = "STUDYMATE_IT_URL", matches = "https?://.+")
class RealServerSmokeTest {

  private static final List<TimeSlot> MONDAY_2_TO_4 =
      List.of(new TimeSlot(DayOfWeek.MONDAY, LocalTime.of(14, 0), LocalTime.of(16, 0)));

  private final String run = Long.toString(System.currentTimeMillis(), 36);
  private final String course = "test-C" + run;

  @TempDir Path tmp;

  private StudyMateSession session(String name) {
    ClientConfig config =
        ClientConfig.fromMap(Map.of("STUDYMATE_BASE_URL", System.getenv("STUDYMATE_IT_URL")));
    return new StudyMateSession(
        config.createApi(), new ClientStateStore(tmp.resolve(name).resolve("state.json")));
  }

  private static StudentRegistration student(String id) {
    return new StudentRegistration(id, "Test " + id, id + "@example.com", "Columbia", "CS", 3);
  }

  @Test
  void fullFlowThroughTheSession() {
    StudyMateSession creator = session("creator");
    StudyMateSession joiner = session("joiner");

    RegisteredStudent a = creator.register(student("test-a" + run));
    final RegisteredStudent b = joiner.register(student("test-b" + run));
    assertNotNull(a.id());
    assertNotNull(a.apiKey());
    assertEquals("test-a" + run, a.studentId());

    // Preference: first save creates (PUT 404 -> POST /api/), second save updates (PUT /api/{id}).
    StudyPreference created =
        joiner.savePreference(course, "online", 4, List.of("discussion"), MONDAY_2_TO_4);
    assertEquals(b.id(), created.id());
    assertEquals("ONLINE", created.meetingMode());
    assertEquals(MONDAY_2_TO_4, created.availableTimes()); // service answers "14:00:00"
    StudyPreference updated =
        joiner.savePreference(course, "ONLINE", 3, List.of("discussion"), MONDAY_2_TO_4);
    assertEquals(3, updated.preferredGroupSize());
    assertEquals(3, joiner.preference().orElseThrow().preferredGroupSize());

    StudyGroup group =
        creator.createGroup(
            "test-group-" + run, course, 4, MONDAY_2_TO_4, List.of("discussion"), "ONLINE");
    assertNotNull(group.groupId());
    assertEquals(List.of("test-a" + run), group.memberIds());
    assertEquals(1, group.numMembers());
    assertTrue(group.recruiting());
    assertEquals("Columbia", group.school());
    assertEquals(MONDAY_2_TO_4, group.schedules());
    assertTrue(creator.joinedGroupIds().contains(group.groupId()));

    List<StudyGroup> found = joiner.findGroups();
    assertTrue(
        found.stream().anyMatch(g -> g.groupId().equals(group.groupId())),
        "new group should be found: " + found);
    assertTrue(found.size() <= 3);

    StudyGroup joined = joiner.join(group.groupId());
    assertTrue(joined.hasMember("test-b" + run));
    assertEquals(2, joined.numMembers());
    assertEquals(2, joiner.join(group.groupId()).numMembers()); // idempotent

    StudyGroup left = joiner.leave(group.groupId());
    assertFalse(left.hasMember("test-b" + run));
    assertEquals(1, left.numMembers());
    assertEquals(1, joiner.leave(group.groupId()).numMembers()); // idempotent
    assertFalse(joiner.joinedGroupIds().contains(group.groupId()));
  }

  @Test
  void errorStatusesMatchTheWrapper() {
    String url = System.getenv("STUDYMATE_IT_URL");
    HttpStudyMateApi api = new HttpStudyMateApi(url);
    final RegisteredStudent s = api.registerStudent(student("test-e" + run));

    StudyMateApiException duplicate =
        assertThrows(
            StudyMateApiException.class, () -> api.registerStudent(student("test-e" + run)));
    assertEquals(409, duplicate.status());
    assertEquals("Student ID already registered", duplicate.serviceMessage());

    StudyMateApiException invalid =
        assertThrows(
            StudyMateApiException.class,
            () -> api.registerStudent(new StudentRegistration("test-x" + run, "", "", "", "", 0)));
    assertEquals(400, invalid.status());

    StudyMateApiException badKey =
        assertThrows(StudyMateApiException.class, () -> api.getPreference("not-a-key", s.id()));
    assertTrue(badKey.isUnauthorized());

    StudyMateApiException noPreference =
        assertThrows(StudyMateApiException.class, () -> api.getPreference(s.apiKey(), s.id()));
    assertTrue(noPreference.isNotFound());

    StudyMateApiException findWithoutPreference =
        assertThrows(
            StudyMateApiException.class, () -> api.findCompatibleGroups(s.apiKey(), s.id()));
    assertEquals(400, findWithoutPreference.status());

    StudyMateApiException missingGroup =
        assertThrows(StudyMateApiException.class, () -> api.joinGroup(s.apiKey(), s.id(), 0));
    assertEquals(400, missingGroup.status());
    assertEquals("the group does not exist or is already full", missingGroup.serviceMessage());

    StudyMateApiException leaveMissing =
        assertThrows(StudyMateApiException.class, () -> api.leaveGroup(s.apiKey(), s.id(), 0));
    assertTrue(leaveMissing.isNotFound());

    StudyMateApiException tooSmall =
        assertThrows(
            StudyMateApiException.class,
            () ->
                api.createGroup(
                    s.apiKey(),
                    new com.preppal.studymate.model.NewStudyGroup(
                        s.id(), "test-small-" + run, course, 1, MONDAY_2_TO_4,
                        List.of("x"), "ONLINE")));
    assertEquals(400, tooSmall.status());
    assertEquals("maxMembers must be at least 2.", tooSmall.serviceMessage());
  }
}
