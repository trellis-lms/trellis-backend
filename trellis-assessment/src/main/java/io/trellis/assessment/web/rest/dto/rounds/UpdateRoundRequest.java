package io.trellis.assessment.web.rest.dto.rounds;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/**
 * @param reason required once someone has started the round
 */
public record UpdateRoundRequest(@NotNull @Valid RoundSettingsRequest settings, String reason) {}
