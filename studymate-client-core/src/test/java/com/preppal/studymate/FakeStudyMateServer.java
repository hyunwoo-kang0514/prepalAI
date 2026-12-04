/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 */

package com.preppal.studymate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Test double: an in-memory HTTP server that follows the StudyMate API contract documented in
 * the main README (paths, status codes, idempotency). Used to test the client without the real
 * service or a database. It is not a reimplementation of the service's matching logic: find
 * returns recruiting, non-full groups with the same course and meeting mode, in creation order.
 */
public final class FakeStudyMateServer implements AutoCloseable {

  private final ObjectMapper json = new ObjectMapper();
  private final HttpServer server;
  private final Map<Long, ObjectNode> students = new LinkedHashMap<>();
  private final Map<Long, ObjectNode> preferences = new LinkedHashMap<>();
  private final Map<Long, ObjectNode> groups = new LinkedHashMap<>();
  private final List<String> requestLog = new ArrayList<>();
  private String lastBody = "";
  private long nextStudentId = 1;
  private long nextGroupId = 1;

  /** Starts the server on a free local port. */
  public FakeStudyMateServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/", this::handle);
    server.start();
  }

  public String baseUrl() {
    return "http://127.0.0.1:" + server.getAddress().getPort();
  }

  /** "METHOD path" of every request received, in order. */
  public synchronized List<String> requestLog() {
    return List.copyOf(requestLog);
  }

  /** Raw body of the most recent request. */
  public synchronized String lastBody() {
    return lastBody;
  }

  @Override
  public void close() {
    server.stop(0);
  }

  // ---------------------------------------------------------------- routing

  private synchronized void handle(HttpExchange ex) throws IOException {
    String method = ex.getRequestMethod();
    String path = ex.getRequestURI().getPath();
    String query = ex.getRequestURI().getQuery();
    lastBody = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    requestLog.add(method + " " + path + (query == null ? "" : "?" + query));
    try {
      route(ex, method, path, query);
    } catch (RuntimeException e) {
      send(ex, 500, "text/plain", "fake server error: " + e);
    }
  }

  private void route(HttpExchange ex, String method, String path, String query)
      throws IOException {
    if (method.equals("GET") && path.equals("/api/health")) {
      send(ex, 200, "text/plain", "StudyMate API is running");
    } else if (method.equals("POST") && path.equals("/api/students")) {
      registerStudent(ex);
    } else if (method.equals("POST") && path.equals("/api/")) {
      createPreference(ex);
    } else if (method.equals("POST") && path.equals("/api/groups")) {
      createGroup(ex);
    } else if (method.equals("GET") && path.equals("/api/find")) {
      find(ex, query);
    } else if (method.equals("POST") && path.equals("/api/join")) {
      join(ex);
    } else if (method.equals("POST") && path.equals("/api/leave")) {
      leave(ex);
    } else if (path.matches("/api/\\d+") && (method.equals("GET") || method.equals("PUT"))) {
      preferenceItem(ex, method, Long.parseLong(path.substring("/api/".length())));
    } else {
      send(ex, 404, "text/plain", "no route");
    }
  }

  // ---------------------------------------------------------------- endpoints

  private void registerStudent(HttpExchange ex) throws IOException {
    JsonNode body = json.readTree(lastBody);
    for (String field : List.of("studentId", "name", "email", "school", "major")) {
      if (!body.hasNonNull(field) || body.get(field).asText().isBlank()) {
        send(ex, 400, "text/plain", "Invalid student information");
        return;
      }
    }
    if (body.path("year").asInt(0) < 1) {
      send(ex, 400, "text/plain", "Invalid student information");
      return;
    }
    String studentId = body.get("studentId").asText();
    if (students.values().stream().anyMatch(s -> s.get("studentId").asText().equals(studentId))) {
      send(ex, 409, "text/plain", "Student ID already registered");
      return;
    }
    ObjectNode student = (ObjectNode) body.deepCopy();
    student.put("id", nextStudentId++);
    student.put("apiKey", UUID.randomUUID().toString());
    students.put(student.get("id").asLong(), student);
    sendJson(ex, 201, student);
  }

  private void createPreference(HttpExchange ex) throws IOException {
    if (authenticate(ex) == null) {
      return;
    }
    JsonNode body = json.readTree(lastBody);
    if (!body.hasNonNull("id")) {
      send(ex, 400, "text/plain", "");
      return;
    }
    long id = body.get("id").asLong();
    if (!students.containsKey(id)) {
      send(ex, 404, "text/plain", "");
      return;
    }
    preferences.put(id, (ObjectNode) body.deepCopy());
    sendJson(ex, 201, preferences.get(id));
  }

  private void preferenceItem(HttpExchange ex, String method, long id) throws IOException {
    if (authenticate(ex) == null) {
      return;
    }
    if (!preferences.containsKey(id)) {
      send(ex, 404, "text/plain", "");
      return;
    }
    if (method.equals("PUT")) {
      ObjectNode updated = (ObjectNode) json.readTree(lastBody).deepCopy();
      updated.put("id", id);
      preferences.put(id, updated);
    }
    sendJson(ex, 200, preferences.get(id));
  }

  private void createGroup(HttpExchange ex) throws IOException {
    if (authenticate(ex) == null) {
      return;
    }
    JsonNode body = json.readTree(lastBody);
    List<String> allowed =
        List.of(
            "creatorStudentId", "name", "course", "maxMembers", "schedules", "studyStyles",
            "meetingMode");
    var fields = body.fieldNames();
    while (fields.hasNext()) {
      String field = fields.next();
      if (!allowed.contains(field)) {
        send(ex, 400, "application/json", "{\"error\":\"Unknown field " + field + "\"}");
        return;
      }
    }
    if (body.path("maxMembers").asInt(0) < 2) {
      send(ex, 400, "application/json", "{\"error\":\"maxMembers must be at least 2.\"}");
      return;
    }
    ObjectNode creator = students.get(body.path("creatorStudentId").asLong(-1));
    if (creator == null) {
      send(ex, 404, "application/json", "{\"error\":\"Student not found\"}");
      return;
    }
    ObjectNode group = (ObjectNode) body.deepCopy();
    group.remove("creatorStudentId");
    group.put("groupId", nextGroupId++);
    group.put("school", creator.get("school").asText());
    group.putArray("memberIds").add(creator.get("studentId").asText());
    group.put("numMembers", 1);
    group.put("recruiting", true);
    groups.put(group.get("groupId").asLong(), group);
    sendJson(ex, 200, group);
  }

  private void find(HttpExchange ex, String query) throws IOException {
    if (authenticate(ex) == null) {
      return;
    }
    if (query == null || !query.startsWith("studentId=")) {
      send(ex, 400, "text/plain", "");
      return;
    }
    long id = Long.parseLong(query.substring("studentId=".length()));
    if (!students.containsKey(id)) {
      send(ex, 404, "text/plain", "");
      return;
    }
    ObjectNode pref = preferences.get(id);
    if (pref == null) {
      send(ex, 400, "text/plain", "");
      return;
    }
    ArrayNode result = json.createArrayNode();
    for (ObjectNode g : groups.values()) {
      boolean sameCourse = g.get("course").asText().equals(pref.path("course").asText());
      boolean sameMode = g.get("meetingMode").asText().equals(pref.path("meetingMode").asText());
      boolean open = g.get("numMembers").asInt() < g.get("maxMembers").asInt();
      if (sameCourse && sameMode && open && result.size() < 3) {
        result.add(g);
      }
    }
    sendJson(ex, 200, result);
  }

  private void join(HttpExchange ex) throws IOException {
    if (authenticate(ex) == null) {
      return;
    }
    JsonNode body = json.readTree(lastBody);
    ObjectNode student = students.get(body.path("studentId").asLong(-1));
    ObjectNode group = groups.get(body.path("groupId").asLong(-1));
    if (student == null || group == null) {
      send(ex, 400, "text/plain", "");
      return;
    }
    String sid = student.get("studentId").asText();
    if (contains((ArrayNode) group.get("memberIds"), sid)) {
      sendJson(ex, 200, group);
      return;
    }
    if (group.get("numMembers").asInt() >= group.get("maxMembers").asInt()) {
      send(ex, 400, "text/plain", "");
      return;
    }
    ((ArrayNode) group.get("memberIds")).add(sid);
    group.put("numMembers", group.get("numMembers").asInt() + 1);
    sendJson(ex, 200, group);
  }

  private void leave(HttpExchange ex) throws IOException {
    ObjectNode caller = authenticate(ex);
    if (caller == null) {
      return;
    }
    JsonNode body = json.readTree(lastBody);
    ObjectNode student = students.get(body.path("studentId").asLong(-1));
    ObjectNode group = groups.get(body.path("groupId").asLong(-1));
    if (student == null || group == null) {
      send(ex, 404, "text/plain", "");
      return;
    }
    if (caller != student) {
      send(ex, 403, "text/plain", "");
      return;
    }
    ArrayNode members = (ArrayNode) group.get("memberIds");
    String sid = student.get("studentId").asText();
    for (int i = members.size() - 1; i >= 0; i--) {
      if (members.get(i).asText().equals(sid)) {
        members.remove(i);
        group.put("numMembers", group.get("numMembers").asInt() - 1);
      }
    }
    sendJson(ex, 200, group);
  }

  // ---------------------------------------------------------------- helpers

  /** Returns the calling student, or sends 400/401 and returns null. */
  private ObjectNode authenticate(HttpExchange ex) throws IOException {
    String key = ex.getRequestHeaders().getFirst("X-API-KEY");
    if (key == null) {
      send(ex, 400, "text/plain", "");
      return null;
    }
    for (ObjectNode s : students.values()) {
      if (s.get("apiKey").asText().equals(key)) {
        return s;
      }
    }
    send(ex, 401, "text/plain", "");
    return null;
  }

  private static boolean contains(ArrayNode array, String value) {
    for (JsonNode node : array) {
      if (node.asText().equals(value)) {
        return true;
      }
    }
    return false;
  }

  private void sendJson(HttpExchange ex, int status, JsonNode body) throws IOException {
    send(ex, status, "application/json", json.writeValueAsString(body));
  }

  private static void send(HttpExchange ex, int status, String type, String body)
      throws IOException {
    byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
    ex.getResponseHeaders().set("Content-Type", type);
    ex.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
    if (bytes.length > 0) {
      try (OutputStream out = ex.getResponseBody()) {
        out.write(bytes);
      }
    }
    ex.close();
  }
}
