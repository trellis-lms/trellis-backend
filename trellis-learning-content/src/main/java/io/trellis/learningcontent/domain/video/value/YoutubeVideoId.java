package io.trellis.learningcontent.domain.video.value;

import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import java.util.regex.Pattern;

/** The 11-character id YouTube gives a video. Also the contract's {@code videoId} pattern. */
public record YoutubeVideoId(String value) {
  private static final Pattern PATTERN = Pattern.compile("^[A-Za-z0-9_-]{11}$");

  public YoutubeVideoId {
    Checks.notNull(value, LearningContentMessages.Fields.VALUE);
    if (!isValid(value)) {
      throw new IllegalArgumentException(LearningContentMessages.YOUTUBE_VIDEO_ID_INVALID);
    }
  }

  public static boolean isValid(final String candidate) {
    return candidate != null && PATTERN.matcher(candidate).matches();
  }
}
