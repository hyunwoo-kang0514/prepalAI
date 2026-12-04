/*
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.app.dto;

import com.preppal.studymate.model.StudyGroup;
import com.preppal.studymate.model.TimeSlot;
import java.util.List;

/** A study group as shown to the browser. Member ids are left out; the UI only needs counts. */
public record GroupResponse(
    Long groupId,
    String name,
    String course,
    String school,
    int numMembers,
    int maxMembers,
    String meetingMode,
    List<TimeSlot> schedules,
    List<String> studyStyles,
    boolean recruiting) {

  /** Copies the fields the browser needs from a wrapper group. */
  public static GroupResponse from(StudyGroup g) {
    return new GroupResponse(
        g.groupId(),
        g.name(),
        g.course(),
        g.school(),
        g.numMembers(),
        g.maxMembers(),
        g.meetingMode(),
        g.schedules() == null ? List.of() : g.schedules(),
        g.studyStyles() == null ? List.of() : g.studyStyles(),
        g.recruiting());
  }

  /** Converts a list of wrapper groups, keeping their order. */
  public static List<GroupResponse> from(List<StudyGroup> groups) {
    return groups.stream().map(GroupResponse::from).toList();
  }
}
