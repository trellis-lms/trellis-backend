package io.trellis.learningcontent.application.review.usecase.managing;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.port.ReviewLogRepository;
import io.trellis.learningcontent.application.review.support.ReviewCardLoader;
import io.trellis.learningcontent.application.review.support.ReviewCardViews;
import io.trellis.learningcontent.application.review.view.ReviewCardDetailView;
import io.trellis.learningcontent.application.review.view.ReviewHistoryView;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One card of the learner with its sentences and its answers; another learner's is not found. */
@Service
@RequiredArgsConstructor
public class GetReviewCardUseCase {
  private final VideoLearners learners;
  private final ReviewCardLoader cardLoader;
  private final ReviewCardViews views;
  private final ReviewLogRepository logs;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  // Not read-only: a first visit creates the learner row.
  @Transactional
  @Observed(name = "review.card.get")
  public ReviewCardDetailView execute(final RequestContext ctx, final String id) {
    final VideoLearner learner = learners.resolve(ctx);
    final ReviewCard card = cardLoader.requireOwned(learner.id(), id);
    return new ReviewCardDetailView(
        views.of(card),
        logs.ofCard(card.id(), learner.id()).stream()
            .map(
                log ->
                    new ReviewHistoryView(
                        log.rating(),
                        log.stateBefore(),
                        log.reviewedAt(),
                        log.studyDate(),
                        log.scheduledDays(),
                        log.dueAfter(),
                        log.durationMs(),
                        log.isUndone()))
            .toList());
  }
}
