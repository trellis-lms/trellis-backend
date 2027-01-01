package io.trellis.learningcontent.application.video.usecase.translationprovider;

import io.trellis.learningcontent.api.dto.TranslationRouting;
import io.trellis.learningcontent.domain.video.value.TranslationProviderSetting;
import java.util.List;

/**
 * @param settings every provider, in the order they are to be asked
 * @param dailyRequestsPerUser null keeps the stored number, as for the other limits and the routing
 */
public record SaveTranslationProvidersCommand(
    long expectedVersion,
    List<TranslationProviderSetting> settings,
    Integer dailyRequestsPerUser,
    Integer dailyRequestsTotal,
    Integer maxTranscriptChars,
    TranslationRouting routing) {}
