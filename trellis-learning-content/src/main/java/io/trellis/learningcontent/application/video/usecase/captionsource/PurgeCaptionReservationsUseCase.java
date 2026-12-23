package io.trellis.learningcontent.application.video.usecase.captionsource;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.application.video.port.CaptionUsageRepository;
import io.trellis.learningcontent.domain.video.value.VideoLimits;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Deletes reservations past their retention; the daily usage they added up to stays. */
@Service
@RequiredArgsConstructor
public class PurgeCaptionReservationsUseCase {
  private final CaptionUsageRepository usage;

  @Transactional
  @Observed(name = "video.caption.source.purge")
  public int execute(final RequestContext ctx, final int batchSize) {
    return usage.purge(
        ctx.requestTime().minus(VideoLimits.CAPTION_RESERVATION_RETENTION), batchSize);
  }
}
