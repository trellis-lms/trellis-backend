package io.trellis.learningcontent.application.video.mapper;

import io.trellis.learningcontent.application.video.port.TranslationCharacterRecord;
import io.trellis.learningcontent.application.video.port.TranslationProviderChangeRecord;
import io.trellis.learningcontent.application.video.port.TranslationProviderKeyRecord;
import io.trellis.learningcontent.application.video.port.TranslationTokenRecord;
import io.trellis.learningcontent.application.video.view.TranslationProviderChangeSetView;
import io.trellis.learningcontent.application.video.view.TranslationProviderChangeView;
import io.trellis.learningcontent.application.video.view.TranslationProviderView;
import io.trellis.learningcontent.domain.video.value.TranslationProviderPolicyChange;
import io.trellis.learningcontent.domain.video.value.TranslationProviderSetting;
import java.util.Map;

public final class TranslationProviderMapper {
  private TranslationProviderMapper() {}

  /**
   * {@code key} is null while the provider has none, {@code tokens} while it used none today,
   * {@code characters} while none were booked this month.
   */
  public static TranslationProviderView toTranslationProviderView(
      final TranslationProviderSetting setting,
      final TranslationProviderKeyRecord key,
      final Map<Long, String> savers,
      final TranslationTokenRecord tokens,
      final TranslationCharacterRecord characters) {
    return new TranslationProviderView(
        setting.provider(),
        setting.enabled(),
        setting.model(),
        setting.provider().defaultModel(),
        key == null ? null : key.lastFour(),
        key == null || key.savedBy() == null ? null : savers.get(key.savedBy()),
        key == null ? null : key.savedAt(),
        key != null && key.rejectedAt() != null,
        key == null ? null : key.limit(),
        key == null ? null : key.limitedAt(),
        tokens == null ? 0 : tokens.inputTokens(),
        tokens == null ? 0 : tokens.outputTokens(),
        setting.monthlyCharLimit(),
        characters == null ? 0 : characters.used(),
        characters == null ? 0 : characters.reserved(),
        setting.monthlyCharLimit() != null
            && (characters == null
                ? setting.monthlyCharLimit() == 0
                : characters.capReached(setting.monthlyCharLimit())));
  }

  public static TranslationProviderChangeView toTranslationProviderChangeView(
      final TranslationProviderPolicyChange change) {
    return new TranslationProviderChangeView(change.kind(), change.provider());
  }

  public static TranslationProviderChangeSetView toTranslationProviderChangeSetView(
      final TranslationProviderChangeRecord record, final String author) {
    return new TranslationProviderChangeSetView(
        String.valueOf(record.changeSetId()), record.changedAt(), author, record.changes());
  }
}
