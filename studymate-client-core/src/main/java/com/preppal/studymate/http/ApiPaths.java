/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 */
package com.preppal.studymate.http;

/**
 * Endpoint paths of the StudyMate API, kept in one place so a path change on the service side
 * (for example moving preferences from /api to /api/preferences) is a one-line change here or a
 * configuration value, not an edit across the client.
 *
 * @param health GET liveness path
 * @param students POST registration path
 * @param preferences base path for preferences: POST {@code base + "/"}, GET/PUT {@code base +
 *     "/{id}"}
 * @param groups POST create-group path
 * @param find GET find-compatible-groups path (takes ?studentId=)
 * @param join POST join path
 * @param leave POST leave path
 */
public record ApiPaths(
    String health,
    String students,
    String preferences,
    String groups,
    String find,
    String join,
    String leave) {

  /** Paths of the StudyMate service as of the first iteration (preferences under /api). */
  public static ApiPaths defaults() {
    return new ApiPaths(
        "/api/health",
        "/api/students",
        "/api",
        "/api/groups",
        "/api/find",
        "/api/join",
        "/api/leave");
  }

  /** Returns a copy with a different preference base path, e.g. "/api/preferences". */
  public ApiPaths withPreferences(String preferenceBase) {
    return new ApiPaths(health, students, preferenceBase, groups, find, join, leave);
  }

  String preferenceCollection() {
    return stripTrailingSlash(preferences) + "/";
  }

  String preferenceItem(long studentDbId) {
    return stripTrailingSlash(preferences) + "/" + studentDbId;
  }

  private static String stripTrailingSlash(String path) {
    return path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
  }
}
