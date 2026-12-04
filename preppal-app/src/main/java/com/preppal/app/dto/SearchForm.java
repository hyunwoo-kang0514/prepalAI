/*
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.app.dto;

import com.preppal.studymate.model.TimeSlot;
import java.util.List;

/**
 * Body of POST /groups/find: the search conditions, saved as the user's StudyMate preference.
 * groupSize is an Integer so a missing value is reported instead of silently becoming 0.
 */
public record SearchForm(
    String course,
    String meetingMode,
    Integer groupSize,
    List<String> studyStyles,
    List<TimeSlot> times) {}
