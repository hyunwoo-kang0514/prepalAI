/*
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.app.controller;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.preppal.app.dto.ChatTurn;
import com.preppal.app.service.ChatService;
import com.preppal.app.service.TutorUnavailableException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Checks the /tutor endpoints: JSON in and out, validation and error format. */
@WebMvcTest(ChatController.class)
class ChatControllerTest {

  @Autowired MockMvc mvc;
  @MockitoBean ChatService chatService;

  private org.springframework.test.web.servlet.ResultActions chat(String json) throws Exception {
    return mvc.perform(post("/tutor/chat").contentType(MediaType.APPLICATION_JSON).content(json));
  }

  @Test
  void chatReturnsTheReply() throws Exception {
    when(chatService.reply("What is recursion?")).thenReturn("A function calling itself.");

    chat("{\"message\":\"What is recursion?\"}")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.response").value("A function calling itself."));
  }

  @Test
  void emptyMissingOrTooLongMessagesAre400AndNeverReachTheModel() throws Exception {
    chat("{\"message\":\"   \"}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("Message cannot be empty."));
    chat("{}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("Message cannot be empty."));
    chat("{\"message\":\"" + "x".repeat(1001) + "\"}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("Message cannot be longer than 1000 characters."));

    verifyNoInteractions(chatService);
  }

  @Test
  void messageOfExactlyTheMaximumLengthIsAccepted() throws Exception {
    when(chatService.reply(anyString())).thenReturn("ok");

    chat("{\"message\":\"" + "x".repeat(1000) + "\"}").andExpect(status().isOk());
  }

  @Test
  void modelFailureIs502WithReadableError() throws Exception {
    when(chatService.reply(anyString()))
        .thenThrow(new TutorUnavailableException(new IllegalStateException("boom")));

    chat("{\"message\":\"Hi\"}")
        .andExpect(status().isBadGateway())
        .andExpect(jsonPath("$.error")
            .value("The AI tutor could not answer right now. Please try again."));
  }

  @Test
  void historyListsTheTurns() throws Exception {
    when(chatService.history())
        .thenReturn(List.of(new ChatTurn("user", "Hi"), new ChatTurn("tutor", "Hello!")));

    mvc.perform(get("/tutor/history"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].role").value("user"))
        .andExpect(jsonPath("$[1].text").value("Hello!"));
  }

  @Test
  void resetIs204() throws Exception {
    mvc.perform(post("/tutor/reset")).andExpect(status().isNoContent());

    verify(chatService).reset();
  }
}
