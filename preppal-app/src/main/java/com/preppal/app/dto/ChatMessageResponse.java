/*
 * Written by Hyunwoo Kang. Formatting by Claude Code (Anthropic) on 2026-12-04, reviewed by
 * Hyunwoo Kang.
 */

package com.preppal.app.dto;

/**
 * Answer of POST /tutor/chat.
 *
 * @param response the tutor's answer
 */
public record ChatMessageResponse(String response) {}
