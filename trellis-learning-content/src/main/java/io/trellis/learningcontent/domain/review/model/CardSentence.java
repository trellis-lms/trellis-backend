package io.trellis.learningcontent.domain.review.model;

import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.util.List;

/**
 * Where a sentence card comes from.
 *
 * @param transcriptId the stored transcript the sentence was read in; null for one only the browser
 *     held
 * @param videoTitle copied, so the card still names its video after the video leaves the library; a
 *     video's own title can be longer than a card keeps, and is cut
 * @param spokenInVideo false when the transcript is a translation, so the video's sound is not this
 *     sentence
 * @param readingPieces how the sentence is read, copied from the transcript's readings; empty while
 *     there are none
 */
public record CardSentence(
    YoutubeVideoId videoId,
    Long transcriptId,
    long startMs,
    long endMs,
    String videoTitle,
    boolean spokenInVideo,
    List<ReadingPiece> readingPieces) {
  private static final int TITLE_KEPT = 300;

  public CardSentence {
    Checks.notNull(videoId, LearningContentMessages.Fields.VIDEO_ID);
    videoTitle = videoTitle == null ? "" : cut(videoTitle);
    readingPieces = readingPieces == null ? List.of() : List.copyOf(readingPieces);
  }

  private static String cut(final String title) {
    return title.codePointCount(0, title.length()) <= TITLE_KEPT
        ? title
        : title.substring(0, title.offsetByCodePoints(0, TITLE_KEPT));
  }
}
