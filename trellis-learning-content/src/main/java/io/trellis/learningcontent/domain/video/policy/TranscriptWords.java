package io.trellis.learningcontent.domain.video.policy;

import io.trellis.learningcontent.domain.video.value.TranscriptWord;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** How the words of a translation are kept: trimmed, and each once per line, whatever its case. */
public final class TranscriptWords {
  private TranscriptWords() {}

  public static List<TranscriptWord> distinct(final List<TranscriptWord> words) {
    final Map<Key, TranscriptWord> kept = new LinkedHashMap<>();
    for (final TranscriptWord word : words) {
      final String text = word.word().strip();
      kept.putIfAbsent(
          new Key(text.toLowerCase(Locale.ROOT), word.lineIndex()),
          new TranscriptWord(text, word.meaning().strip(), word.lineIndex()));
    }
    return List.copyOf(kept.values());
  }

  private record Key(String word, int lineIndex) {}
}
