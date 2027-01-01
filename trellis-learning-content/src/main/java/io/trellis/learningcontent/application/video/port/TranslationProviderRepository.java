package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.api.dto.TranslationRouting;
import io.trellis.learningcontent.application.video.view.TranslationProviderChangeView;
import io.trellis.learningcontent.domain.video.value.TranslationLimits;
import io.trellis.learningcontent.domain.video.value.TranslationProviderSetting;
import java.time.Instant;
import java.util.List;

/** The translation provider policy, its settings and its history. */
public interface TranslationProviderRepository {
  long version();

  /** Locks the policy row, the order every writer takes. */
  void lockPolicy();

  TranslationLimits limits();

  void setLimits(TranslationLimits limits);

  TranslationRouting routing();

  void setRouting(TranslationRouting routing);

  /** In the order they are asked. */
  List<TranslationProviderSetting> settings();

  boolean advanceVersion(long expectedVersion, Instant at, Long by);

  void replaceSettings(List<TranslationProviderSetting> settings);

  void touch(Instant at, Long by);

  void recordChanges(List<TranslationProviderChangeView> changes, Instant at, Long by);
}
