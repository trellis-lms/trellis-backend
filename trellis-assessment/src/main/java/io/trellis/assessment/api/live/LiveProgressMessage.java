package io.trellis.assessment.api.live;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * {@code question.progress}, for the teacher only: {@code answeredPlayerIds} are those whose answer
 * to this question is stored.
 */
public record LiveProgressMessage(
    @NotNull int position,
    @NotNull int answeredCount,
    @NotNull int connectedCount,
    @NotNull List<String> answeredPlayerIds) {}
