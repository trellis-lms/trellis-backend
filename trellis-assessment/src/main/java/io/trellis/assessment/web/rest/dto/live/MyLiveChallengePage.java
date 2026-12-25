package io.trellis.assessment.web.rest.dto.live;

import io.trellis.assessment.application.livechallenge.view.MyLiveChallengeItemView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record MyLiveChallengePage(
    @NotNull List<MyLiveChallengeItemView> items, String nextCursor, boolean hasNext) {}
