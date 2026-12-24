package io.trellis.learningcontent.application.review.usecase.managing;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.port.ReviewQueries;
import io.trellis.learningcontent.application.review.view.ReviewCardTotalsView;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The learner's cards by bucket, for the home's bar and the list's filters. */
@Service
@RequiredArgsConstructor
public class GetReviewCardTotalsUseCase {
  private final VideoLearners learners;
  private final ReviewQueries queries;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  // Not read-only: a first visit creates the learner row.
  @Transactional
  @Observed(name = "review.cards.totals")
  public ReviewCardTotalsView execute(final RequestContext ctx) {
    return queries.totals(learners.resolve(ctx).id());
  }
}
