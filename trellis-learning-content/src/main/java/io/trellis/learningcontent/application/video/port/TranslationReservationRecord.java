package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationReservationState;
import java.time.LocalDate;

public record TranslationReservationRecord(
    String key,
    TranslationAiProvider provider,
    LocalDate month,
    long characters,
    TranslationReservationState state) {}
