/*
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.app.dto;

import com.preppal.studymate.session.ClientState;
import java.util.List;

/** Answer of GET /groups/me. Built from the local state without its apiKey. */
public record MeResponse(
    boolean registered, Long studentDbId, String studentId, List<Long> joinedGroupIds) {

  /** Builds the answer from the session state, leaving out the API key. */
  public static MeResponse from(ClientState state) {
    if (!state.isRegistered()) {
      return new MeResponse(false, null, null, List.of());
    }
    return new MeResponse(
        true, state.studentDbId(), state.studentId(), List.copyOf(state.joinedGroupIds()));
  }
}
