package io.trellis.learningcontent.application.video.usecase.publiclibrary;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.OffsetPage;
import io.trellis.learningcontent.api.security.PublicVideoPermissions;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.port.PublicVideoQueries;
import io.trellis.learningcontent.application.video.view.PublicVideoPageView;
import io.trellis.learningcontent.application.video.view.PublicVideoView;
import io.trellis.learningcontent.domain.video.value.PublicVideoFilter;
import io.trellis.learningcontent.domain.video.value.PublicVideoSort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The public list: videos with a stored transcript that YouTube lets anyone watch here and that no
 * admin hid, in the order the reader picked. Moderators read it too: it is what they moderate.
 */
@Service
@RequiredArgsConstructor
public class ListPublicVideosUseCase {
  private final PublicVideoQueries queries;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = {VideoPermissions.STUDY, PublicVideoPermissions.MODERATE})
  @Transactional(readOnly = true)
  @Observed(name = "video.public.list")
  public PublicVideoPageView execute(
      final RequestContext ctx,
      final PublicVideoFilter filter,
      final PublicVideoSort sort,
      final PublicVideoPageRequest request) {
    final OffsetPage<PublicVideoView> page =
        queries.page(filter, sort, request.page(), request.size());
    return new PublicVideoPageView(
        page.items(), page.page(), page.size(), page.total(), queries.facets(filter.search()));
  }
}
