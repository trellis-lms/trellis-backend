package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.api.dto.CaptionProvider;
import java.time.Instant;

/** A stored key as it rests: nothing here can be read without the cipher. */
public record ProviderKeyRecord(
    long id,
    CaptionProvider provider,
    ProviderKeyCipher.Sealed sealed,
    String lastFour,
    Instant rejectedAt,
    Long savedBy,
    Instant savedAt) {}
