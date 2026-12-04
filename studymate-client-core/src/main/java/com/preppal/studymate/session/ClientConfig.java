/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.studymate.session;

import com.preppal.studymate.http.ApiPaths;
import com.preppal.studymate.http.HttpStudyMateApi;
import java.time.Duration;
import java.util.Map;

/**
 * Client settings read from environment variables. Pointing the client at another service is
 * configuration only. The variables are:
 *
 * <ul>
 *   <li>{@code STUDYMATE_BASE_URL}: service root (default http://localhost:8080)
 *   <li>{@code STUDYMATE_PREFERENCES_PATH}: preference base path (default /api)
 *   <li>{@code PREPPAL_HOME}: folder for this instance's state file (default ~/.preppal)
 * </ul>
 */
public record ClientConfig(String baseUrl, String preferencesPath) {

  public static final String DEFAULT_BASE_URL = "http://localhost:8080";

  /** Reads the configuration from the process environment. */
  public static ClientConfig fromEnvironment() {
    return fromMap(System.getenv());
  }

  /** Reads the configuration from the given variables (used by tests). */
  public static ClientConfig fromMap(Map<String, String> env) {
    String baseUrl = env.getOrDefault("STUDYMATE_BASE_URL", "");
    String prefs = env.getOrDefault("STUDYMATE_PREFERENCES_PATH", "");
    return new ClientConfig(
        baseUrl.isBlank() ? DEFAULT_BASE_URL : baseUrl.trim(),
        prefs.isBlank() ? ApiPaths.defaults().preferences() : prefs.trim());
  }

  /** Builds the HTTP API client for this configuration. */
  public HttpStudyMateApi createApi() {
    return new HttpStudyMateApi(
        baseUrl, ApiPaths.defaults().withPreferences(preferencesPath), Duration.ofSeconds(15));
  }

  /** Opens the session of this instance's user, using the default state file location. */
  public StudyMateSession openSession() {
    return new StudyMateSession(createApi(), ClientStateStore.defaultLocation());
  }
}
