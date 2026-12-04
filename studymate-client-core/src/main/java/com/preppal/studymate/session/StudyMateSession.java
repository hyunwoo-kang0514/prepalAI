/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 */

package com.preppal.studymate.session;

import com.preppal.studymate.StudyMateApi;
import com.preppal.studymate.StudyMateApiException;
import com.preppal.studymate.model.MeetingMode;
import com.preppal.studymate.model.NewStudyGroup;
import com.preppal.studymate.model.RegisteredStudent;
import com.preppal.studymate.model.StudentRegistration;
import com.preppal.studymate.model.StudyGroup;
import com.preppal.studymate.model.StudyPreference;
import com.preppal.studymate.model.TimeSlot;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * The StudyMate account of the one user of this client instance. It remembers the user's API key
 * and the groups they joined, validates input before sending it, and is the only class front ends
 * (AI chat, CLI, bot) need to call.
 *
 * <p>Instances are identified to the service by the API key saved at registration, so separate
 * client instances (different laptops, or different state files) act as different students.
 */
public class StudyMateSession {

  private final StudyMateApi api;
  private final ClientStateStore store;
  private ClientState state;

  /** Opens the session saved in {@code store}, or an unregistered one if nothing is saved. */
  public StudyMateSession(StudyMateApi api, ClientStateStore store) {
    this.api = Objects.requireNonNull(api, "api");
    this.store = Objects.requireNonNull(store, "store");
    this.state = store.load();
  }

  public boolean isRegistered() {
    return state.isRegistered();
  }

  public ClientState state() {
    return state;
  }

  // ---------------------------------------------------------------- account

  /**
   * Registers a new student and saves the returned API key locally.
   *
   * @throws IllegalStateException if this client already has a registered user
   * @throws IllegalArgumentException if a field is missing
   */
  public RegisteredStudent register(StudentRegistration registration) {
    if (state.isRegistered()) {
      throw new IllegalStateException(
          "This client is already registered as " + state.studentId() + ".");
    }
    requireText(registration.studentId(), "studentId");
    requireText(registration.name(), "name");
    requireText(registration.email(), "email");
    requireText(registration.school(), "school");
    requireText(registration.major(), "major");
    if (registration.year() < 1) {
      throw new IllegalArgumentException("year must be 1 or more.");
    }
    RegisteredStudent student = api.registerStudent(registration);
    updateState(new ClientState(student.id(), student.studentId(), student.apiKey(), null));
    return student;
  }

  /** Forgets the local user (the account stays on the service). */
  public void forgetLocalUser() {
    updateState(ClientState.empty());
  }

  // ---------------------------------------------------------------- preference

  /**
   * Creates or replaces the user's study preference. Input is checked and normalized first, e.g.
   * "online" becomes ONLINE, so the preference can match groups.
   */
  public StudyPreference savePreference(
      String course,
      String meetingMode,
      Integer preferredGroupSize,
      List<String> studyStyles,
      List<TimeSlot> availableTimes) {
    requireRegistered();
    requireText(course, "course");
    String mode = MeetingMode.parse(meetingMode).name();
    if (preferredGroupSize == null || preferredGroupSize < 2) {
      throw new IllegalArgumentException("preferredGroupSize must be 2 or more.");
    }
    List<String> styles = cleanStyles(studyStyles);
    if (availableTimes == null || availableTimes.isEmpty()) {
      throw new IllegalArgumentException("availableTimes needs at least one time slot.");
    }
    StudyPreference preference =
        new StudyPreference(
            state.studentDbId(),
            course.trim(),
            mode,
            preferredGroupSize,
            styles,
            List.copyOf(availableTimes));
    try {
      return api.updatePreference(state.apiKey(), state.studentDbId(), preference);
    } catch (StudyMateApiException e) {
      if (e.isNotFound()) {
        return api.createPreference(state.apiKey(), preference);
      }
      throw e;
    }
  }

  /** The user's saved preference, or empty if they have not set one. */
  public Optional<StudyPreference> preference() {
    requireRegistered();
    try {
      return Optional.of(api.getPreference(state.apiKey(), state.studentDbId()));
    } catch (StudyMateApiException e) {
      if (e.isNotFound()) {
        return Optional.empty();
      }
      throw e;
    }
  }

  // ---------------------------------------------------------------- groups

  /** Up to three compatible groups for the user, best first. Needs a saved preference. */
  public List<StudyGroup> findGroups() {
    requireRegistered();
    return api.findCompatibleGroups(state.apiKey(), state.studentDbId());
  }

  /** Creates a group with the user as its first member and remembers it as joined. */
  public StudyGroup createGroup(
      String name,
      String course,
      int maxMembers,
      List<TimeSlot> schedules,
      List<String> studyStyles,
      String meetingMode) {
    requireRegistered();
    requireText(name, "name");
    requireText(course, "course");
    if (maxMembers < 2) {
      throw new IllegalArgumentException("maxMembers must be 2 or more.");
    }
    if (schedules == null || schedules.isEmpty()) {
      throw new IllegalArgumentException("A group needs at least one schedule slot.");
    }
    NewStudyGroup group =
        new NewStudyGroup(
            state.studentDbId(),
            name.trim(),
            course.trim(),
            maxMembers,
            List.copyOf(schedules),
            cleanStyles(studyStyles),
            MeetingMode.parse(meetingMode).name());
    StudyGroup created = api.createGroup(state.apiKey(), group);
    updateState(state.withJoined(created.groupId()));
    return created;
  }

  /** Joins a group. Safe to repeat: joining a group twice changes nothing. */
  public StudyGroup join(long groupId) {
    requireRegistered();
    StudyGroup group = api.joinGroup(state.apiKey(), state.studentDbId(), groupId);
    updateState(state.withJoined(groupId));
    return group;
  }

  /** Leaves a group. Safe to repeat: leaving a group twice changes nothing. */
  public StudyGroup leave(long groupId) {
    requireRegistered();
    StudyGroup group = api.leaveGroup(state.apiKey(), state.studentDbId(), groupId);
    updateState(state.withLeft(groupId));
    return group;
  }

  /** Ids of the groups the user joined or created through this client. */
  public Set<Long> joinedGroupIds() {
    return Set.copyOf(state.joinedGroupIds());
  }

  // ---------------------------------------------------------------- helpers

  private void updateState(ClientState next) {
    store.save(next);
    state = next;
  }

  private void requireRegistered() {
    if (!state.isRegistered()) {
      throw new IllegalStateException("Register first: this client has no StudyMate account yet.");
    }
  }

  private static void requireText(String value, String field) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(field + " is required.");
    }
  }

  private static List<String> cleanStyles(List<String> styles) {
    List<String> cleaned =
        styles == null
            ? List.of()
            : styles.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList();
    if (cleaned.isEmpty()) {
      throw new IllegalArgumentException("At least one study style is required.");
    }
    return cleaned;
  }
}
