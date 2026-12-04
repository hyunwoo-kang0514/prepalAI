/*
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.app;

import com.preppal.studymate.session.StudyMateSession;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Starts the whole application. Spring AI's Anthropic starter needs an API key at startup, so a
 * fake one is set here (the chat is not used yet). The session is mocked so the test never reads
 * or writes the developer's ~/.preppal/state.json.
 */
@SpringBootTest(properties = "spring.ai.anthropic.api-key=test-not-a-real-key")
class PreppalAppApplicationTests {

  @MockitoBean StudyMateSession session;

  @Test
  void contextLoads() {}
}
