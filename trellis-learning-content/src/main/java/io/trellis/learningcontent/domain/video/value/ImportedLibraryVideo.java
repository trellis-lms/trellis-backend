package io.trellis.learningcontent.domain.video.value;

import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import java.time.Instant;

/** A video the learner opened before the library lived on the server, with when they did. */
public record ImportedLibraryVideo(LibraryVideoDetails details, Instant lastOpenedAt) {
  public ImportedLibraryVideo {
    Checks.notNull(details, LearningContentMessages.Fields.DETAILS);
    Checks.notNull(lastOpenedAt, LearningContentMessages.Fields.LAST_OPENED_AT);
  }
}
