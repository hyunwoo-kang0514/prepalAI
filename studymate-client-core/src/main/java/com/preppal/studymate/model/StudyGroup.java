/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 */

package com.preppal.studymate.model;

import com.fasterxml.jackson.annotation.JsonAlias;
import java.util.List;

/** A study group as returned by the service (create, find, join and leave all return groups). */
public record StudyGroup(
    Long groupId,
    String name,
    String school,
    String course,
    List<String> memberIds,
    int maxMembers,
    int numMembers,
    List<TimeSlot> schedules,
    List<String> studyStyles,
    String meetingMode,
    @JsonAlias("isRecruiting") boolean recruiting) {

  /** Returns true if the given student number (e.g. "ab1234") is a member of this group. */
  public boolean hasMember(String studentId) {
    return memberIds != null && memberIds.contains(studentId);
  }

  /** Returns true if the group is recruiting and still has room. */
  public boolean hasOpenSpot() {
    return recruiting && numMembers < maxMembers;
  }
}
