/*
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.app.controller;

import com.preppal.app.dto.ErrorResponse;
import com.preppal.app.service.TutorUnavailableException;
import com.preppal.studymate.StudyMateApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Turns every error of the /groups endpoints into {"error": "..."}:
 *
 * <ul>
 *   <li>StudyMateApiException: the service's status, or 502 if it could not be reached
 *   <li>IllegalArgumentException and unreadable request bodies: 400
 *   <li>IllegalStateException (not registered yet, already registered): 409
 *   <li>TutorUnavailableException (the AI model call failed): 502
 * </ul>
 */
@RestControllerAdvice
public class ErrorHandler {

  private static final Logger log = LoggerFactory.getLogger(ErrorHandler.class);

  /** A failed StudyMate call: same status, or 502 if the service could not be reached. */
  @ExceptionHandler(StudyMateApiException.class)
  public ResponseEntity<ErrorResponse> studyMate(StudyMateApiException e) {
    HttpStatus status =
        e.status() == StudyMateApiException.UNREACHABLE
            ? HttpStatus.BAD_GATEWAY
            : HttpStatus.resolve(e.status());
    return body(status == null ? HttpStatus.BAD_GATEWAY : status, e.getMessage());
  }

  /** The AI model call failed (no key, rate limit, network): 502 with a readable reason. */
  @ExceptionHandler(TutorUnavailableException.class)
  public ResponseEntity<ErrorResponse> tutor(TutorUnavailableException e) {
    log.warn("AI tutor call failed: {}", e.getCause() == null ? e : e.getCause().toString());
    return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(new ErrorResponse(e.getMessage()));
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ErrorResponse> badInput(IllegalArgumentException e) {
    return body(HttpStatus.BAD_REQUEST, e.getMessage());
  }

  @ExceptionHandler(IllegalStateException.class)
  public ResponseEntity<ErrorResponse> conflict(IllegalStateException e) {
    return body(HttpStatus.CONFLICT, e.getMessage());
  }

  /** Malformed JSON, or a value the DTOs reject (e.g. a time slot that ends before it starts). */
  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ErrorResponse> unreadable(HttpMessageNotReadableException e) {
    Throwable root = e;
    while (root.getCause() != null && root.getCause() != root) {
      root = root.getCause();
    }
    String message =
        root instanceof IllegalArgumentException && root.getMessage() != null
            ? root.getMessage()
            : "The request body is not valid JSON for this endpoint.";
    return body(HttpStatus.BAD_REQUEST, message);
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ErrorResponse> badPath(MethodArgumentTypeMismatchException e) {
    return body(HttpStatus.BAD_REQUEST, e.getName() + " must be a number.");
  }

  private static ResponseEntity<ErrorResponse> body(HttpStatus status, String message) {
    if (status.is5xxServerError()) {
      log.warn("StudyMate call failed: {}", message);
    }
    return ResponseEntity.status(status).body(new ErrorResponse(message));
  }
}
