package io.trellis.assessment.application.reviewgame.usecase.recording;

import io.trellis.assessment.domain.reviewgame.model.ReviewGameReply;
import java.util.List;

public record SaveReviewGameRunCommand(String clientRunId, List<ReviewGameReply> answers) {}
