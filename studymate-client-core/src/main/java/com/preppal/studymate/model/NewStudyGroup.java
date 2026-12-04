/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 */

package com.preppal.studymate.model;

import java.util.List;

/**
 * Body of POST /api/groups. Only these fields may be sent; the service rejects any other field
 * (for example groupId or memberIds), so this record intentionally has no more.
 */
public record NewStudyGroup(
    Long creatorStudentId,
    String name,
    String course,
    Integer maxMembers,
    List<TimeSlot> schedules,
    List<String> studyStyles,
    String meetingMode) {}
