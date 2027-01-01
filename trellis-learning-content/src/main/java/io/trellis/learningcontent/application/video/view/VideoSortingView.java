package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.domain.video.value.GroupChoice;
import io.trellis.learningcontent.domain.video.value.SortDetail;
import io.trellis.learningcontent.domain.video.value.VideoSortOutcome;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * How the sorting of one video stands, for an admin. No outcome means none was reported since
 * outcomes are kept; {@code isSorting} that a request is out and unanswered.
 */
public record VideoSortingView(
    @NotNull String videoId,
    VideoSortOutcome outcome,
    SortDetail detail,
    Instant sortedAt,
    @NotNull boolean isSorting,
    @NotNull GroupChoice topicChoice,
    @NotNull GroupChoice kindChoice) {}
