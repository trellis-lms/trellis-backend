package io.trellis.learningcontent.application.video.usecase.publiclibrary;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.application.video.port.PublicVideoRepository;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.PublicVideoListing;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Asks again whether videos can be shown: a listed one can turn private or stop allowing embedding,
 * and an unlisted one can be open again or have been judged wrongly. System work, with no caller to
 * authorize.
 */
@Service
@RequiredArgsConstructor
public class RequestAvailabilityRechecksUseCase {
  private final PublicVideoRepository publicVideos;
  private final PublicVideoListing listing;
  private final Clock clock;

  @Transactional
  @Observed(name = "video.public.availability-recheck")
  public int execute(
      final RequestContext ctx,
      final Duration listedAfter,
      final Duration unlistedAfter,
      final int limit) {
    final Instant now = DatabaseInstants.now(clock);
    final List<String> videoIds =
        publicVideos.claimAvailabilityRechecks(
            now.minus(listedAfter), now.minus(unlistedAfter), limit, now);
    videoIds.forEach(videoId -> listing.requestAvailability(ctx, videoId, now));
    return videoIds.size();
  }
}
