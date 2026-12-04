/*
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.app.service;

import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.NoCredentialsException;
import com.anthropic.errors.OverloadedException;
import com.anthropic.errors.PermissionDeniedException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.UnauthorizedException;

/**
 * The AI tutor could not answer: the model call failed. The message is written for the student
 * and never contains the API key. The original exception is kept as the cause for the logs.
 */
public class TutorUnavailableException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  public TutorUnavailableException(Throwable cause) {
    super(describe(cause), cause);
  }

  /** Picks a readable reason by walking the cause chain (Spring AI may wrap SDK errors). */
  private static String describe(Throwable error) {
    for (Throwable t = error; t != null; t = t.getCause() == t ? null : t.getCause()) {
      if (t instanceof NoCredentialsException || t instanceof UnauthorizedException
          || t instanceof PermissionDeniedException) {
        return "The AI tutor is not set up: start PrepPal with a valid ANTHROPIC_API_KEY.";
      }
      if (t instanceof RateLimitException || t instanceof OverloadedException) {
        return "The AI tutor is busy right now. Please try again in a moment.";
      }
      if (t instanceof AnthropicIoException) {
        return "The AI tutor cannot reach the AI service. Check the internet connection.";
      }
    }
    return "The AI tutor could not answer right now. Please try again.";
  }
}
