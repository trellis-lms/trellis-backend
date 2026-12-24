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
 * @param videoTitle copied, so the card still names its video after the video leaves the library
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
  public CardSentence {
    Checks.notNull(videoId, LearningContentMessages.Fields.VIDEO_ID);
    videoTitle = videoTitle == null ? "" : videoTitle;
    readingPieces = readingPieces == null ? List.of() : List.copyOf(readingPieces);
  }
}
