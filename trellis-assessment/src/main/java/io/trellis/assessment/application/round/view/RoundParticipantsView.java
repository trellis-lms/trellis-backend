package io.trellis.assessment.application.round.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Every student of a round, each once, by name. */
public record RoundParticipantsView(@NotNull List<RoundParticipantView> items) {}
