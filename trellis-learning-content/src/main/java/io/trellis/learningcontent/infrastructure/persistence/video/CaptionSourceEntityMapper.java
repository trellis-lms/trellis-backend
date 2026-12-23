package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.application.video.port.ProviderKeyCipher;
import io.trellis.learningcontent.application.video.port.ProviderKeyRecord;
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

  static ProviderKeyRecord toProviderKeyRecord(final CaptionProviderKeyEntity entity) {
    return new ProviderKeyRecord(
        entity.getId(),
        entity.getProvider(),
        new ProviderKeyCipher.Sealed(entity.getKeyId(), entity.getNonce(), entity.getCiphertext()),
        entity.getLastFour(),
        entity.getRejectedAt(),
        entity.getSavedBy(),
        entity.getSavedAt());
  }

  static CaptionChangeView toCaptionChangeView(final CaptionSourceChangeEntity entity) {
    return new CaptionChangeView(entity.getKind(), entity.getSource(), entity.getProvider());
  }
}
