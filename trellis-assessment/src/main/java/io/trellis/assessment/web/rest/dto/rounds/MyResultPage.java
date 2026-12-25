package io.trellis.assessment.web.rest.dto.rounds;

import io.trellis.assessment.application.round.view.MyResultView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record MyResultPage(@NotNull List<MyResultView> items, String nextCursor, boolean hasNext) {}
