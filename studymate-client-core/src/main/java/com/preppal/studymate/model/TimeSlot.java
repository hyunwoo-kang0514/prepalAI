/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 */

package com.preppal.studymate.model;

import java.time.DayOfWeek;
import java.time.LocalTime;

/**
 * A weekly time window, e.g. MONDAY 14:00-16:00. Serialized as
 * {"day":"MONDAY","startTime":"14:00","endTime":"16:00"}.
 */
public record TimeSlot(DayOfWeek day, LocalTime startTime, LocalTime endTime) {

  /** Validates that all fields are present and the slot starts before it ends. */
  public TimeSlot {
    if (day == null || startTime == null || endTime == null) {
      throw new IllegalArgumentException("A time slot needs a day, a startTime and an endTime.");
    }
    if (!startTime.isBefore(endTime)) {
      throw new IllegalArgumentException(
          "Time slot " + day + " " + startTime + "-" + endTime + " must start before it ends.");
    }
  }
}
