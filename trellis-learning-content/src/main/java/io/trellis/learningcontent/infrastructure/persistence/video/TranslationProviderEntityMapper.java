package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.TranslationRouting;
import io.trellis.learningcontent.application.video.port.ProviderKeyCipher;
import io.trellis.learningcontent.application.video.port.TranslationCharacterRecord;
import io.trellis.learningcontent.application.video.port.TranslationProviderKeyRecord;
import io.trellis.learningcontent.application.video.port.TranslationReservationRecord;
import io.trellis.learningcontent.application.video.port.TranslationTokenRecord;
import io.trellis.learningcontent.application.video.view.TranslationProviderChangeView;
import io.trellis.learningcontent.domain.video.value.TranslationLimits;
import io.trellis.learningcontent.domain.video.value.TranslationProviderSetting;

final class TranslationProviderEntityMapper {
  private TranslationProviderEntityMapper() {}

  static TranslationProviderSetting toTranslationProviderSetting(
      final TranslationProviderSettingEntity entity) {
    return new TranslationProviderSetting(
        entity.getProvider(), entity.isEnabled(), entity.getModel(), entity.getMonthlyCharLimit());
  }

  static TranslationLimits toTranslationLimits(final TranslationProviderPolicyEntity entity) {
    return new TranslationLimits(
        entity.getDailyRequestsPerUser(),
        entity.getDailyRequestsTotal(),
        entity.getMaxTranscriptChars());
  }

  static TranslationRouting toTranslationRouting(final TranslationProviderPolicyEntity entity) {
    return new TranslationRouting(
        entity.getOnDeviceRoute(),
        entity.getOtherBrowserRoute(),
        entity.isShareBrowserTranslations());
  }

  static TranslationCharacterRecord toTranslationCharacterRecord(
      final TranslationCharacterUsageEntity entity) {
    return new TranslationCharacterRecord(
        entity.getProvider(), entity.getUsed(), entity.getReserved(), entity.getRefusedLimit());
  }

  static TranslationReservationRecord toTranslationReservationRecord(
      final TranslationCharacterReservationEntity entity) {
    return new TranslationReservationRecord(
        entity.getKey(),
        entity.getProvider(),
        entity.getUsageMonth(),
        entity.getCharacters(),
        entity.getState());
  }

  static TranslationProviderKeyRecord toTranslationProviderKeyRecord(
      final TranslationProviderKeyEntity entity) {
    return new TranslationProviderKeyRecord(
        entity.getId(),
        entity.getProvider(),
        new ProviderKeyCipher.Sealed(entity.getKeyId(), entity.getNonce(), entity.getCiphertext()),
        entity.getLastFour(),
        entity.getRejectedAt(),
        entity.getLimit(),
        entity.getLimitedAt(),
        entity.getSavedBy(),
        entity.getSavedAt());
  }

  static TranslationProviderChangeView toTranslationProviderChangeView(
      final TranslationProviderChangeEntity entity) {
    return new TranslationProviderChangeView(entity.getKind(), entity.getProvider());
  }

  static TranslationTokenRecord toTranslationTokenRecord(final TranslationTokenUsageEntity entity) {
    return new TranslationTokenRecord(
        entity.getProvider(), entity.getInputTokens(), entity.getOutputTokens());
  }
}
