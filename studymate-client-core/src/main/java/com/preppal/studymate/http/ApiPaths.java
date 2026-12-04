/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.studymate.http;

/**
 * Endpoint paths of the StudyMate API, kept in one place so a path change on the service side
 * (for example moving preferences from /api to /api/preferences) is a one-line change here or a
 * configuration value, not an edit across the client.
 *
 * @param health GET liveness path
 * @param students POST registration path
 * @param preferences preference path. POST (create) uses it exactly as given; GET/PUT use it
 *     without a trailing slash plus {@code "/{id}"}. The real service creates preferences at
 *     {@code POST /api/} (with the slash; {@code POST /api} is 404), so the default is "/api/".
 *     If the service moves them to /api/preferences, set "/api/preferences".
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

  /** Paths of the StudyMate service as of the first iteration (preferences under /api/). */
  public static ApiPaths defaults() {
    return new ApiPaths(
        "/api/health",
        "/api/students",
        "/api/",
        "/api/groups",
        "/api/find",
        "/api/join",
        "/api/leave");
  }

  /** Returns a copy with a different preference base path, e.g. "/api/preferences". */
  public ApiPaths withPreferences(String preferenceBase) {
    return new ApiPaths(health, students, preferenceBase, groups, find, join, leave);
  }

  /** POST path for creating a preference: the configured value, unchanged. */
  String preferenceCollection() {
    return preferences;
  }

  /** GET/PUT path for one student's preference: base without trailing slash + "/{id}". */
  String preferenceItem(long studentDbId) {
    return stripTrailingSlash(preferences) + "/" + studentDbId;
  }

  private static String stripTrailingSlash(String path) {
    return path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
  }
}
