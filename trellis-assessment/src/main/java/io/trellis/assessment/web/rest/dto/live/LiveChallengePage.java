package io.trellis.assessment.web.rest.dto.live;

import io.trellis.assessment.application.livechallenge.view.LiveChallengeHeadView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record LiveChallengePage(
    @NotNull List<LiveChallengeHeadView> items, String nextCursor, boolean hasNext) {}
