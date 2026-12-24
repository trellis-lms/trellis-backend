package io.trellis.assessment.web.rest.dto.rounds;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record RoundRestrictionRequest(
    @NotEmpty @Size(max = 500) List<@NotNull String> studentIds, String reason) {}
