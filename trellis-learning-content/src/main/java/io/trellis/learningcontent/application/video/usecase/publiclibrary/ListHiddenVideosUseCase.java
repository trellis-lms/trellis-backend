package io.trellis.learningcontent.application.video.usecase.publiclibrary;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.OffsetPage;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.security.PublicVideoPermissions;
import io.trellis.learningcontent.application.video.port.PublicVideoQueries;
import io.trellis.learningcontent.application.video.view.HiddenVideoPageView;
import io.trellis.learningcontent.application.video.view.HiddenVideoView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What admins have taken off the public list. */
@Service
@RequiredArgsConstructor
public class ListHiddenVideosUseCase {
  private final PublicVideoQueries queries;

  @SecurityAudited(value = SecurityAction.VIDEO_MODERATION, recordSuccess = false)
  @RequiresPermission(anyOf = PublicVideoPermissions.MODERATE)
  @Transactional(readOnly = true)
  @Observed(name = "video.public.hidden.list")
  public HiddenVideoPageView execute(
      final RequestContext ctx, final PublicVideoPageRequest request) {
    final OffsetPage<HiddenVideoView> page = queries.pageHidden(request.page(), request.size());
    return new HiddenVideoPageView(page.items(), page.page(), page.size(), page.total());
  }
}
