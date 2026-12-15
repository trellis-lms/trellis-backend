package io.trellis.identity.web.rest.mapper;

import io.trellis.identity.application.view.PreviewView;
import io.trellis.identity.web.rest.dto.preview.PreviewResponse;

/** Maps preview views to their REST response record. */
public final class PreviewResponseMapper {
  private PreviewResponseMapper() {}

  public static PreviewResponse toPreviewResponse(final PreviewView view) {
    return new PreviewResponse(
        view.id().toString(),
        view.audience(),
        view.resourceType(),
        view.resourceId(),
        view.contentVersion(),
        view.startedAt(),
        view.expiresAt());
  }
}
