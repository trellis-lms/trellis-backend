package io.trellis.identity.application.mapper;

import io.trellis.identity.application.view.PreviewView;
import io.trellis.identity.domain.preview.PreviewSession;

/** Builds preview views from domain state. */
public final class PreviewMapper {
  private PreviewMapper() {}

  public static PreviewView toPreviewView(final PreviewSession session) {
    return new PreviewView(
        session.id(),
        session.audience(),
        session.resourceType(),
        session.resourceId(),
        session.contentVersion(),
        session.startedAt(),
        session.expiresAt());
  }
}
