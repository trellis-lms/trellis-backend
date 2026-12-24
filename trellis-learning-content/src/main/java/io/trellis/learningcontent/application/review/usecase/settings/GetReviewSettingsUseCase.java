package io.trellis.learningcontent.application.review.usecase.settings;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.mapper.ReviewSettingsMapper;
import io.trellis.learningcontent.application.review.view.ReviewSettingsView;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The signed-in learner's review settings, made with the defaults on first use. */
@Service
@RequiredArgsConstructor
public class GetReviewSettingsUseCase {
  private final VideoLearners learners;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "review.settings.get")
  public ReviewSettingsView execute(final RequestContext ctx) {
    return ReviewSettingsMapper.toView(learners.resolve(ctx));
  }
}
