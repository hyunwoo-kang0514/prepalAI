/*
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.app.dto;

import java.util.List;

/** Answer of GET /groups/mine: ids of groups joined or created through this client. */
public record MyGroupsResponse(List<Long> groupIds) {}
