package io.trellis.identity.application.usecase.preview;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.NotFoundException;
import io.trellis.identity.PreviewProperties;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.application.mapper.PreviewMapper;
import io.trellis.identity.application.port.PreviewSessionRepository;
import io.trellis.identity.application.support.PreviewCallers;
import io.trellis.identity.application.view.PreviewView;
import io.trellis.identity.domain.preview.PreviewSession;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reads one of the caller's previews and slides its expiry, so a preview in use stays alive.
 * Another user's preview reads as 404, never 403; an ended or expired one is gone (410).
 */
@Service
@RequiredArgsConstructor
public class GetPreviewUseCase {
  private final PreviewSessionRepository previewSessionRepository;
  private final PreviewProperties previewProperties;

  @Transactional
  @Observed(name = "identity.preview.get")
  public PreviewView execute(final RequestContext ctx, final long id) {
    final Long userId = PreviewCallers.userIdOf(ctx);
    final PreviewSession session =
        previewSessionRepository
            .findById(id)
            .filter(found -> found.isOwnedBy(userId))
            .orElseThrow(() -> new NotFoundException(IdentityMessages.PREVIEW_NOT_FOUND));

    final Instant now = ctx.requestTime();
    if (!session.isActive(now)) {
      throw IdentityErrors.previewNotActive();
    }

    final PreviewSession slid = session.slide(now, previewProperties.ttl());
    if (!slid.equals(session)) {
      previewSessionRepository.update(slid);
    }
    return PreviewMapper.toPreviewView(slid);
  }
}
