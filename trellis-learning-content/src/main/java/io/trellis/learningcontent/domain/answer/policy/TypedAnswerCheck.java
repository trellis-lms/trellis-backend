package io.trellis.learningcontent.domain.answer.policy;

import io.trellis.learningcontent.domain.answer.model.TypedAnswerResult;
import java.util.ArrayList;
import java.util.List;

/** Judges what a learner typed for a review card against its word and its base form. */
public final class TypedAnswerCheck {
  private static final char VIETNAMESE_D = 'đ';
  private static final char VIETNAMESE_CAPITAL_D = 'Đ';
  private static final String PLAIN_D = "d";

  private TypedAnswerCheck() {}

  /**
   * @param lemma the word's base form, the surface itself when it has none
   * @param pronunciation the card's readings: kana and romaji for a word, one piece each for a line
   */
  public static TypedAnswerResult check(
      final String typed,
      final String surface,
      final String lemma,
      final List<String> pronunciation,
      final String language) {
    final String key = AnswerKey.of(typed, language);
    if (key.isEmpty()) {
      return TypedAnswerResult.WRONG;
    }
    final List<String> forms = new ArrayList<>();
    for (final String form : List.of(surface, lemma == null ? surface : lemma)) {
      if (!isDigitForWord(typed, form, language)) {
        forms.add(form);
      }
    }
    final List<String> keys = forms.stream().map(form -> AnswerKey.of(form, language)).toList();
    if (keys.contains(key) || isReading(typed, surface, pronunciation, language)) {
      return TypedAnswerResult.RIGHT;
    }
    // Both the spelling and the key without marks: "schon" for "schön" differs from its key
    // "schoen".
    final String plainTyped = withoutMarks(typed);
    final String plainKey = withoutMarks(key);
    final boolean near =
        forms.stream().anyMatch(form -> withoutMarks(form).equals(plainTyped))
            || keys.stream().anyMatch(form -> withoutMarks(form).equals(plainKey));
    return near ? TypedAnswerResult.NEAR : TypedAnswerResult.WRONG;
  }

  /** The stored reading answers a Japanese card for a kanji word, when it is typed in kana. */
  private static boolean isReading(
      final String typed,
      final String surface,
      final List<String> pronunciation,
      final String language) {
    if (!AnswerLanguages.baseOf(language).equals(AnswerLanguages.JA)
        || Chars.countHan(surface) == 0
        || !isKanaOnly(typed)) {
      return false;
    }
    // A looked-up word keeps its kana and its romaji; a saved sentence one text cut into pieces.
    final String key = AnswerKey.of(typed, language);
    final List<String> readings = new ArrayList<>();
    readings.add(String.join("", pronunciation));
    readings.addAll(pronunciation);
    return readings.stream()
        .anyMatch(reading -> !reading.isEmpty() && AnswerKey.of(reading, language).equals(key));
  }

  private static boolean isKanaOnly(final String typed) {
    return !typed.isEmpty()
        && Runs.all(
            typed,
            0,
            typed.length(),
            c ->
                Chars.isHiragana(c)
                    || Chars.isKatakana(c)
                    || (c >= 'ｦ' && c <= 'ﾟ')
                    || Chars.isProlongedSound(c)
                    || Chars.isSpace(c));
  }

  /**
   * Digits typed for a word card that is one number word: "năm" is also a year, so writing numbers
   * as digits, which suits a whole sentence, would accept "5" for it.
   */
  private static boolean isDigitForWord(
      final String typed, final String form, final String language) {
    return hasDecimalDigit(typed)
        && !hasDecimalDigit(form)
        && WordSegmenter.wordsOf(form, language).size() == 1;
  }

  private static boolean hasDecimalDigit(final String text) {
    return text.codePoints().anyMatch(Chars::isDecimalDigit);
  }

  /** Lower case, no accents (Vietnamese đ included), single spaces. */
  private static String withoutMarks(final String value) {
    final String decomposed = Chars.nfd(value);
    final StringBuilder plain = new StringBuilder(decomposed.length());
    decomposed
        .codePoints()
        .filter(c -> !Chars.isMark(c))
        .forEach(
            c -> {
              if (c == VIETNAMESE_D || c == VIETNAMESE_CAPITAL_D) {
                plain.append(PLAIN_D);
              } else {
                plain.appendCodePoint(c);
              }
            });
    return Chars.collapseSpaces(Chars.lower(plain.toString()));
  }
}
