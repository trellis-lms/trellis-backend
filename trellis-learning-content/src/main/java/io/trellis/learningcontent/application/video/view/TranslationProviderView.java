package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationProviderLimit;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * What a person may see of one provider. {@code lastFour}, {@code savedBy} and {@code savedAt} are
 * null while no key is saved. {@code limit} and {@code limitedAt} are set while the last real job
 * found the account at its limit or without money. The token counts are today's, as the provider
 * reported them.
 */
public record TranslationProviderView(
    @NotNull TranslationAiProvider provider,
    @NotNull boolean enabled,
    @NotNull String model,
    @NotNull String defaultModel,
    String lastFour,
    String savedBy,
    Instant savedAt,
    @NotNull boolean rejected,
    TranslationProviderLimit limit,
    Instant limitedAt,
    @NotNull long inputTokensToday,
    @NotNull long outputTokensToday) {}
