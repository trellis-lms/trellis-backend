package io.trellis.learningcontent.domain.answer.policy;

import java.util.Locale;
import java.util.Set;

/** The base language tags the answer rules know; any other language gets the common rules only. */
final class AnswerLanguages {
  static final String DE = "de";
  static final String EN = "en";
  static final String ES = "es";
  static final String FR = "fr";
  static final String IT = "it";
  static final String JA = "ja";
  static final String KO = "ko";
  static final String PT = "pt";
  static final String RU = "ru";
  static final String VI = "vi";
  static final String ZH = "zh";

  /**
   * Compared character by character: Chinese and Japanese have no spaces, Korean spacing varies.
   */
  private static final Set<String> BY_CHARACTER = Set.of(ZH, JA, KO);

  private AnswerLanguages() {}

  /** The part of a language tag before the region, in lower case: "zh" of "zh-TW". */
  static String baseOf(final String language) {
    final int dash = language.indexOf('-');
    return (dash < 0 ? language : language.substring(0, dash)).toLowerCase(Locale.ROOT);
  }

  static boolean isByCharacter(final String language) {
    return BY_CHARACTER.contains(baseOf(language));
  }
}
