package io.trellis.learningcontent.application.video.usecase.publiclibrary;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.PageSize;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.security.PublicVideoPermissions;
import io.trellis.learningcontent.application.video.port.PublicVideoRepository;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.LibraryVideoIds;
import io.trellis.learningcontent.application.video.view.VideoSortingListView;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** How the sorting of the videos an admin is looking at stands. */
@Service
@RequiredArgsConstructor
public class ListVideoSortingUseCase {
  private final PublicVideoRepository publicVideos;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.VIDEO_MODERATION, recordSuccess = false)
  @RequiresPermission(anyOf = PublicVideoPermissions.MODERATE)
  @Transactional(readOnly = true)
  @Observed(name = "video.public.sorting.list")
  public VideoSortingListView execute(final RequestContext ctx, final List<String> videoIds) {
    // No more than one page of the list can be on the screen.
    final List<YoutubeVideoId> wanted =
        videoIds.stream().limit(PageSize.MAX).map(LibraryVideoIds::require).toList();
    return new VideoSortingListView(
        publicVideos.findSorting(
            wanted, DatabaseInstants.now(clock).minus(ResortVideoUseCase.LOST_AFTER)));
  }
}
