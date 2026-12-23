package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.application.video.view.CaptionChangeView;
import io.trellis.learningcontent.application.video.view.CaptionSourceView;

final class CaptionSourceEntityMapper {
  private CaptionSourceEntityMapper() {}

  static CaptionSourceView toCaptionSourceView(
      final CaptionSourceSettingEntity entity, final boolean available) {
    return new CaptionSourceView(
        entity.getSource(),
        entity.isEnabled(),
        available,
        entity.getDailyCostCapMicros(),
        entity.getDailyCallCap(),
        entity.getRestingUntil());
  }

  static CaptionChangeView toCaptionChangeView(final CaptionSourceChangeEntity entity) {
    return new CaptionChangeView(entity.getKind(), entity.getSource(), entity.getProvider());
  }
}
