package io.trellis.learningcontent.domain.video.value;

import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import java.time.Instant;

/** A note the learner wrote before notes lived on the server. */
public record ImportedVideoNote(YoutubeVideoId videoId, long atMs, String body, Instant createdAt) {
  public ImportedVideoNote {
    Checks.notNull(videoId, LearningContentMessages.Fields.VIDEO_ID);
    Checks.notBlank(body, LearningContentMessages.Fields.BODY);
    Checks.notNull(createdAt, LearningContentMessages.Fields.CREATED_AT);
  }
}
