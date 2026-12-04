/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 */

package com.preppal.studymate.session;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * What one client instance remembers between runs: who its user is on the service, and which
 * groups that user joined through this client. The service has no "list my groups" endpoint, so
 * the client keeps that list itself.
 *
 * @param studentDbId numeric database id returned at registration
 * @param studentId the student's own id such as "ab1234" (used in group member lists)
 * @param apiKey the key sent as X-API-KEY; identifies this client instance's user
 * @param joinedGroupIds groups joined through this client and not left since
 */
public record ClientState(
    Long studentDbId, String studentId, String apiKey, Set<Long> joinedGroupIds) {

  /** Normalizes a null group set to an empty, insertion-ordered one. */
  public ClientState {
    joinedGroupIds =
        joinedGroupIds == null ? new LinkedHashSet<>() : new LinkedHashSet<>(joinedGroupIds);
  }

  /** A state with no registered user. */
  public static ClientState empty() {
    return new ClientState(null, null, null, null);
  }

  public boolean isRegistered() {
    return studentDbId != null && apiKey != null && !apiKey.isBlank();
  }

  ClientState withJoined(long groupId) {
    Set<Long> groups = new LinkedHashSet<>(joinedGroupIds);
    groups.add(groupId);
    return new ClientState(studentDbId, studentId, apiKey, groups);
  }

  ClientState withLeft(long groupId) {
    Set<Long> groups = new LinkedHashSet<>(joinedGroupIds);
    groups.remove(groupId);
    return new ClientState(studentDbId, studentId, apiKey, groups);
  }
}
