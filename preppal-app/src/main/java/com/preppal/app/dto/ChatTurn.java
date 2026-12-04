/*
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.app.dto;

/**
 * One message of the tutor conversation, for GET /tutor/history.
 *
 * @param role "user" or "tutor"
 * @param text the message text
 */
public record ChatTurn(String role, String text) {}
