package io.trellis.learningcontent.application.video.usecase.history;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.port.PracticeHistoryQueries;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.video.view.PracticeHistoryEntryView;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One keyset page of the caller's own practice answers, newest first. */
@Service
@RequiredArgsConstructor
public class ListPracticeHistoryUseCase {
  private final PracticeHistoryQueries queries;
  private final VideoLearners learners;
  private final ValidationPipeline<PracticeHistoryRequest> validationPipeline;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  // Not read-only: a first visit creates the learner row.
  @Transactional
  @Observed(name = "video.practice.history.list")
  public CursorPage<PracticeHistoryEntryView> execute(
      final RequestContext ctx, final PracticeHistoryRequest request) {
    validationPipeline.validate(ctx, request);

    final YoutubeVideoId videoId =
        request.videoId() == null ? null : new YoutubeVideoId(request.videoId());
    return queries.page(
        learners.resolve(ctx).id(), videoId, request.kind(), request.after(), request.first());
  }
}
