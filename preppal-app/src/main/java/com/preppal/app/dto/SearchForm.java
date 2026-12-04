package com.preppal.app.dto;
import com.preppal.studymate.model.TimeSlot;
import java.util.List;

public record SearchForm(
        String course,
        String meetingMode,
        int groupSize,
        List<String> studyStyles,
        List<TimeSlot> times) {}
