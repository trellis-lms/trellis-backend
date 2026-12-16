package io.trellis.assessment.domain.policy;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The one definition of "the same answer" for typed answers: Unicode composed, lower case, runs of
 * white space collapsed, ends trimmed. Authoring uses it to reject accepted answers that would
 * collapse into one; grading will use it to compare a learner's text with them.
 */
public final class AnswerNormalizer {
  private static final Pattern WHITESPACE = Pattern.compile("\\s+");

  private AnswerNormalizer() {}

  public static String normalize(final String answer) {
    final String composed = Normalizer.normalize(answer, Normalizer.Form.NFC);
    return WHITESPACE.matcher(composed.toLowerCase(Locale.ROOT)).replaceAll(" ").strip();
  }
}
