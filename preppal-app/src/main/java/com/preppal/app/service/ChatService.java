/*
 * Written by Hyunwoo Kang (structure, system prompt, memory, course context).
 * AI-generated parts: completed with Claude Code (Anthropic) on 2026-12-04, reviewed by
 * Hyunwoo Kang: error handling (and dropping unanswered questions from memory), cut-off
 * notice, history, formatting and Javadoc.
 */

package com.preppal.app.service;

import com.preppal.app.dto.ChatTurn;
import com.preppal.studymate.session.StudyMateSession;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.stereotype.Service;

/**
 * AI exam tutor. Keeps one conversation per client instance.
 *
 * <p>The tutor never changes StudyMate data. Its only StudyMate call is a read of the student's
 * saved preference, to mention the course they are studying.
 */
@Service
public class ChatService {

  /** This client has one user, so one conversation is enough. */
  private static final String CONVERSATION_ID = "default";

  /** Role and rules the tutor always follows. */
  private static final String SYSTEM_PROMPT = """
      You are PrepPal's exam tutor for students.
      - Help the student understand course material and prepare for exams.
      - Explain step by step, use short examples, and end with one quick check question.
      - You cannot join, leave, create or search study groups, and you must never say that
        you did. If asked about study group functionality, tell the student to use the
        "Study Groups" tab.
      - Stay on studying. Politely decline unrelated requests only talk about study not the others.
      """;

  /** Added to a reply that hit the token limit, so the student knows it is incomplete. */
  static final String CUT_OFF_NOTICE =
      "\n\n_(My answer was cut off here. Ask me to continue.)_";

  private final ChatClient chatClient;
  private final ChatMemory chatMemory;
  private final StudyMateSession session;

  /**
   * Creates the tutor.
   *
   * @param builder Spring AI chat client builder (configured by the Anthropic starter)
   * @param chatMemory where the conversation is remembered
   * @param session this client's StudyMate account, read only for the course context
   */
  public ChatService(ChatClient.Builder builder, ChatMemory chatMemory, StudyMateSession session) {
    this.chatMemory = chatMemory;
    this.session = session;
    this.chatClient = builder
        .defaultSystem(SYSTEM_PROMPT)
        .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
        .build();
  }

  /**
   * Answers one message, remembering the earlier messages of the conversation.
   *
   * @throws TutorUnavailableException if the model could not be called
   */
  public String reply(String message) {
    ChatResponse response;
    try {
      response = chatClient.prompt()
          .system(s -> s.text(SYSTEM_PROMPT + courseContext()))
          .user(message)
          .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, CONVERSATION_ID))
          .call()
          .chatResponse();
    } catch (RuntimeException e) {
      forgetUnansweredQuestion(message);
      throw new TutorUnavailableException(e);
    }
    Generation result = response == null ? null : response.getResult();
    String text = result == null ? null : result.getOutput().getText();
    if (text == null || text.isBlank()) {
      throw new TutorUnavailableException(new IllegalStateException("empty reply"));
    }
    return wasCutOff(result) ? text + CUT_OFF_NOTICE : text;
  }

  /**
   * The memory advisor saves the question before calling the model. If the call fails, remove
   * that question again, so later requests do not carry questions that were never answered.
   */
  private void forgetUnansweredQuestion(String message) {
    List<Message> messages = new ArrayList<>(chatMemory.get(CONVERSATION_ID));
    if (messages.isEmpty()) {
      return;
    }
    Message last = messages.get(messages.size() - 1);
    if (last.getMessageType() == MessageType.USER && message.equals(last.getText())) {
      messages.remove(messages.size() - 1);
      chatMemory.clear(CONVERSATION_ID);
      if (!messages.isEmpty()) {
        chatMemory.add(CONVERSATION_ID, messages);
      }
    }
  }

  /** The conversation so far, oldest first, for showing it again after a page reload. */
  public List<ChatTurn> history() {
    return chatMemory.get(CONVERSATION_ID).stream()
        .filter(m -> m.getMessageType() == MessageType.USER
            || m.getMessageType() == MessageType.ASSISTANT)
        .map(m -> new ChatTurn(
            m.getMessageType() == MessageType.USER ? "user" : "tutor", m.getText()))
        .toList();
  }

  /** Forgets the conversation so the next message starts fresh. */
  public void reset() {
    chatMemory.clear(CONVERSATION_ID);
  }

  /** True if the model stopped because it reached the max-tokens limit. */
  private static boolean wasCutOff(Generation result) {
    String reason = result.getMetadata().getFinishReason();
    return reason != null && reason.toLowerCase(Locale.ROOT).contains("max_tokens");
  }

  /** Adds the student's course from their saved StudyMate preference, if there is one. */
  private String courseContext() {
    if (!session.isRegistered()) {
      return "";
    }
    try {
      return session.preference()
          .map(p -> "\nThe student is currently studying " + p.course() + ".")
          .orElse("");
    } catch (RuntimeException e) {
      return ""; // StudyMate down: tutor still works without the course context
    }
  }
}
