package io.trellis.assessment.web.rest.dto.rounds;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/**
 * @param draft keep it for later; absent or false assigns it at once
 */
public record CreateRoundRequest(
    @NotNull String questionSetId, @NotNull @Valid RoundSettingsRequest settings, Boolean draft) {}
