/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 */

package com.preppal.studymate.http;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalTimeSerializer;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Shared Jackson configuration for talking to the service and for local state files. */
public final class Json {

  private Json() {}

  /**
   * Returns a mapper that writes times as "14:00", omits null fields (the service rejects some
   * unexpected fields) and ignores unknown response fields, so the client keeps working if the
   * service adds fields later.
   */
  public static ObjectMapper mapper() {
    // Write "14:00" like the API docs; reading still accepts "14:00" and "14:00:00".
    JavaTimeModule time = new JavaTimeModule();
    time.addSerializer(
        LocalTime.class, new LocalTimeSerializer(DateTimeFormatter.ofPattern("HH:mm")));
    return new ObjectMapper()
        .registerModule(time)
        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
        .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
        .setSerializationInclusion(JsonInclude.Include.NON_NULL);
  }
}
