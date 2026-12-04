/*
 * AI-generated: written with Claude Code (Anthropic) on 2026-12-04, reviewed by Hyunwoo Kang.
 */

package com.preppal.app.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The study styles PrepPal lets users pick. StudyMate matches styles by exact string, so free text
 * ("Focused", "focus") would silently miss groups; offering a fixed set keeps searches and created
 * groups comparable. The values are the ones the StudyMate team uses in its docs and fixtures, and
 * its MatchingService assumes three styles in total.
 */
public final class StudyStyles {

  /** Every allowed style, in display order. */
  public static final List<String> ALL = List.of("collaborative", "focused", "independent");

  private StudyStyles() {}

  /**
   * Returns the styles trimmed and lower-cased, without duplicates, in the order given.
   *
   * @throws IllegalArgumentException if none is given or one is not in {@link #ALL}
   */
  public static List<String> normalize(List<String> styles) {
    List<String> result = new ArrayList<>();
    if (styles != null) {
      for (String style : styles) {
        if (style == null || style.isBlank()) {
          continue;
        }
        String value = style.trim().toLowerCase(Locale.ROOT);
        if (!ALL.contains(value)) {
          throw new IllegalArgumentException(
              "Unknown study style \"" + style.trim() + "\". Choose from " + String.join(", ", ALL)
                  + ".");
        }
        if (!result.contains(value)) {
          result.add(value);
        }
      }
    }
    if (result.isEmpty()) {
      throw new IllegalArgumentException(
          "Choose at least one study style: " + String.join(", ", ALL) + ".");
    }
    return result;
  }
}
