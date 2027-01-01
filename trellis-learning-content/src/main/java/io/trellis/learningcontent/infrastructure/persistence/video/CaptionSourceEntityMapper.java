package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.CaptionProvider;
import io.trellis.learningcontent.api.dto.CaptionSource;
import io.trellis.learningcontent.application.video.port.CaptionAccountUsageRecord;
import io.trellis.learningcontent.application.video.port.CaptionReservationRecord;
import io.trellis.learningcontent.application.video.port.CaptionSourceTotalsRecord;
import io.trellis.learningcontent.application.video.port.CaptionUsageRecord;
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

  static CaptionReservationRecord toCaptionReservationRecord(
      final CaptionSourceReservationEntity entity) {
    return new CaptionReservationRecord(
        entity.getReservationKey(),
        entity.getSource(),
        entity.getUsageDay(),
        entity.getState(),
        entity.getCostMicros(),
        entity.getCreatedAt());
  }

  static CaptionUsageRecord toCaptionUsageRecord(final CaptionSourceUsageEntity entity) {
    return new CaptionUsageRecord(
        entity.getSource(),
        entity.getUsageDay(),
        entity.getCalls(),
        entity.getSettled(),
        entity.getSuccesses(),
        entity.getCostMicros());
  }

  static CaptionSourceTotalsRecord toCaptionSourceTotalsRecord(
      final CaptionSourceUsageJpaRepository.SourceTotals row) {
    return new CaptionSourceTotalsRecord(
        CaptionSource.valueOf(row.getSource()),
        row.getRecentCalls(),
        row.getRecentSuccesses(),
        row.getRecentCostMicros(),
        row.getCalls(),
        row.getSuccesses(),
        row.getCostMicros());
  }

  static CaptionChangeView toCaptionChangeView(final CaptionSourceChangeEntity entity) {
    return new CaptionChangeView(entity.getKind(), entity.getSource(), entity.getProvider());
  }

  static CaptionAccountUsageRecord toCaptionAccountUsageRecord(
      final CaptionSourceUsageJpaRepository.AccountDay row) {
    return new CaptionAccountUsageRecord(
        CaptionProvider.valueOf(row.getProvider()),
        row.getUsageDay(),
        row.getCalls(),
        row.getSettled(),
        row.getSuccesses(),
        row.getCostMicros());
  }
}
