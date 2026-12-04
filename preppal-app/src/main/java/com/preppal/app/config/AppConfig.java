/*
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.app.config;

import com.preppal.studymate.session.ClientConfig;
import com.preppal.studymate.session.StudyMateSession;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires the StudyMate wrapper into Spring. The service location and the state folder come from
 * STUDYMATE_BASE_URL, STUDYMATE_PREFERENCES_PATH and PREPPAL_HOME (see the client README).
 */
@Configuration
public class AppConfig {

  /** The account of this PrepPal instance's user. Its API key never leaves the backend. */
  @Bean
  public StudyMateSession studyMateSession() {
    return ClientConfig.fromEnvironment().openSession();
  }
}
