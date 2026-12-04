/*
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 * (Reformatted to Google Java Style and documented; behavior unchanged.)
 */

package com.preppal.app.controller;

import com.preppal.app.dto.ChatMessageRequest;
import com.preppal.app.dto.ChatMessageResponse;
import com.preppal.app.service.ChatService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint of the AI chat tab. Placeholder for now: the chat is not implemented yet and the UI
 * does not call it.
 */
@RestController
public class ChatController {

  private final ChatService chatService;

  public ChatController(ChatService chatService) {
    this.chatService = chatService;
  }

  /**
   * POST /chat: answers one chat message.
   *
   * @param request the user's message
   * @return the reply (empty until the chat is implemented)
   */
  @PostMapping("/chat")
  public ChatMessageResponse chat(@RequestBody ChatMessageRequest request) {
    String reply = chatService.reply(request.message());
    return new ChatMessageResponse(reply);
  }
}
