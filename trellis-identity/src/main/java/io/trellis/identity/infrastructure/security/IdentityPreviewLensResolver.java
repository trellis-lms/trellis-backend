package io.trellis.identity.infrastructure.security;

import io.trellis.common.context.RequestContext;
import io.trellis.common.preview.PreviewLens;
import io.trellis.identity.application.usecase.preview.ResolvePreviewLensUseCase;
import io.trellis.platform.security.authz.PreviewLensResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Plugs the preview store into the platform's lens seam, the way the permission resolver does. */
@Component
@RequiredArgsConstructor
public final class IdentityPreviewLensResolver implements PreviewLensResolver {
  private final ResolvePreviewLensUseCase resolvePreviewLens;

  @Override
  public PreviewLens resolve(final RequestContext ctx, final String previewId) {
    return resolvePreviewLens.execute(ctx, previewId);
  }
}
