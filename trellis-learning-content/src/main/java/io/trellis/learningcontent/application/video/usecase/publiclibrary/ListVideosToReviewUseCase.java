package io.trellis.learningcontent.application.video.usecase.publiclibrary;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.OffsetPage;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.security.PublicVideoPermissions;
import io.trellis.learningcontent.application.video.port.PublicVideoQueries;
import io.trellis.learningcontent.application.video.view.PublicVideoView;
import io.trellis.learningcontent.application.video.view.VideoReviewPageView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Listed videos that were guessed, could not be sorted or failed, and no admin has chosen for. */
@Service
@RequiredArgsConstructor
public class ListVideosToReviewUseCase {
  private final PublicVideoQueries queries;

  @SecurityAudited(value = SecurityAction.VIDEO_MODERATION, recordSuccess = false)
  @RequiresPermission(anyOf = PublicVideoPermissions.MODERATE)
  @Transactional(readOnly = true)
  @Observed(name = "video.public.review.list")
  public VideoReviewPageView execute(
      final RequestContext ctx, final PublicVideoPageRequest request) {
    final OffsetPage<PublicVideoView> page = queries.pageToReview(request.page(), request.size());
    return new VideoReviewPageView(page.items(), page.page(), page.size(), page.total());
  }
}
