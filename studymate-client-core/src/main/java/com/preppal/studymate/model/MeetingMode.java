/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 */

package com.preppal.studymate.model;

import java.util.Locale;

/**
 * Meeting modes the service accepts for groups. Matching compares the preference's mode with the
 * group's mode exactly, so preferences should use these values too.
 */
public enum MeetingMode {
  IN_PERSON,
  ONLINE,
  HYBRID;

  /**
   * Parses user input such as "online", "In person" or "in-person".
   *
   * @throws IllegalArgumentException if the input is not a known meeting mode
   */
  public static MeetingMode parse(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new IllegalArgumentException("meetingMode is required: IN_PERSON, ONLINE or HYBRID.");
    }
    String normalized = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
    try {
      return MeetingMode.valueOf(normalized);
    } catch (IllegalArgumentException e) {
      throw new IllegalArgumentException(
          "Unknown meetingMode \"" + raw + "\". Use IN_PERSON, ONLINE or HYBRID.", e);
    }
  }
}
