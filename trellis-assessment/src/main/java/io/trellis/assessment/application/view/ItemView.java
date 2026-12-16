package io.trellis.assessment.application.view;

import io.trellis.assessment.api.dto.ItemType;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * An item as a learner may see it: no answer key and no explanation. Every read meant for a learner
 * returns this type, so a key can only leave the module through {@link AnswerKeyView}, which such a
 * read has no reason to build.
 */
public record ItemView(
    @NotNull String id,
    int position,
    @NotNull ItemType type,
    @NotNull String prompt,
    @NotNull ItemContentView content,
    MediaAnchorView mediaAnchor,
    long version,
    @NotNull Instant createdAt,
    @NotNull Instant updatedAt) {}
