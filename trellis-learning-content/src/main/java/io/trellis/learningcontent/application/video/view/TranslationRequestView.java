package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.TranscriptStatus;
import io.trellis.learningcontent.api.dto.TranslationFailureCode;
import jakarta.validation.constraints.NotNull;

/**
 * Where a server translation stands. {@code READY} means {@code GET
 * /api/video-transcripts/{transcriptId}/translations/{targetLanguage}} has it.
 *
 * @param failureCode set only when {@code status} is {@code FAILED}
 */
public record TranslationRequestView(
    @NotNull String transcriptId,
    @NotNull String targetLanguage,
    @NotNull TranscriptStatus status,
    TranslationFailureCode failureCode) {}
