package io.trellis.assessment.web.rest.dto.rounds;

import io.trellis.assessment.application.round.view.RoundListItemView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record RoundPage(
    @NotNull List<RoundListItemView> items, String nextCursor, boolean hasNext) {}
