package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.domain.review.model.WordTopic;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * One topic of the public list and its first videos.
 *
 * @param count all listed videos of the topic, not only the ones carried here
 */
public record PublicVideoSectionView(
    @NotNull WordTopic topic, @NotNull long count, @NotNull List<PublicVideoView> items) {}
