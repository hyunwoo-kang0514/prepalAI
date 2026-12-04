/*
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.app.dto;

import com.preppal.studymate.model.RegisteredStudent;

/**
 * The registered student as shown to the browser. Deliberately has no apiKey field: the key stays
 * in the backend's state file.
 */
public record StudentResponse(
    Long id, String studentId, String name, String email, String school, String major, int year) {

  /** Copies the registered student without its API key. */
  public static StudentResponse from(RegisteredStudent s) {
    return new StudentResponse(
        s.id(), s.studentId(), s.name(), s.email(), s.school(), s.major(), s.year());
  }
}
