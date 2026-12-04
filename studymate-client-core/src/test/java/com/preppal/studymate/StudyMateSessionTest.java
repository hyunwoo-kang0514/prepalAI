/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.studymate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.preppal.studymate.http.HttpStudyMateApi;
import com.preppal.studymate.model.StudentRegistration;
import com.preppal.studymate.model.StudyGroup;
import com.preppal.studymate.model.StudyPreference;
import com.preppal.studymate.model.TimeSlot;
import com.preppal.studymate.session.ClientStateStore;
import com.preppal.studymate.session.StudyMateSession;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests {@link StudyMateSession}: local state, input checks and the full student flow. Two
 * sessions with separate state files stand in for two client instances.
 */
class StudyMateSessionTest {

  private static final List<TimeSlot> TUE_THU_EVENINGS =
      List.of(
          new TimeSlot(DayOfWeek.TUESDAY, LocalTime.of(18, 0), LocalTime.of(21, 0)),
          new TimeSlot(DayOfWeek.THURSDAY, LocalTime.of(18, 0), LocalTime.of(21, 0)));

  private FakeStudyMateServer server;
  private Path tempDir;

  @BeforeEach
  void setUp() throws IOException {
    server = new FakeStudyMateServer();
    tempDir = Files.createTempDirectory("preppal-test");
  }

  @AfterEach
  void tearDown() throws IOException {
    server.close();
    try (Stream<Path> files = Files.walk(tempDir)) {
      files.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
    }
  }

  private StudyMateSession session(String instanceName) {
    return new StudyMateSession(
        new HttpStudyMateApi(server.baseUrl()),
        new ClientStateStore(tempDir.resolve(instanceName).resolve("state.json")));
  }

  private static StudentRegistration student(String studentId) {
    return new StudentRegistration(
        studentId, "Student " + studentId, studentId + "@columbia.edu", "Columbia", "CS", 4);
  }

  @Test
  void registrationIsSavedAndReloaded() {
    session("laptop-a").register(student("hk3382"));

    StudyMateSession reopened = session("laptop-a");

    assertTrue(reopened.isRegistered());
    assertEquals("hk3382", reopened.state().studentId());
  }

  @Test
  void registeringTwiceOnOneInstanceIsRejectedLocally() {
    StudyMateSession s = session("laptop-a");
    s.register(student("hk3382"));
    int requests = server.requestLog().size();

    assertThrows(IllegalStateException.class, () -> s.register(student("other")));
    assertEquals(requests, server.requestLog().size());
  }

  @Test
  void callsBeforeRegisteringFailWithoutContactingTheService() {
    StudyMateSession s = session("laptop-a");

    assertThrows(IllegalStateException.class, s::findGroups);
    assertThrows(IllegalStateException.class, () -> s.join(1));
    assertTrue(server.requestLog().isEmpty());
  }

  @Test
  void firstSaveCreatesThenLaterSavesUpdate() {
    StudyMateSession s = session("laptop-a");
    s.register(student("hk3382"));

    s.savePreference("COMS4111", "online", 4, List.of("problem-solving"), TUE_THU_EVENINGS);
    StudyPreference updated =
        s.savePreference("COMS4111", "in person", 3, List.of("focused"), TUE_THU_EVENINGS);

    long id = s.state().studentDbId();
    assertEquals(
        List.of("POST /api/students", "PUT /api/" + id, "POST /api/", "PUT /api/" + id),
        server.requestLog());
    assertEquals("IN_PERSON", updated.meetingMode());
    assertEquals(3, updated.preferredGroupSize());
  }

  @Test
  void invalidPreferenceInputIsRejectedBeforeSending() {
    StudyMateSession s = session("laptop-a");
    s.register(student("hk3382"));
    final int requests = server.requestLog().size();

    assertThrows(IllegalArgumentException.class,
        () -> s.savePreference("COMS4111", "telepathy", 4, List.of("x"), TUE_THU_EVENINGS));
    assertThrows(IllegalArgumentException.class,
        () -> s.savePreference("COMS4111", "ONLINE", 1, List.of("x"), TUE_THU_EVENINGS));
    assertThrows(IllegalArgumentException.class,
        () -> s.savePreference("COMS4111", "ONLINE", 4, List.of(" "), TUE_THU_EVENINGS));
    assertThrows(IllegalArgumentException.class,
        () -> s.savePreference(" ", "ONLINE", 4, List.of("x"), TUE_THU_EVENINGS));
    assertThrows(IllegalArgumentException.class,
        () -> s.savePreference("COMS4111", "ONLINE", 4, List.of("x"), List.of()));
    assertEquals(requests, server.requestLog().size());
  }

  @Test
  void preferenceIsEmptyUntilSaved() {
    StudyMateSession s = session("laptop-a");
    s.register(student("hk3382"));

    assertTrue(s.preference().isEmpty());
    s.savePreference("COMS4111", "ONLINE", 4, List.of("focused"), TUE_THU_EVENINGS);
    assertEquals("COMS4111", s.preference().orElseThrow().course());
  }

  @Test
  void twoInstancesActAsDifferentStudentsThroughTheWholeFlow() {
    StudyMateSession creator = session("laptop-a");
    StudyMateSession joiner = session("laptop-b");
    creator.register(student("hk3382"));
    joiner.register(student("kc1234"));

    StudyGroup created =
        creator.createGroup("DB Midterm Grind", "COMS4111", 4, TUE_THU_EVENINGS,
            List.of("problem-solving"), "online");
    joiner.savePreference("COMS4111", "ONLINE", 4, List.of("problem-solving"), TUE_THU_EVENINGS);

    List<StudyGroup> matches = joiner.findGroups();
    assertEquals(created.groupId(), matches.get(0).groupId());

    StudyGroup joined = joiner.join(created.groupId());
    assertEquals(2, joined.numMembers());
    assertTrue(joined.hasMember("kc1234"));
    assertEquals(Set.of(created.groupId()), joiner.joinedGroupIds());
    assertEquals(Set.of(created.groupId()), creator.joinedGroupIds());

    StudyGroup again = joiner.join(created.groupId());
    assertEquals(2, again.numMembers());

    StudyGroup left = joiner.leave(created.groupId());
    assertFalse(left.hasMember("kc1234"));
    assertTrue(joiner.joinedGroupIds().isEmpty());
    assertTrue(session("laptop-b").joinedGroupIds().isEmpty());
  }

  @Test
  void failedJoinLeavesLocalStateUnchanged() {
    StudyMateSession creator = session("laptop-a");
    StudyMateSession late = session("laptop-b");
    creator.register(student("hk3382"));
    late.register(student("kc1234"));
    StudyGroup full =
        creator.createGroup("Pair", "COMS4111", 2, TUE_THU_EVENINGS, List.of("focused"),
            "ONLINE");
    StudyMateSession second = session("laptop-c");
    second.register(student("zf2389"));
    second.join(full.groupId());

    StudyMateApiException e =
        assertThrows(StudyMateApiException.class, () -> late.join(full.groupId()));

    assertEquals(400, e.status());
    assertTrue(late.joinedGroupIds().isEmpty());
  }

  @Test
  void forgettingTheLocalUserClearsTheStateFile() {
    StudyMateSession s = session("laptop-a");
    s.register(student("hk3382"));

    s.forgetLocalUser();

    assertFalse(session("laptop-a").isRegistered());
  }
}
