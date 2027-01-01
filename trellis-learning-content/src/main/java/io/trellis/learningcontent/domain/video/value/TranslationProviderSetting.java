package io.trellis.learningcontent.domain.video.value;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;

/**
 * One provider as an administrator set it; its place in the list is its order of use. {@code
 * monthlyCharLimit} is null for a provider that is not billed by the character.
 */
public record TranslationProviderSetting(
    TranslationAiProvider provider, boolean enabled, String model, Long monthlyCharLimit) {

  /** With the stored limit where this one names none. */
  public TranslationProviderSetting keepingLimitOf(final TranslationProviderSetting stored) {
    return monthlyCharLimit != null
        ? this
        : new TranslationProviderSetting(provider, enabled, model, stored.monthlyCharLimit);
  }
}
