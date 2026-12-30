package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.TranscriptStatus;
import io.trellis.learningcontent.api.dto.TranslationFailureCode;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * Where a server translation stands. {@code READY} means {@code GET
 * /api/video-transcripts/{transcriptId}/translations/{targetLanguage}} has it.
 *
 * @param failureCode set only when {@code status} is {@code FAILED}
 * @param retryAt while a failed request may not be asked again yet: from when it may
 */
public record TranslationRequestView(
    @NotNull String transcriptId,
    @NotNull String targetLanguage,
    @NotNull TranscriptStatus status,
    TranslationFailureCode failureCode,
    Instant retryAt) {}
