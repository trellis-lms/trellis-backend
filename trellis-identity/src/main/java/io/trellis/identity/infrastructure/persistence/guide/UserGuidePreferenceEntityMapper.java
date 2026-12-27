package io.trellis.identity.infrastructure.persistence.guide;

import io.trellis.identity.application.view.GuidePreferenceView;

/** Maps guide preference rows to views; entities never leave the infrastructure layer. */
final class UserGuidePreferenceEntityMapper {
  private UserGuidePreferenceEntityMapper() {}

  static GuidePreferenceView toGuidePreferenceView(final UserGuidePreferenceEntity row) {
    return new GuidePreferenceView(row.getRole(), row.getGuideKey(), row.isEnabled());
  }
}
