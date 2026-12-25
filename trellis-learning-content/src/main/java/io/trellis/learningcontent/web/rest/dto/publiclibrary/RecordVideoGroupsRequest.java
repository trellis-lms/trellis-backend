package io.trellis.learningcontent.web.rest.dto.publiclibrary;

import io.trellis.learningcontent.api.dto.CefrLevel;
import io.trellis.learningcontent.api.dto.VideoKind;
import io.trellis.learningcontent.api.dto.VideoPrivacy;
import io.trellis.learningcontent.domain.review.model.WordTopic;
import io.trellis.learningcontent.domain.video.value.VideoAvailability;
import io.trellis.learningcontent.domain.video.value.VideoGroups;
import jakarta.validation.Valid;

/**
 * The worker's answer. The three groups replace what was stored, so a null one clears it; an
 * availability field the worker does not know is left out and keeps what was stored.
 */
public record RecordVideoGroupsRequest(
    VideoKind kind, WordTopic topic, CefrLevel level, @Valid AvailabilityRequest availability) {

  public record AvailabilityRequest(
      VideoPrivacy privacy, Boolean embeddable, Boolean ageRestricted) {}

  public VideoGroups toGroups() {
    return new VideoGroups(kind, topic, level);
  }

  public VideoAvailability toAvailability() {
    return availability == null
        ? VideoAvailability.UNKNOWN
        : new VideoAvailability(
            availability.privacy(), availability.embeddable(), availability.ageRestricted());
  }
}
