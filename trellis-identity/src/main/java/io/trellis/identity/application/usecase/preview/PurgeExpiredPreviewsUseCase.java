package io.trellis.identity.application.usecase.preview;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.PreviewPurgeProperties;
import io.trellis.identity.application.port.PreviewSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Deletes one batch of previews that ended or expired longer ago than the retention. The window
 * keeps a just-ended preview readable as 410 for a while instead of 404.
 */
@Service
@RequiredArgsConstructor
public class PurgeExpiredPreviewsUseCase {
  private final PreviewSessionRepository previewSessionRepository;
  private final PreviewPurgeProperties previewPurgeProperties;

  @Transactional
  @Observed(name = "identity.preview.purge")
  public int execute(final RequestContext ctx, final int batchSize) {
    return previewSessionRepository.purgeFinished(
        ctx.requestTime().minus(previewPurgeProperties.retention()), batchSize);
  }
}
