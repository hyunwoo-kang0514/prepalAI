/*
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 * (Reformatted to Google Java Style and documented; behavior unchanged.)
 */

package com.preppal.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point of the PrepPal web app (port 8081 by default). */
@SpringBootApplication
public class PreppalAppApplication {

  /**
   * Starts the app.
   *
   * @param args command-line arguments passed to Spring Boot
   */
  public static void main(String[] args) {
    SpringApplication.run(PreppalAppApplication.class, args);
  }
}
