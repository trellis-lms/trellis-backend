package io.trellis.learningcontent.web.rest.dto.publiclibrary;

import io.swagger.v3.oas.annotations.media.Schema;
import io.trellis.learningcontent.api.dto.VideoKind;
import io.trellis.learningcontent.domain.video.value.PublicVideoTopic;
import jakarta.validation.constraints.AssertTrue;

/** What an admin chose; a part left out stays as it is, and the topic {@code OTHER} is no topic. */
public record ChooseVideoGroupsRequest(
    @Schema(enumAsRef = true) PublicVideoTopic topic, VideoKind kind) {
  @AssertTrue
  boolean isChoosingSomething() {
    return topic != null || kind != null;
  }
}
