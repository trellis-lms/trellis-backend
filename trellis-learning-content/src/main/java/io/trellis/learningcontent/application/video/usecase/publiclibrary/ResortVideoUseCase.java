package io.trellis.learningcontent.application.video.usecase.publiclibrary;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.security.PublicVideoPermissions;
import io.trellis.learningcontent.application.video.port.PublicVideoRepository;
import io.trellis.learningcontent.application.video.port.SortCandidateRecord;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.LibraryVideoIds;
import io.trellis.learningcontent.application.video.support.PublicVideoListing;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Asks for a video to be sorted again. One request is out at a time: asking again while it is
 * unanswered is refused, until it is old enough to count as lost.
 */
@Service
@RequiredArgsConstructor
public class ResortVideoUseCase {
  private static final String AUDIT_ACTION = "public-video.sort-requested-again";

  /** Longer than the worker's own retries take. */
  static final Duration LOST_AFTER = Duration.ofHours(1);

  private final PublicVideoRepository publicVideos;
  private final PublicVideoListing listing;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.VIDEO_MODERATION, recordSuccess = false)
  @RequiresPermission(anyOf = PublicVideoPermissions.MODERATE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = "PublicVideo", aggregateId = "#videoIdText")
  @Observed(name = "video.public.sort.again")
  public void execute(final RequestContext ctx, final String videoIdText) {
    final YoutubeVideoId videoId = LibraryVideoIds.require(videoIdText);
    final Instant now = DatabaseInstants.now(clock);
    final SortCandidateRecord candidate =
        publicVideos
            .claimResort(videoId, now.minus(LOST_AFTER), now)
            .orElseThrow(
                () ->
                    publicVideos.isPublic(videoId)
                        ? VideoErrors.publicVideoSortRunning(videoIdText)
                        : VideoErrors.publicVideoNotFound(videoIdText));
    listing.requestSorting(ctx, candidate, now);
  }
}
