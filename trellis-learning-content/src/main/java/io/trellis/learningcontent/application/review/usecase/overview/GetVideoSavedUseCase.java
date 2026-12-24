package io.trellis.learningcontent.application.review.usecase.overview;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.port.ReviewQueries;
import io.trellis.learningcontent.application.review.view.VideoSavedView;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What the learner saved from one video: its words, by sentence, and its sentence cards. */
@Service
@RequiredArgsConstructor
public class GetVideoSavedUseCase {
  private final VideoLearners learners;
  private final ReviewQueries queries;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  // Not read-only: a first visit creates the learner row.
  @Transactional
  @Observed(name = "review.video.saved")
  public VideoSavedView execute(final RequestContext ctx, final String videoId) {
    final Violations violations = new Violations();
    violations.check(
        YoutubeVideoId.isValid(videoId),
        "videoId",
        VideoValidationCodes.INVALID,
        "videoId must be an 11-character YouTube id");
    violations.throwIfAny();
    return queries.savedInVideo(learners.resolve(ctx).id(), videoId);
  }
}
