package io.trellis.assessment.web.rest.dto.rounds;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record RoundReminderRequest(
    @NotNull @Size(max = 500) List<@NotNull String> studentIds, String text) {}
