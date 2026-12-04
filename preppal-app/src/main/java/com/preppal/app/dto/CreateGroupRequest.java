/*
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.app.dto;

import com.preppal.studymate.model.TimeSlot;
import java.util.List;

/** Body of POST /groups. The creator is always this client's own user. */
public record CreateGroupRequest(
    String name,
    String course,
    String meetingMode,
    Integer maxMembers,
    List<String> studyStyles,
    List<TimeSlot> times) {}
