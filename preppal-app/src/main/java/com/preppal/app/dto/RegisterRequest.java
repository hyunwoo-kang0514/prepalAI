/*
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.app.dto;

/** Body of POST /groups/register. */
public record RegisterRequest(
    String studentId, String name, String email, String school, String major, Integer year) {}
