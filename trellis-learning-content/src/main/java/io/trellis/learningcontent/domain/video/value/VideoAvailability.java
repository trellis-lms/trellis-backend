package io.trellis.learningcontent.domain.video.value;

import io.trellis.learningcontent.api.dto.VideoPrivacy;

/** What YouTube allows for a video; a null value is not known. */
public record VideoAvailability(VideoPrivacy privacy, Boolean embeddable, Boolean ageRestricted) {
  public static final VideoAvailability UNKNOWN = new VideoAvailability(null, null, null);
}
