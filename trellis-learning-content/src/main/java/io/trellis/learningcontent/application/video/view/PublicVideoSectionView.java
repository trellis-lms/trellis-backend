package io.trellis.learningcontent.application.video.view;

import io.swagger.v3.oas.annotations.media.Schema;
import io.trellis.learningcontent.domain.video.value.PublicVideoTopic;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * One topic of the public list and its first videos.
 *
 * @param count all listed videos of the topic, not only the ones carried here
 */
public record PublicVideoSectionView(
    @Schema(enumAsRef = true) @NotNull PublicVideoTopic topic,
    @NotNull long count,
    @NotNull List<PublicVideoView> items) {}
