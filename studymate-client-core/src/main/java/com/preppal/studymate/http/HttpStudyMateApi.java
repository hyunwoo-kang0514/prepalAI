/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.studymate.http;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.preppal.studymate.StudyMateApi;
import com.preppal.studymate.StudyMateApiException;
import com.preppal.studymate.model.NewStudyGroup;
import com.preppal.studymate.model.RegisteredStudent;
import com.preppal.studymate.model.StudentRegistration;
import com.preppal.studymate.model.StudyGroup;
import com.preppal.studymate.model.StudyPreference;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * {@link StudyMateApi} over HTTP using the JDK HTTP client. The service location is a constructor
 * argument, so the same client works against localhost, the cloud deployment, or any other
 * service implementing the same endpoints.
 */
public class HttpStudyMateApi implements StudyMateApi {

  private static final String API_KEY_HEADER = "X-API-KEY";
  private static final int MAX_ERROR_LENGTH = 300;

  private final URI baseUrl;
  private final ApiPaths paths;
  private final HttpClient http;
  private final ObjectMapper json;
  private final Duration timeout;

  /** Creates a client for {@code baseUrl} with default paths and a 15 second timeout. */
  public HttpStudyMateApi(String baseUrl) {
    this(baseUrl, ApiPaths.defaults(), Duration.ofSeconds(15));
  }

  /**
   * Creates a client.
   *
   * @param baseUrl service root such as "http://localhost:8080" or "https://studymate.example"
   * @param paths endpoint paths
   * @param timeout per-request timeout
   */
  public HttpStudyMateApi(String baseUrl, ApiPaths paths, Duration timeout) {
    this.baseUrl = URI.create(stripTrailingSlash(Objects.requireNonNull(baseUrl, "baseUrl")));
    this.paths = Objects.requireNonNull(paths, "paths");
    this.timeout = Objects.requireNonNull(timeout, "timeout");
    this.http = HttpClient.newBuilder().connectTimeout(timeout).build();
    this.json = Json.mapper();
  }

  public URI baseUrl() {
    return baseUrl;
  }

  @Override
  public String health() {
    return send("health", get(paths.health(), null), HttpResponse::body);
  }

  @Override
  public RegisteredStudent registerStudent(StudentRegistration registration) {
    return sendJson(
        "registerStudent", post(paths.students(), null, registration), RegisteredStudent.class);
  }

  @Override
  public StudyPreference createPreference(String apiKey, StudyPreference preference) {
    return sendJson(
        "createPreference",
        post(paths.preferenceCollection(), requireKey(apiKey), preference),
        StudyPreference.class);
  }

  @Override
  public StudyPreference updatePreference(
      String apiKey, long studentDbId, StudyPreference preference) {
    HttpRequest request =
        builder(paths.preferenceItem(studentDbId), requireKey(apiKey))
            .header("Content-Type", "application/json")
            .PUT(body(preference))
            .build();
    return sendJson("updatePreference", request, StudyPreference.class);
  }

  @Override
  public StudyPreference getPreference(String apiKey, long studentDbId) {
    return sendJson(
        "getPreference",
        get(paths.preferenceItem(studentDbId), requireKey(apiKey)),
        StudyPreference.class);
  }

  @Override
  public StudyGroup createGroup(String apiKey, NewStudyGroup group) {
    return sendJson(
        "createGroup", post(paths.groups(), requireKey(apiKey), group), StudyGroup.class);
  }

  @Override
  public List<StudyGroup> findCompatibleGroups(String apiKey, long studentDbId) {
    HttpRequest request = get(paths.find() + "?studentId=" + studentDbId, requireKey(apiKey));
    return send(
        "findCompatibleGroups",
        request,
        response -> read(response.body(), new TypeReference<List<StudyGroup>>() {}));
  }

  @Override
  public StudyGroup joinGroup(String apiKey, long studentDbId, long groupId) {
    return sendJson(
        "joinGroup",
        post(paths.join(), requireKey(apiKey), membership(studentDbId, groupId)),
        StudyGroup.class);
  }

  @Override
  public StudyGroup leaveGroup(String apiKey, long studentDbId, long groupId) {
    return sendJson(
        "leaveGroup",
        post(paths.leave(), requireKey(apiKey), membership(studentDbId, groupId)),
        StudyGroup.class);
  }

  // ---------------------------------------------------------------- request building

