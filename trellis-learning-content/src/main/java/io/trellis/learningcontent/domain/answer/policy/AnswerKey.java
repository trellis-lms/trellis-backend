package io.trellis.learningcontent.domain.answer.policy;

import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Two texts with the same key are the same answer: they sound alike and differ only in how they are
 * written. Accents, tones and voicing marks are kept, because they change what is said. The key is
 * built in steps: fold, clean, then the language's own rules.
 */
public final class AnswerKey {
  private static final String APOSTROPHE = "'";
  private static final String SPACE = " ";
  private static final String NOTHING = "";
  private static final String KEPT_SYMBOLS = "%#&@";
  private static final String NUMBER_MARKS = ".,:";
  private static final String TYPOGRAPHIC_APOSTROPHES = "\u2018\u2019\u02bc\u2032";

  private static final Map<String, UnaryOperator<TracedText>> LANGUAGE_RULES =
      Map.ofEntries(
          Map.entry(
              AnswerLanguages.DE,
              new LetterTable(
                  Map.of((int) 'ß', "ss", (int) 'ä', "ae", (int) 'ö', "oe", (int) 'ü', "ue"))),
          Map.entry(AnswerLanguages.EN, new EnglishRules()),
          Map.entry(AnswerLanguages.ES, RomanceRules.SPANISH),
          Map.entry(
              AnswerLanguages.FR,
              new LetterTable(
                  Map.of((int) 'œ', "oe", (int) 'æ', "ae", (int) 'î', "i", (int) 'û', "u"))),
          Map.entry(AnswerLanguages.IT, RomanceRules.ITALIAN),
          Map.entry(AnswerLanguages.JA, HanRules.JAPANESE),
          Map.entry(AnswerLanguages.KO, new KoreanRules()),
          Map.entry(AnswerLanguages.PT, RomanceRules.PORTUGUESE),
          Map.entry(
              AnswerLanguages.RU,
              RomanceRules.compose(
                  List.of(
                      new LetterTable(Map.of((int) 'ё', "е")),
                      new PercentWords(
                          List.of("процента", "процентов", "процент"),
                          NumberWords.of(AnswerLanguages.RU),
                          word -> word.replace("ё", "е"))))),
          Map.entry(AnswerLanguages.VI, new VietnameseRules()),
          Map.entry(AnswerLanguages.ZH, HanRules.CHINESE));

  /** Rules that read the punctuation the common rules are about to drop. */
  private static final Map<String, UnaryOperator<TracedText>> RULES_BEFORE_PUNCTUATION =
      Map.of(AnswerLanguages.IT, new ItalianTypedAccents());

  private AnswerKey() {}

  public static String of(final String text, final String language) {
    final String value = trace(text, language).value();
    return AnswerLanguages.baseOf(language).equals(AnswerLanguages.KO)
        ? Chars.withoutSpaces(value)
        : value;
  }

  /**
   * The key of a text with each character's place in the original. Punctuation goes before the
   * language rules run, so they read the same words with or without it, and a key reads as itself.
   * Korean keeps its spaces here: they tell where a number word starts.
   */
  static TracedText trace(final String text, final String language) {
    final String base = AnswerLanguages.baseOf(language);
    TracedText traced =
        TracedText.of(text)
            .mapCodePoints(c -> TYPOGRAPHIC_APOSTROPHES.indexOf(c) >= 0 ? APOSTROPHE : null);
    final UnaryOperator<TracedText> early = RULES_BEFORE_PUNCTUATION.get(base);
    if (early != null) {
      traced = early.apply(traced);
    }
    traced = withoutPunctuation(traced);
    traced = oneSpaceBetweenWords(traced);
    if (base.equals(AnswerLanguages.JA) || base.equals(AnswerLanguages.ZH)) {
      traced = withoutSpacesByCjk(traced);
    }
    final UnaryOperator<TracedText> rules = LANGUAGE_RULES.get(base);
    if (rules != null) {
      traced = rules.apply(traced);
    }
    // Last, so that a number a rule has just written joins its sign too.
    return joinPercent(traced);
  }

  /**
   * Punctuation as a space, except what changes the meaning or the sound: % # & @, an apostrophe
   * inside a word and a mark between two digits (7:30, 1.5).
   */
  private static TracedText withoutPunctuation(final TracedText text) {
    final String value = text.value();
    return text.mapCodePointsAt(
        (codePoint, index) -> {
          if (!Chars.isPunctuation(codePoint) || KEPT_SYMBOLS.indexOf(codePoint) >= 0) {
            return null;
          }
          final int before = Chars.before(value, index);
          final int after = Chars.at(value, index + Character.charCount(codePoint));
          final boolean inWord =
              codePoint == Chars.APOSTROPHE
                  && Chars.isLetterOrMark(before)
                  && Chars.isLetter(after);
          final boolean inNumber =
              NUMBER_MARKS.indexOf(codePoint) >= 0
                  && Chars.isNumber(before)
                  && Chars.isNumber(after);
          return inWord || inNumber ? null : SPACE;
        });
  }

  /** Every run of white space as one space, none at either end. */
  private static TracedText oneSpaceBetweenWords(final TracedText text) {
    final String value = text.value();
    final TracedText.Rewrite collapsed = text.rewrite();
    for (final Runs.Run run : Runs.of(value, Chars::isSpace)) {
      collapsed.replace(run.start(), run.end(), SPACE);
    }
    final TracedText single = collapsed.done();
    final String spaced = single.value();
    final TracedText.Rewrite trimmed = single.rewrite();
    if (!spaced.isEmpty() && spaced.charAt(0) == Chars.SPACE) {
      trimmed.replace(0, 1, NOTHING);
    }
    if (spaced.length() > 1 && spaced.charAt(spaced.length() - 1) == Chars.SPACE) {
      trimmed.replace(spaced.length() - 1, spaced.length(), NOTHING);
    }
    return trimmed.done();
  }

  /** Spaces carry nothing next to kanji or kana; "1 2" keeps its space. */
  private static TracedText withoutSpacesByCjk(final TracedText text) {
    final String value = text.value();
    return text.mapCodePointsAt(
        (codePoint, index) ->
            codePoint == Chars.SPACE
                    && (Chars.isCjk(Chars.before(value, index))
                        || Chars.isCjk(Chars.at(value, index + 1)))
                ? NOTHING
                : null);
  }

  /** "50 %" as "50%". */
  static TracedText joinPercent(final TracedText text) {
    final String value = text.value();
    final TracedText.Rewrite rewrite = text.rewrite();
    for (final Runs.Run run : Runs.of(value, Chars::isSpace)) {
      if (Chars.isNumber(Chars.before(value, run.start())) && Chars.at(value, run.end()) == '%') {
        rewrite.replace(run.start(), run.end(), NOTHING);
      }
    }
    return rewrite.done();
  }
}
