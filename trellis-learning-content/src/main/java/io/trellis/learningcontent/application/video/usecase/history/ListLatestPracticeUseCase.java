package io.trellis.learningcontent.application.video.usecase.history;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.port.PracticeHistoryQueries;
import io.trellis.learningcontent.application.video.support.LibraryVideoIds;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.video.view.LatestPracticeView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The caller's newest answer per exercise kind and segment of one video. A video the learner never
 * practised answers an empty list, exactly like another learner's video would.
 */
@Service
@RequiredArgsConstructor
public class ListLatestPracticeUseCase {
  private final PracticeHistoryQueries queries;
  private final VideoLearners learners;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  // Not read-only: a first visit creates the learner row.
  @Transactional
  @Observed(name = "video.practice.latest")
  public LatestPracticeView execute(final RequestContext ctx, final String videoIdText) {
    return new LatestPracticeView(
        queries.latestPerSegment(learners.resolve(ctx).id(), LibraryVideoIds.require(videoIdText)));
  }
}