  private static Map<String, Long> membership(long studentDbId, long groupId) {
    return Map.of("studentId", studentDbId, "groupId", groupId);
  }

  private HttpRequest get(String path, String apiKey) {
    return builder(path, apiKey).GET().build();
  }

  private HttpRequest post(String path, String apiKey, Object payload) {
    return builder(path, apiKey)
        .header("Content-Type", "application/json")
        .POST(body(payload))
        .build();
  }

  private HttpRequest.Builder builder(String path, String apiKey) {
    HttpRequest.Builder builder =
        HttpRequest.newBuilder(baseUrl.resolve(path))
            .timeout(timeout)
            .header("Accept", "application/json, text/plain");
    if (apiKey != null) {
      builder.header(API_KEY_HEADER, apiKey);
    }
    return builder;
  }

  private HttpRequest.BodyPublisher body(Object payload) {
    try {
      return HttpRequest.BodyPublishers.ofString(
          json.writeValueAsString(payload), StandardCharsets.UTF_8);
    } catch (JsonProcessingException e) {
      throw new IllegalArgumentException("Could not serialize request body: " + e.getMessage(), e);
    }
  }

  private static String requireKey(String apiKey) {
    if (apiKey == null || apiKey.isBlank()) {
      throw new IllegalArgumentException(
          "This call needs an API key. Register the student first to get one.");
    }
    return apiKey;
  }

  // ---------------------------------------------------------------- response handling

  private <T> T sendJson(String operation, HttpRequest request, Class<T> type) {
    return send(operation, request, response -> read(response.body(), type));
  }

  private <T> T send(
      String operation, HttpRequest request, ResponseReader<T> reader) {
    HttpResponse<String> response;
    try {
      response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    } catch (IOException e) {
      throw new StudyMateApiException(
          operation, StudyMateApiException.UNREACHABLE, baseUrl + " (" + e + ")", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new StudyMateApiException(
          operation, StudyMateApiException.UNREACHABLE, "interrupted", e);
    }
    int status = response.statusCode();
    if (status < 200 || status >= 300) {
      String text = errorText(response.body());
      throw new StudyMateApiException(
          operation, status, text.isEmpty() ? hintFor(operation, status) : text, null);
    }
    try {
      return reader.read(response);
    } catch (IOException e) {
      throw new StudyMateApiException(
          operation, status, "unexpected response body: " + truncate(response.body()), e);
    }
  }

  private <T> T read(String body, Class<T> type) throws IOException {
    return json.readValue(body, type);
  }

  private <T> T read(String body, TypeReference<T> type) throws IOException {
    return json.readValue(body, type);
  }

  /**
   * Extracts a readable message from an error body. The service answers with plain text, with
   * {"error": "..."} or with Spring's default error JSON, depending on the endpoint.
   */
  private String errorText(String body) {
    if (body == null || body.isBlank()) {
      return "";
    }
    JsonNode node = parseOrNull(body);
    if (node != null && node.isObject()) {
      for (String field : new String[] {"message", "error", "detail"}) {
        JsonNode value = node.get(field);
        if (value != null && value.isTextual() && !value.asText().isBlank()) {
          return truncate(value.asText());
        }
      }
    }
    return truncate(body.trim());
  }

  /** Parses the body as JSON, or returns null if it is plain text. */
  private JsonNode parseOrNull(String body) {
    try {
      return json.readTree(body);
    } catch (JsonProcessingException e) {
      return null;
    }
  }

  /**
   * The real service answers several failures with an empty body (checked against it on
   * 2026-12-04): join returns 400 for a missing or full group, find returns 400 when the student
   * has no preference yet. Without a hint the user would only see "rejected as invalid".
   */
  private static String hintFor(String operation, int status) {
    if (status != 400) {
      return "";
    }
    return switch (operation) {
      case "joinGroup" -> "the group does not exist or is already full";
      case "findCompatibleGroups" -> "save a study preference before searching";
      default -> "";
    };
  }

  private static String truncate(String text) {
    return text.length() <= MAX_ERROR_LENGTH ? text : text.substring(0, MAX_ERROR_LENGTH) + "...";
  }

  private static String stripTrailingSlash(String url) {
    return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
  }

  @FunctionalInterface
  private interface ResponseReader<T> {
    T read(HttpResponse<String> response) throws IOException;
  }
}
