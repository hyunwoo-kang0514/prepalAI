/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.studymate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.preppal.studymate.http.Json;
import com.preppal.studymate.model.MeetingMode;
import com.preppal.studymate.model.TimeSlot;
import com.preppal.studymate.session.ClientConfig;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Tests input parsing in the model classes and environment-based configuration. */
class ModelAndConfigTest {

  @Test
  void meetingModeAcceptsCommonSpellings() {
    assertEquals(MeetingMode.ONLINE, MeetingMode.parse("online"));
    assertEquals(MeetingMode.IN_PERSON, MeetingMode.parse(" In person "));
    assertEquals(MeetingMode.IN_PERSON, MeetingMode.parse("in-person"));
    assertEquals(MeetingMode.HYBRID, MeetingMode.parse("HYBRID"));
  }

  @Test
  void meetingModeRejectsUnknownOrMissingValues() {
    assertThrows(IllegalArgumentException.class, () -> MeetingMode.parse("zoom"));
    assertThrows(IllegalArgumentException.class, () -> MeetingMode.parse(""));
    assertThrows(IllegalArgumentException.class, () -> MeetingMode.parse(null));
  }

  @Test
  void timeSlotMustStartBeforeItEnds() {
    LocalTime six = LocalTime.of(18, 0);
    assertThrows(IllegalArgumentException.class,
        () -> new TimeSlot(DayOfWeek.MONDAY, six, six));
    assertThrows(IllegalArgumentException.class,
        () -> new TimeSlot(DayOfWeek.MONDAY, six, LocalTime.of(17, 59)));
    assertThrows(IllegalArgumentException.class, () -> new TimeSlot(null, six, six.plusHours(1)));
    assertEquals(six, new TimeSlot(DayOfWeek.MONDAY, six, six.plusMinutes(1)).startTime());
  }

  @Test
  void timeSlotsAreWrittenAsHoursAndMinutesButReadWithOrWithoutSeconds() throws Exception {
    ObjectMapper json = Json.mapper();
    TimeSlot slot = new TimeSlot(DayOfWeek.TUESDAY, LocalTime.of(18, 0), LocalTime.of(21, 30));

    assertEquals(
        "{\"day\":\"TUESDAY\",\"startTime\":\"18:00\",\"endTime\":\"21:30\"}",
        json.writeValueAsString(slot));
    assertEquals(slot, json.readValue(
        "{\"day\":\"TUESDAY\",\"startTime\":\"18:00:00\",\"endTime\":\"21:30:00\"}",
        TimeSlot.class));
  }

  @Test
  void configDefaultsToLocalServiceAndFirstIterationPaths() {
    ClientConfig config = ClientConfig.fromMap(Map.of());

    assertEquals("http://localhost:8080", config.baseUrl());
    assertEquals("/api/", config.preferencesPath());
  }

  @Test
  void configReadsServiceLocationFromEnvironment() {
    ClientConfig config =
        ClientConfig.fromMap(
            Map.of(
                "STUDYMATE_BASE_URL", "https://studymate.example.com ",
                "STUDYMATE_PREFERENCES_PATH", "/api/preferences"));

    assertEquals("https://studymate.example.com", config.baseUrl());
    assertEquals("/api/preferences", config.preferencesPath());
    assertEquals("https://studymate.example.com", config.createApi().baseUrl().toString());
  }
}
