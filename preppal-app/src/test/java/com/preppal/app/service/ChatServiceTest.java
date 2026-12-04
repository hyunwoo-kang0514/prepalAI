/*
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.app.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.preppal.app.dto.ChatTurn;
import com.preppal.studymate.StudyMateApiException;
import com.preppal.studymate.model.StudyPreference;
import com.preppal.studymate.session.StudyMateSession;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.metadata.ChatGenerationMetadata;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

/**
 * Runs the real Spring AI ChatClient, memory advisor and system prompt against a fake model that
 * records each prompt it receives and answers with canned text. No network, no API key.
 */
class ChatServiceTest {

  private final List<Prompt> prompts = new ArrayList<>();
  private String nextReply = "Recursion is a function calling itself. Quick check: what stops it?";
  private String nextFinishReason = "end_turn";
  private RuntimeException nextFailure;

  private StudyMateSession session;
  private ChatService tutor;

  /** Fake model: records the prompt, then answers or fails as the test set up. */
  private final ChatModel fakeModel = new ChatModel() {
    @Override
    public ChatResponse call(Prompt prompt) {
      prompts.add(prompt);
      if (nextFailure != null) {
        throw nextFailure;
      }
      return new ChatResponse(List.of(new Generation(
          new AssistantMessage(nextReply),
          ChatGenerationMetadata.builder().finishReason(nextFinishReason).build())));
    }
  };

  @BeforeEach
  void setUp() {
    session = mock(StudyMateSession.class);
    tutor = new ChatService(
        ChatClient.builder(fakeModel), MessageWindowChatMemory.builder().build(), session);
  }

  private Prompt lastPrompt() {
    return prompts.get(prompts.size() - 1);
  }

  private String systemText(Prompt prompt) {
    return prompt.getInstructions().stream()
        .filter(m -> m.getMessageType() == MessageType.SYSTEM)
        .map(Message::getText)
        .findFirst()
        .orElse("");
  }

  @Test
  void replyReturnsTheModelTextAndSendsTheTutorRules() {
    String reply = tutor.reply("What is recursion?");

    assertEquals(nextReply, reply);
    String system = systemText(lastPrompt());
    assertTrue(system.contains("You are PrepPal's exam tutor"));
    assertTrue(system.contains("You cannot join, leave, create or search study groups"));
    assertTrue(lastPrompt().getUserMessage().getText().contains("What is recursion?"));
  }

  @Test
  void unregisteredStudentGetsNoCourseContextAndStudyMateIsNotCalled() {
    when(session.isRegistered()).thenReturn(false);

    tutor.reply("Hi");

    assertFalse(systemText(lastPrompt()).contains("currently studying"));
    verify(session, never()).preference();
  }

  @Test
  void savedPreferenceAddsTheCourseToTheSystemPrompt() {
    when(session.isRegistered()).thenReturn(true);
    when(session.preference()).thenReturn(Optional.of(
        new StudyPreference(5L, "COMS4156", "ONLINE", 4, List.of("focused"), List.of())));

    tutor.reply("Help me review");

    assertTrue(systemText(lastPrompt()).contains("The student is currently studying COMS4156."));
  }

  @Test
  void studyMateFailureDoesNotStopTheTutor() {
    when(session.isRegistered()).thenReturn(true);
    when(session.preference())
        .thenThrow(new StudyMateApiException("getPreference", 0, "down", null));

    assertEquals(nextReply, tutor.reply("Help me review"));
    assertFalse(systemText(lastPrompt()).contains("currently studying"));
  }

  @Test
  void earlierMessagesAreSentAgainAndShownInHistory() {
    tutor.reply("What is recursion?");
    nextReply = "A base case stops it.";
    tutor.reply("And what stops it?");

    String secondPrompt = lastPrompt().getInstructions().toString();
    assertTrue(secondPrompt.contains("What is recursion?"));
    assertTrue(secondPrompt.contains("Recursion is a function calling itself"));
    assertEquals(
        List.of(
            new ChatTurn("user", "What is recursion?"),
            new ChatTurn("tutor",
                "Recursion is a function calling itself. Quick check: what stops it?"),
            new ChatTurn("user", "And what stops it?"),
            new ChatTurn("tutor", "A base case stops it.")),
        tutor.history());
  }

  @Test
  void resetForgetsTheConversation() {
    tutor.reply("What is recursion?");

    tutor.reset();
    tutor.reply("New topic");

    assertEquals(2, tutor.history().size());
    assertFalse(lastPrompt().getInstructions().toString().contains("What is recursion?"));
  }

  @Test
  void replyCutOffByTokenLimitGetsNotice() {
    nextFinishReason = "max_tokens";

    String reply = tutor.reply("Explain everything about databases");

    assertTrue(reply.startsWith(nextReply));
    assertTrue(reply.endsWith(ChatService.CUT_OFF_NOTICE));
  }

  @Test
  void modelFailureBecomesTutorUnavailable() {
    nextFailure = new IllegalStateException("connection reset");

    TutorUnavailableException e =
        assertThrows(TutorUnavailableException.class, () -> tutor.reply("Hi"));

    assertEquals("The AI tutor could not answer right now. Please try again.", e.getMessage());
  }

  @Test
  void failedQuestionIsNotKeptInTheConversation() {
    tutor.reply("What is recursion?");
    nextFailure = new IllegalStateException("rate limited");
    assertThrows(TutorUnavailableException.class, () -> tutor.reply("Unanswered question"));

    nextFailure = null;
    tutor.reply("Asked again later");

    String prompt = lastPrompt().getInstructions().toString();
    assertFalse(prompt.contains("Unanswered question"));
    assertTrue(prompt.contains("What is recursion?"));
    assertEquals(4, tutor.history().size());
  }

  @Test
  void failureOnTheFirstQuestionLeavesAnEmptyConversation() {
    nextFailure = new IllegalStateException("no key");

    assertThrows(TutorUnavailableException.class, () -> tutor.reply("Hi"));

    assertTrue(tutor.history().isEmpty());
  }

  @Test
  void emptyModelReplyBecomesTutorUnavailable() {
    nextReply = " ";

    assertThrows(TutorUnavailableException.class, () -> tutor.reply("Hi"));
  }
}
