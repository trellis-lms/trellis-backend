package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationProviderLimit;
import java.time.Instant;

/** A stored key as it rests: nothing here can be read without the cipher. */
public record TranslationProviderKeyRecord(
    long id,
    TranslationAiProvider provider,
    ProviderKeyCipher.Sealed sealed,
    String lastFour,
    Instant rejectedAt,
    TranslationProviderLimit limit,
    Instant limitedAt,
    Long savedBy,
    Instant savedAt) {}
