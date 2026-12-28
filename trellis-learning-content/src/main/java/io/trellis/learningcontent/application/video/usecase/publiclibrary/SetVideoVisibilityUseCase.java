package io.trellis.learningcontent.application.video.usecase.publiclibrary;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.security.PublicVideoPermissions;
import io.trellis.learningcontent.application.video.port.PublicVideoRepository;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.LibraryVideoIds;
import io.trellis.learningcontent.application.video.view.VideoVisibilityView;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Hides a video from the public list or shows it again, keeping the reason. Learners who already
 * have the video keep it: their library and the stored transcript are not touched.
 */
@Service
@RequiredArgsConstructor
public class SetVideoVisibilityUseCase {
  private static final String AUDIT_ACTION = "public-video.visibility-changed";

  private final PublicVideoRepository publicVideos;
  private final ValidationPipeline<SetVideoVisibilityCommand> validationPipeline;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.VIDEO_MODERATION, recordSuccess = false)
  @RequiresPermission(anyOf = PublicVideoPermissions.MODERATE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = "PublicVideo", aggregateId = "#videoIdText")
  @Observed(name = "video.public.visibility")
  public VideoVisibilityView execute(
      final RequestContext ctx, final String videoIdText, final SetVideoVisibilityCommand command) {
    validationPipeline.validate(ctx, command);

    final YoutubeVideoId videoId = LibraryVideoIds.require(videoIdText);
    final Instant now = DatabaseInstants.now(clock);
    if (!publicVideos.setVisibility(videoId, command.hidden(), command.reason(), now)) {
      throw VideoErrors.publicVideoNotFound(videoIdText);
    }
    return new VideoVisibilityView(videoId.value(), command.hidden(), command.reason(), now);
  }
}
