package io.trellis.assessment.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.trellis.assessment.api.dto.RoundMode;
import io.trellis.assessment.api.dto.RoundState;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * One round on the teacher's home.
 *
 * @param participants the seats of the round
 * @param submitted seats with a handed-in paper
 * @param toGrade papers waiting for marking
 * @param ready marked papers whose result is not released, or changed since its release
 * @param averageShare the mean of score over maximum of the fully marked papers, 0 to 1; absent
 *     without one
 */
public record HomeRound(
    @NotNull String id,
    @NotNull String name,
    @NotNull String examTitle,
    @NotNull RoundMode mode,
    @NotNull RoundState state,
    @NotNull List<String> classNames,
    Instant opensAt,
    Instant closesAt,
    Instant dueAt,
    int participants,
    int submitted,
    int toGrade,
    int ready,
    @NotNull BigDecimal totalPoints,
    @JsonInclude(JsonInclude.Include.NON_NULL) Double averageShare) {}
