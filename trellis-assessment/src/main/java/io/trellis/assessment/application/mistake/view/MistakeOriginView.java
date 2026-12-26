package io.trellis.assessment.application.mistake.view;

import io.trellis.assessment.api.dto.MistakeSource;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * A place something was missed in.
 *
 * @param key what the list is narrowed by
 * @param note the class of an exam or the subject of a set; empty when there is none
 * @param formerClass the student has left the class
 * @param attemptId the latest paper of the exam it was missed on
 */
public record MistakeOriginView(
    @NotNull String key,
    @NotNull MistakeSource source,
    @NotNull String title,
    @NotNull String note,
    @NotNull boolean formerClass,
    @NotNull Instant at,
    String attemptId,
    String setId) {}
