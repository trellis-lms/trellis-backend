package io.trellis.learningcontent.application.video.usecase.publiclibrary;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.dto.VideoKind;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.security.PublicVideoPermissions;
import io.trellis.learningcontent.application.video.port.PublicVideoRepository;
import io.trellis.learningcontent.application.video.support.LibraryVideoIds;
import io.trellis.learningcontent.domain.video.value.PublicVideoTopic;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** An admin sets a video's topic or kind by hand; automatic sorting leaves that value alone. */
@Service
@RequiredArgsConstructor
public class ChooseVideoGroupsUseCase {
  private static final String AUDIT_ACTION = "public-video.groups-chosen";

  private final PublicVideoRepository publicVideos;

  @SecurityAudited(value = SecurityAction.VIDEO_MODERATION, recordSuccess = false)
  @RequiresPermission(anyOf = PublicVideoPermissions.MODERATE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = "PublicVideo", aggregateId = "#videoIdText")
  @Observed(name = "video.public.groups.choose")
  public void execute(
      final RequestContext ctx,
      final String videoIdText,
      final PublicVideoTopic topic,
      final VideoKind kind) {
    final YoutubeVideoId videoId = LibraryVideoIds.require(videoIdText);
    if (!publicVideos.chooseGroups(videoId, topic, kind)) {
      throw VideoErrors.publicVideoNotFound(videoIdText);
    }
  }
}
