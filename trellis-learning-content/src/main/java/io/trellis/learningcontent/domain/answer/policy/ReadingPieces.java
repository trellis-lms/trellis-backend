package io.trellis.learningcontent.domain.answer.policy;

import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import java.util.ArrayList;
import java.util.List;

/** The reading pieces of a part of a line. */
public final class ReadingPieces {
  private ReadingPieces() {}

  /**
   * The pieces of {@code text.substring(from, to)}, or null when there are none. A piece with a
   * reading that reaches over an edge loses it: part of a word is not read as the whole word.
   */
  public static List<ReadingPiece> between(
      final String text, final List<ReadingPiece> pieces, final int from, final int to) {
    final List<ReadingPiece> matching = AnswerAlignment.matchingPieces(text, pieces);
    if (matching == null) {
      return null;
    }
    final List<ReadingPiece> found = new ArrayList<>();
    int start = 0;
    for (final ReadingPiece piece : matching) {
      final int end = start + piece.text().length();
      if (start >= from && end <= to) {
        found.add(piece);
      } else if (start < to && end > from) {
        found.add(
            new ReadingPiece(
                text.substring(Math.max(start, from), Math.min(end, to)), null, false));
      }
      start = end;
    }
    return found.isEmpty() ? null : found;
  }
}
