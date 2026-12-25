package io.trellis.assessment.web.rest.dto.rounds;

import io.trellis.assessment.application.round.view.RoundParticipantView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record RoundParticipantPage(
    @NotNull List<RoundParticipantView> items, String nextCursor, boolean hasNext) {}
