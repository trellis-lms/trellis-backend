package io.trellis.learningcontent.domain.review.model;

import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Instant;

/**
 * A sentence a word card was met in. A card keeps every one, so the same word is met in several
 * contexts; one sentence of a video is added once.
 *
 * @param id null before it is saved
 */
public record CardSource(
    Long id,
    Long cardId,
    long learnerId,
    String sentence,
    YoutubeVideoId videoId,
    Long transcriptId,
    long startMs,
    long endMs,
    Instant createdAt) {
  public CardSource {
    Checks.notNull(sentence, LearningContentMessages.Fields.SENTENCE);
    Checks.notNull(videoId, LearningContentMessages.Fields.VIDEO_ID);
    Checks.notNull(createdAt, LearningContentMessages.Fields.CREATED_AT);
  }

  public CardSource ofCard(final Long nextCardId) {
    return new CardSource(
        id, nextCardId, learnerId, sentence, videoId, transcriptId, startMs, endMs, createdAt);
  }

  public CardSource ofCard(final long card) {
    return new CardSource(
        id, card, learnerId, sentence, videoId, transcriptId, startMs, endMs, createdAt);
  }
}
