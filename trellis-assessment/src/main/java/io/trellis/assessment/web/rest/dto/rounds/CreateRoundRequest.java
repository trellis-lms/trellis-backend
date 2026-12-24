package io.trellis.assessment.web.rest.dto.rounds;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record CreateRoundRequest(
    @NotNull String questionSetId, @NotNull @Valid RoundSettingsRequest settings) {}
