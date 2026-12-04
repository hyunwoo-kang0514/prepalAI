/*
 * Written by Hyunwoo Kang. Formatting and Javadoc by Claude Code (Anthropic) on 2026-12-04,
 * reviewed by Hyunwoo Kang.
 */

package com.preppal.app.dto;

/**
 * Body of POST /tutor/chat. Invalid messages are rejected while the JSON is read, which the
 * error handler turns into a 400.
 *
 * @param message what the user typed
 */
public record ChatMessageRequest(String message) {

  public static final int MAX_LENGTH = 1000;

  /** Rejects empty messages and messages longer than {@link #MAX_LENGTH} characters. */
  public ChatMessageRequest {
    if (message == null || message.isBlank()) {
      throw new IllegalArgumentException("Message cannot be empty.");
    }
    if (message.length() > MAX_LENGTH) {
      throw new IllegalArgumentException(
          "Message cannot be longer than " + MAX_LENGTH + " characters.");
    }
  }
}
