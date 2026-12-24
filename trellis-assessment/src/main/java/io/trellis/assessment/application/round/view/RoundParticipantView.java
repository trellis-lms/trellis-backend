package io.trellis.assessment.application.round.view;

import io.trellis.assessment.api.dto.RoundParticipantStatus;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * @param classIds the round's classes the student is an active member of; empty for one who left
 * @param reachable still has access to the round; false after being removed from every class
 */
public record RoundParticipantView(
    @NotNull String studentId,
    @NotNull String name,
    String alias,
    @NotNull RoundParticipantStatus status,
    @NotNull List<String> classIds,
    boolean reachable) {}
