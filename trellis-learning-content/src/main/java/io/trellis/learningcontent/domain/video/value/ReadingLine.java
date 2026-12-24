package io.trellis.learningcontent.domain.video.value;

import java.util.List;

/** The pieces of one caption line. */
public record ReadingLine(List<ReadingPiece> pieces) {
  public ReadingLine {
    pieces = pieces == null ? List.of() : List.copyOf(pieces);
  }

  /** Compared as raw characters: no trimming and no Unicode normalisation. */
  public boolean spells(final String text) {
    final StringBuilder joined = new StringBuilder();
    pieces.forEach(piece -> joined.append(piece.text()));
    return text.contentEquals(joined);
  }

  public boolean readingsFit(final ReadingScript script) {
    return pieces.stream()
        .allMatch(piece -> piece.readings() == null || script.accepts(piece.readings()));
  }
}
