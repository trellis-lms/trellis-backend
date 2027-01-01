package io.trellis.learningcontent.web.rest.dto.publiclibrary;

import io.trellis.learningcontent.api.dto.CefrLevel;
import io.trellis.learningcontent.api.dto.VideoKind;
import io.trellis.learningcontent.api.dto.VideoPrivacy;
import io.trellis.learningcontent.domain.review.model.WordTopic;
import io.trellis.learningcontent.domain.video.value.SortDetail;
import io.trellis.learningcontent.domain.video.value.SpokenLanguage;
import io.trellis.learningcontent.domain.video.value.VideoAvailability;
import io.trellis.learningcontent.domain.video.value.VideoGroups;
import io.trellis.learningcontent.domain.video.value.VideoSortOutcome;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * The worker's answer. The three groups replace what was stored, so a null one clears it; an
 * availability field the worker does not know is left out and keeps what was stored.
 *
 * @param spokenLanguage the language heard in the video, as any BCP 47 tag; left out when the
 *     worker is not sure, which keeps what was stored
 * @param outcome how the attempt ended, and {@code detail} what explains it
 */
public record RecordVideoGroupsRequest(
    VideoKind kind,
    WordTopic topic,
    CefrLevel level,
    @Valid AvailabilityRequest availability,
    @Size(max = 35) @Pattern(regexp = SpokenLanguage.TAG_PATTERN) String spokenLanguage,
    VideoSortOutcome outcome,
    @Valid SortDetailRequest detail) {

  public record AvailabilityRequest(
      VideoPrivacy privacy, Boolean embeddable, Boolean ageRestricted) {
    public VideoAvailability toAvailability() {
      return new VideoAvailability(privacy, embeddable, ageRestricted);
    }
  }

  public VideoGroups toGroups() {
    return new VideoGroups(kind, topic, level);
  }

  public SortDetail toDetail() {
    return detail == null ? null : detail.toDetail();
  }

  public SpokenLanguage toSpokenLanguage() {
    return SpokenLanguage.of(spokenLanguage).orElse(null);
  }

  public VideoAvailability toAvailability() {
    return availability == null ? VideoAvailability.UNKNOWN : availability.toAvailability();
  }
}
