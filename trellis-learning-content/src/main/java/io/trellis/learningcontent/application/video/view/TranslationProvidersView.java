package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.TranslationRouting;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * The translation provider screen.
 *
 * @param providers in the order they are asked
 * @param requestsToday translation jobs queued this UTC day by everyone
 * @param available whether the server can translate with what is saved now
 */
public record TranslationProvidersView(
    @NotNull long version,
    @NotNull List<TranslationProviderView> providers,
    @NotNull int dailyRequestsPerUser,
    @NotNull int dailyRequestsTotal,
    @NotNull int maxTranscriptChars,
    @NotNull int requestsToday,
    @NotNull boolean available,
    @NotNull TranslationRouting routing) {}
