package io.trellis.learningcontent.domain.answer.policy;

import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/** Spanish, Portuguese and Italian: reformed spellings, short forms, accents and percent words. */
final class RomanceRules {
  /** Spellings the 2010 reform dropped, still common in print, and the usual abbreviations. */
  private static final Map<String, String> SPANISH_WORDS =
      Map.ofEntries(
          Map.entry("sólo", "solo"),
          Map.entry("éste", "este"),
          Map.entry("ésta", "esta"),
          Map.entry("éstos", "estos"),
          Map.entry("éstas", "estas"),
          Map.entry("ése", "ese"),
          Map.entry("ésa", "esa"),
          Map.entry("ésos", "esos"),
          Map.entry("ésas", "esas"),
          Map.entry("aquél", "aquel"),
          Map.entry("aquélla", "aquella"),
          Map.entry("aquéllos", "aquellos"),
          Map.entry("aquéllas", "aquellas"),
          Map.entry("guión", "guion"),
          Map.entry("sr", "señor"),
          Map.entry("sra", "señora"),
          Map.entry("dr", "doctor"),
          Map.entry("ud", "usted"),
          Map.entry("uds", "ustedes"));

  private static final Map<String, String> PORTUGUESE_WORDS =
      Map.of("sr", "senhor", "sra", "senhora", "dr", "doutor");

  /** Italian says both accents on a final vowel alike, and writers mix them. */
  private static final Map<Integer, String> GRAVE_FOR =
      Map.of(
          (int) 'á', "à",
          (int) 'é', "è",
          (int) 'í', "ì",
          (int) 'ó', "ò",
          (int) 'ú', "ù");

  static final UnaryOperator<TracedText> SPANISH =
      compose(
          List.of(
              new WordTable(SPANISH_WORDS, RomanceRules::isWordPart),
              new PercentWords(
                  List.of("por ciento"), NumberWords.of(AnswerLanguages.ES), word -> word)));

  static final UnaryOperator<TracedText> PORTUGUESE =
      compose(
          List.of(
              new LetterTable(Map.of((int) 'ü', "u")),
              new WordTable(PORTUGUESE_WORDS, RomanceRules::isWordPart),
              new PercentWords(
                  List.of("por cento"), NumberWords.of(AnswerLanguages.PT), word -> word)));

  static final UnaryOperator<TracedText> ITALIAN =
      compose(
          List.of(
              new LetterTable(GRAVE_FOR),
              new PercentWords(
                  List.of("per cento"),
                  NumberWords.of(AnswerLanguages.IT),
                  RomanceRules::foldAcute)));

  private RomanceRules() {}

  private static boolean isWordPart(final int codePoint) {
    return Chars.isLetterMarkOrNumber(codePoint) || codePoint == Chars.APOSTROPHE;
  }

  private static String foldAcute(final String word) {
    final StringBuilder folded = new StringBuilder(word.length());
    word.codePoints()
        .forEach(
            codePoint -> {
              final String grave = GRAVE_FOR.get(codePoint);
              if (grave == null) {
                folded.appendCodePoint(codePoint);
              } else {
                folded.append(grave);
              }
            });
    return folded.toString();
  }

  /** The rules one after the other. */
  static UnaryOperator<TracedText> compose(final List<UnaryOperator<TracedText>> rules) {
    final List<UnaryOperator<TracedText>> steps = List.copyOf(rules);
    return text -> {
      TracedText next = text;
      for (final UnaryOperator<TracedText> step : steps) {
        next = step.apply(next);
      }
      return next;
    };
  }
}
