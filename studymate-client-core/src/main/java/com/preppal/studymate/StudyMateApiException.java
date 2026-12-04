/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.studymate;

/**
 * Thrown when a StudyMate call fails. {@link #status()} is the HTTP status, or 0 when the service
 * could not be reached at all. {@link #getMessage()} is written so it can be shown to a user (or
 * handed to an AI model) as-is.
 */
public class StudyMateApiException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  /** Status used when no HTTP response was received. */
  public static final int UNREACHABLE = 0;

  private final int status;
  private final String operation;
  private final String serviceMessage;

  /**
   * Creates an exception for a failed call.
   *
   * @param operation short name of the call, e.g. "joinGroup"
   * @param status HTTP status, or {@link #UNREACHABLE}
   * @param serviceMessage error text returned by the service (may be empty)
   * @param cause underlying exception, if any
   */
  public StudyMateApiException(
      String operation, int status, String serviceMessage, Throwable cause) {
    super(describe(operation, status, serviceMessage), cause);
    this.operation = operation;
    this.status = status;
    this.serviceMessage = serviceMessage == null ? "" : serviceMessage;
  }

  public int status() {
    return status;
  }

  public String operation() {
    return operation;
  }

  /** The service's own error text, e.g. "maxMembers must be at least 2.", or "". */
  public String serviceMessage() {
    return serviceMessage;
  }

  public boolean isNotFound() {
    return status == 404;
  }

  public boolean isUnauthorized() {
    return status == 401;
  }

  private static String describe(String operation, int status, String serviceMessage) {
    String detail = serviceMessage == null || serviceMessage.isBlank() ? "" : ": " + serviceMessage;
    return operation + " failed (" + (status == UNREACHABLE ? "no response" : "HTTP " + status)
        + "): " + meaning(status) + detail;
  }

  private static String meaning(int status) {
    switch (status) {
      case UNREACHABLE:
        return "the StudyMate service could not be reached";
      case 400:
        return "the request was rejected as invalid";
      case 401:
        return "the API key was not accepted";
      case 403:
        return "this student is not allowed to do that";
      case 404:
        return "the student, preference or group was not found";
      case 409:
        return "it conflicts with existing data";
      case 415:
        return "the request had the wrong content type";
      default:
        return status >= 500 ? "the service had an internal error" : "unexpected status";
    }
  }
}
