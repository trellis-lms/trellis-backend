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
import io.trellis.learningcontent.application.video.view.VideoGroupsView;
import io.trellis.learningcontent.domain.video.value.SortDetail;
import io.trellis.learningcontent.domain.video.value.SpokenLanguage;
import io.trellis.learningcontent.domain.video.value.VideoAvailability;
import io.trellis.learningcontent.domain.video.value.VideoGroups;
import io.trellis.learningcontent.domain.video.value.VideoSortOutcome;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records what the worker sorted a video into. Repeating it changes nothing, and it never touches
 * whether an admin hid the video.
 */
@Service
@RequiredArgsConstructor
public class RecordVideoGroupsUseCase {
  private final PublicVideoRepository publicVideos;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.WORKER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = PublicVideoPermissions.CLASSIFY)
  @Transactional
  @Observed(name = "video.public.groups.record")
  public VideoGroupsView execute(
      final RequestContext ctx,
      final String videoIdText,
      final VideoGroups groups,
      final VideoAvailability availability,
      final SpokenLanguage spokenLanguage,
      final VideoSortOutcome outcome,
      final SortDetail detail) {
    final YoutubeVideoId videoId = LibraryVideoIds.require(videoIdText);
    if (!publicVideos.recordGroups(
        videoId,
        groups,
        availability,
        spokenLanguage,
        outcome,
        detail,
        DatabaseInstants.now(clock))) {
      throw VideoErrors.publicVideoNotFound(videoIdText);
    }
    return new VideoGroupsView(videoId.value(), groups.kind(), groups.topic(), groups.level());
  }
}
