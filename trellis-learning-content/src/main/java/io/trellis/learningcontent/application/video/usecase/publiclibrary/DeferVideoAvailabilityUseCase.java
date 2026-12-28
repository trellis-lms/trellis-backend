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
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records that today's spend cap left a check unmade. It is asked again when the caps start over,
 * at the next 00:00 UTC, so the event that asked is not dead-lettered.
 */
@Service
@RequiredArgsConstructor
public class DeferVideoAvailabilityUseCase {
  private final PublicVideoRepository publicVideos;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.WORKER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = PublicVideoPermissions.CLASSIFY)
  @Transactional
  @Observed(name = "video.public.availability.defer")
  public void execute(final RequestContext ctx, final String videoIdText) {
    final YoutubeVideoId videoId = LibraryVideoIds.require(videoIdText);
    final Instant nextDay =
        LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC)
            .plusDays(1)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant();
    if (!publicVideos.deferAvailability(videoId, nextDay)) {
      throw VideoErrors.publicVideoNotFound(videoIdText);
    }
  }
}
