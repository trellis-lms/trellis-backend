package io.trellis.learningcontent.domain.answer.policy;

import com.ibm.icu.lang.UCharacter;
import com.ibm.icu.lang.UCharacterCategory;
import com.ibm.icu.lang.UScript;
import com.ibm.icu.text.Normalizer2;
import com.ibm.icu.util.ULocale;

/**
 * The character classes the rules read, from ICU so they follow the same Unicode version as the
 * browser. Positions are UTF-16 indexes; a class is asked of the code point there.
 */
final class Chars {
  static final int NONE = -1;
  static final char SPACE = ' ';
  static final char APOSTROPHE = '\'';

  private static final Normalizer2 NFC = Normalizer2.getNFCInstance();
  private static final Normalizer2 NFD = Normalizer2.getNFDInstance();
  private static final Normalizer2 NFKC = Normalizer2.getNFKCInstance();

  private Chars() {}

  static String nfc(final String text) {
    return NFC.normalize(text);
  }

  static String nfd(final String text) {
    return NFD.normalize(text);
  }

  static String nfkc(final String text) {
    return NFKC.normalize(text);
  }

  static String lower(final String text) {
    return UCharacter.toLowerCase(ULocale.ROOT, text);
  }

  /** The code point that ends right before {@code index}, or {@link #NONE} at the start. */
  static int before(final CharSequence text, final int index) {
    return index <= 0 ? NONE : Character.codePointBefore(text, index);
  }

  /** The code point at {@code index}, or {@link #NONE} at the end. */
  static int at(final CharSequence text, final int index) {
    return index >= text.length() ? NONE : Character.codePointAt(text, index);
  }

  static boolean isLetter(final int codePoint) {
    if (codePoint == NONE) {
      return false;
    }
    final int type = UCharacter.getType(codePoint);
    return type == UCharacterCategory.UPPERCASE_LETTER
        || type == UCharacterCategory.LOWERCASE_LETTER
        || type == UCharacterCategory.TITLECASE_LETTER
        || type == UCharacterCategory.MODIFIER_LETTER
        || type == UCharacterCategory.OTHER_LETTER;
  }

  static boolean isMark(final int codePoint) {
    if (codePoint == NONE) {
      return false;
    }
    final int type = UCharacter.getType(codePoint);
    return type == UCharacterCategory.NON_SPACING_MARK
        || type == UCharacterCategory.ENCLOSING_MARK
        || type == UCharacterCategory.COMBINING_SPACING_MARK;
  }

  static boolean isNumber(final int codePoint) {
    if (codePoint == NONE) {
      return false;
    }
    final int type = UCharacter.getType(codePoint);
    return type == UCharacterCategory.DECIMAL_DIGIT_NUMBER
        || type == UCharacterCategory.LETTER_NUMBER
        || type == UCharacterCategory.OTHER_NUMBER;
  }

  static boolean isDecimalDigit(final int codePoint) {
    return codePoint != NONE
        && UCharacter.getType(codePoint) == UCharacterCategory.DECIMAL_DIGIT_NUMBER;
  }

  static boolean isPunctuation(final int codePoint) {
    if (codePoint == NONE) {
      return false;
    }
    final int type = UCharacter.getType(codePoint);
    return type == UCharacterCategory.CONNECTOR_PUNCTUATION
        || type == UCharacterCategory.DASH_PUNCTUATION
        || type == UCharacterCategory.START_PUNCTUATION
        || type == UCharacterCategory.END_PUNCTUATION
        || type == UCharacterCategory.INITIAL_PUNCTUATION
        || type == UCharacterCategory.FINAL_PUNCTUATION
        || type == UCharacterCategory.OTHER_PUNCTUATION;
  }

  /** {@code 0-9} only, as JavaScript's {@code \d}. */
  static boolean isAsciiDigit(final int codePoint) {
    return codePoint >= '0' && codePoint <= '9';
  }

  /** What JavaScript's {@code \s} matches. */
  static boolean isSpace(final int codePoint) {
    return switch (codePoint) {
      case '\t',
              '\n',
              0x0B,
              '\f',
              '\r',
              ' ',
              0x00A0,
              0x1680,
              0x2028,
              0x2029,
              0x202F,
              0x205F,
              0x3000,
              0xFEFF ->
          true;
      default -> codePoint >= 0x2000 && codePoint <= 0x200A;
    };
  }

  static boolean isLetterOrMark(final int codePoint) {
    return isLetter(codePoint) || isMark(codePoint);
  }

  static boolean isLetterMarkOrNumber(final int codePoint) {
    return isLetter(codePoint) || isMark(codePoint) || isNumber(codePoint);
  }

  static boolean isHan(final int codePoint) {
    return codePoint != NONE && UScript.getScript(codePoint) == UScript.HAN;
  }

  static boolean isHiragana(final int codePoint) {
    return codePoint != NONE && UScript.getScript(codePoint) == UScript.HIRAGANA;
  }

  static boolean isKatakana(final int codePoint) {
    return codePoint != NONE && UScript.getScript(codePoint) == UScript.KATAKANA;
  }

  /** The long vowel mark, used in both kana. */
  static boolean isProlongedSound(final int codePoint) {
    return codePoint == 'ー';
  }

  /** Written without spaces: kanji, kana and the long vowel mark. */
  static boolean isCjk(final int codePoint) {
    return isHan(codePoint)
        || isHiragana(codePoint)
        || isKatakana(codePoint)
        || isProlongedSound(codePoint);
  }

  static int countHan(final String text) {
    int count = 0;
    for (int i = 0; i < text.length(); i += Character.charCount(text.codePointAt(i))) {
      if (isHan(text.codePointAt(i))) {
        count++;
      }
    }
    return count;
  }

  /** {@code String.prototype.trim}: the same white space as {@code \s}, at both ends. */
  static String trim(final String text) {
    int start = 0;
    int end = text.length();
    while (start < end && isSpace(text.charAt(start))) {
      start++;
    }
    while (end > start && isSpace(text.charAt(end - 1))) {
      end--;
    }
    return text.substring(start, end);
  }

  /** Every run of white space as one space, then trimmed. */
  static String collapseSpaces(final String text) {
    final StringBuilder result = new StringBuilder(text.length());
    boolean inSpace = false;
    for (int i = 0; i < text.length(); i++) {
      final char c = text.charAt(i);
      if (isSpace(c)) {
        inSpace = true;
        continue;
      }
      if (inSpace && !result.isEmpty()) {
        result.append(SPACE);
      }
      inSpace = false;
      result.append(c);
    }
    return result.toString();
  }

  /** The text without any white space. */
  static String withoutSpaces(final String text) {
    final StringBuilder result = new StringBuilder(text.length());
    for (int i = 0; i < text.length(); i++) {
      if (!isSpace(text.charAt(i))) {
        result.append(text.charAt(i));
      }
    }
    return result.toString();
  }
}
