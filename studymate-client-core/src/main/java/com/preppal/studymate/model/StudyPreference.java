/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 */

package com.preppal.studymate.model;

import java.util.List;

/**
 * A student's study preference. {@code id} is the student's database id (the service uses it as
 * the preference's primary key). {@code meetingMode} should be one of {@link MeetingMode}.
 */
public record StudyPreference(
    Long id,
    String course,
    String meetingMode,
    Integer preferredGroupSize,
    List<String> studyStyles,
    List<TimeSlot> availableTimes) {

  /** Returns a copy of this preference bound to the given student id. */
  public StudyPreference withId(Long studentDbId) {
    return new StudyPreference(
        studentDbId, course, meetingMode, preferredGroupSize, studyStyles, availableTimes);
  }
}
