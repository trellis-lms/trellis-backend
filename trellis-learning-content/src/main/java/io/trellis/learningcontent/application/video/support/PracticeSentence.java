package io.trellis.learningcontent.application.video.support;

import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import java.util.List;

/**
 * The sentence an exercise was done on, as the server holds it: answers are graded against this
 * text, never one the browser sent.
 *
 * @param language the sentence's language, which decides how answers are compared
 * @param transcriptId null for a sentence that lives only in the browser (listening mode)
 * @param pieces the line's readings when they spell {@code text} exactly, else null
 * @param reviewCardId the review card the exercise was done for, else null
 * @param held whether the text came from the server; a browser's text is only kept, never graded
 */
public record PracticeSentence(
    String videoId,
    String language,
    Long transcriptId,
    long startMs,
    long endMs,
    String text,
    List<ReadingPiece> pieces,
    Long reviewCardId,
    boolean held) {

  /** A sentence only the browser holds: kept for a self-rated answer, never graded. */
  public static PracticeSentence ofBrowser(
      final String videoId,
      final String language,
      final long startMs,
      final long endMs,
      final String text) {
    return new PracticeSentence(videoId, language, null, startMs, endMs, text, null, null, false);
  }
}
