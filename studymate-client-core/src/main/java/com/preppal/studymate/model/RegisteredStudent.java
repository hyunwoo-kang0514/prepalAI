/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 */

package com.preppal.studymate.model;

/**
 * Response of POST /api/students. {@code id} is the numeric database id that every other
 * endpoint uses; {@code apiKey} must be sent as the X-API-KEY header on later calls.
 */
public record RegisteredStudent(
    Long id,
    String studentId,
    String name,
    String email,
    String school,
    String major,
    int year,
    String apiKey) {}
