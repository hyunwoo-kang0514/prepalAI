/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 */

package com.preppal.studymate.model;

/** Body of POST /api/students. Every string is required and year must be at least 1. */
public record StudentRegistration(
    String studentId, String name, String email, String school, String major, int year) {}
