package io.trellis.learningcontent.web.rest.dto.translationprovider;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationRouting;
import io.trellis.learningcontent.application.video.usecase.translationprovider.SaveTranslationProvidersCommand;
import io.trellis.learningcontent.domain.video.value.TranslationProviderSetting;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Every provider in its order of use. A limit or the routing left out is unchanged. */
public record SaveTranslationProvidersRequest(
    @NotNull @Size(max = 20) List<@Valid @NotNull TranslationProviderItem> providers,
    Integer dailyRequestsPerUser,
    Integer dailyRequestsTotal,
    Integer maxTranscriptChars,
    @Valid TranslationRouting routing) {

  public record TranslationProviderItem(
      @NotNull TranslationAiProvider provider,
      @NotNull Boolean enabled,
      @NotNull String model,
      Long monthlyCharLimit) {}

  public SaveTranslationProvidersCommand toCommand(final long expectedVersion) {
    return new SaveTranslationProvidersCommand(
        expectedVersion,
        providers.stream()
            .map(
                item ->
                    new TranslationProviderSetting(
                        item.provider(), item.enabled(), item.model(), item.monthlyCharLimit()))
            .toList(),
        dailyRequestsPerUser,
        dailyRequestsTotal,
        maxTranscriptChars,
        routing);
  }
}
