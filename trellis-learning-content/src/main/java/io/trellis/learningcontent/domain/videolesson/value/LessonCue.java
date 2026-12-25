package io.trellis.learningcontent.domain.videolesson.value;

import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import java.util.List;

/**
 * One line of the lesson's captions.
 *
 * @param translation what the line means, or null when nobody wrote it
 * @param readingPieces empty, or pieces that joined together are {@code text}
 * @param flag null when nothing needs a second look
 */
public record LessonCue(
    long startMs,
    long endMs,
    String text,
    String translation,
    List<ReadingPiece> readingPieces,
    CueFlag flag) {
  public LessonCue {
    readingPieces = readingPieces == null ? List.of() : List.copyOf(readingPieces);
  }
}
