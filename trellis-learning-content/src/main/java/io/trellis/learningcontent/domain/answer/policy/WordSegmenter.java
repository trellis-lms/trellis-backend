package io.trellis.learningcontent.domain.answer.policy;

import com.ibm.icu.text.BreakIterator;
import com.ibm.icu.text.RuleBasedBreakIterator;
import com.ibm.icu.util.ULocale;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The words of a sentence as the browser's {@code Intl.Segmenter} finds them: the same ICU word
 * rules, dictionaries included, so Chinese and Japanese split where the page split them.
 */
public final class WordSegmenter {
  /** Building a break iterator is far costlier than copying one. */
  private static final Map<String, BreakIterator> PROTOTYPES = new ConcurrentHashMap<>();

  private WordSegmenter() {}

  /** Words of a sentence only, in order. */
  public static List<String> wordsOf(final String text, final String language) {
    final BreakIterator words =
        PROTOTYPES
            .computeIfAbsent(
                language, tag -> BreakIterator.getWordInstance(ULocale.forLanguageTag(tag)))
            .clone();
    words.setText(text);
    final List<String> found = new ArrayList<>();
    int start = words.first();
    for (int end = words.next(); end != BreakIterator.DONE; end = words.next()) {
      if (words.getRuleStatus() >= RuleBasedBreakIterator.WORD_NONE_LIMIT) {
        found.add(text.substring(start, end));
      }
      start = end;
    }
    return found;
  }
}
