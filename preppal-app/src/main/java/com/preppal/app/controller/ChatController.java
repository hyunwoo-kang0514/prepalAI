/*
 * Written by Hyunwoo Kang (POST /tutor/chat).
 * AI-generated parts: completed with Claude Code (Anthropic) on 2026-12-04, reviewed by
 * Hyunwoo Kang: history and reset endpoints, Javadoc.
 */

package com.preppal.app.controller;

import com.preppal.app.dto.ChatMessageRequest;
import com.preppal.app.dto.ChatMessageResponse;
import com.preppal.app.dto.ChatTurn;
import com.preppal.app.service.ChatService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints of the AI Chat tab. HTTP only: errors become {"error": "..."} in
 * {@link ErrorHandler}.
 */
@RestController
@RequestMapping("/tutor")
public class ChatController {

  private final ChatService chatService;

  public ChatController(ChatService chatService) {
    this.chatService = chatService;
  }

  /**
   * POST /tutor/chat: answers one chat message, remembering the earlier messages.
   *
   * @param request the user's message (empty or too-long messages are rejected with 400)
   * @return the tutor's reply
   */
  @PostMapping("/chat")
  public ChatMessageResponse chat(@RequestBody ChatMessageRequest request) {
    return new ChatMessageResponse(chatService.reply(request.message()));
  }

  /** GET /tutor/history: the conversation so far, oldest first. */
  @GetMapping("/history")
  public List<ChatTurn> history() {
    return chatService.history();
  }

  /** POST /tutor/reset: starts a new conversation. */
  @PostMapping("/reset")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void reset() {
    chatService.reset();
  }
}
