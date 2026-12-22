package io.trellis.learningcontent.domain.video.value;

import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.error.LearningContentMessages;

/**
 * What the library remembers about a video the learner opened. Title is what the library shows; the
 * rest is optional because the player may not know it yet.
 *
 * @param language null when the learner has not picked a study language yet
 * @param transcriptId null until a transcript exists for the video
 */
public record LibraryVideoDetails(
    YoutubeVideoId videoId,
    String title,
    String channelName,
    Integer durationSeconds,
    LanguageCode language,
    Long transcriptId) {
  public LibraryVideoDetails {
    Checks.notNull(videoId, LearningContentMessages.Fields.VIDEO_ID);
    Checks.notBlank(title, LearningContentMessages.Fields.TITLE);
  }
}
