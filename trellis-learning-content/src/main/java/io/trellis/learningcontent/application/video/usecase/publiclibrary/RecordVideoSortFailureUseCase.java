package io.trellis.learningcontent.application.video.usecase.publiclibrary;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.security.PublicVideoPermissions;
import io.trellis.learningcontent.application.video.port.PublicVideoRepository;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.LibraryVideoIds;
import io.trellis.learningcontent.domain.video.value.SortDetail;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records that an attempt to sort a video ended in an error. The video's groups are not touched.
 */
@Service
@RequiredArgsConstructor
public class RecordVideoSortFailureUseCase {
  private final PublicVideoRepository publicVideos;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.WORKER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = PublicVideoPermissions.CLASSIFY)
  @Transactional
  @Observed(name = "video.public.sort-failure.record")
  public void execute(final RequestContext ctx, final String videoIdText, final String errorClass) {
    final YoutubeVideoId videoId = LibraryVideoIds.require(videoIdText);
    if (!publicVideos.recordSortFailure(
        videoId, SortDetail.failure(errorClass), DatabaseInstants.now(clock))) {
      throw VideoErrors.publicVideoNotFound(videoIdText);
    }
  }
}
