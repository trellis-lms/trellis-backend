package io.trellis.learningcontent.application.video.usecase.publiclibrary;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.security.PublicVideoPermissions;
import io.trellis.learningcontent.application.video.port.PublicVideoRepository;
import io.trellis.learningcontent.application.video.support.LibraryVideoIds;
import io.trellis.learningcontent.domain.video.value.VideoAvailability;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records a repeated availability check. It leaves the groups, the spoken language and whether an
 * admin hid the video as they are.
 */
@Service
@RequiredArgsConstructor
public class RecordVideoAvailabilityUseCase {
  private final PublicVideoRepository publicVideos;

  @SecurityAudited(value = SecurityAction.WORKER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = PublicVideoPermissions.CLASSIFY)
  @Transactional
  @Observed(name = "video.public.availability.record")
  public void execute(
      final RequestContext ctx, final String videoIdText, final VideoAvailability availability) {
    final YoutubeVideoId videoId = LibraryVideoIds.require(videoIdText);
    if (!publicVideos.recordAvailability(videoId, availability)) {
      throw VideoErrors.publicVideoNotFound(videoIdText);
    }
  }
}
