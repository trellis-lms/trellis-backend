package io.trellis.learningcontent.application.video.usecase.publiclibrary;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.application.video.port.PublicVideoRepository;
import io.trellis.learningcontent.application.video.port.SortCandidateRecord;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.PublicVideoListing;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Asks for the sorting of listable videos that never asked: those whose transcript was stored
 * before the public list existed. System work, with no caller to authorize.
 */
@Service
@RequiredArgsConstructor
public class RequestPendingSortsUseCase {
  private final PublicVideoRepository publicVideos;
  private final PublicVideoListing listing;
  private final Clock clock;

  @Transactional
  @Observed(name = "video.public.sort-backfill")
  public int execute(final RequestContext ctx, final int limit) {
    final Instant now = DatabaseInstants.now(clock);
    final List<SortCandidateRecord> candidates = publicVideos.claimPendingSortRequests(limit, now);
    candidates.forEach(candidate -> listing.requestSorting(ctx, candidate, now));
    return candidates.size();
  }
}
