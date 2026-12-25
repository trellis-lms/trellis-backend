package io.trellis.assessment.application.livechallenge.usecase.room;

import io.trellis.assessment.domain.livechallenge.model.LiveParticipant;
import io.trellis.assessment.domain.livechallenge.model.LiveSubmission;
import java.util.List;

public record ClosedLiveQuestion(
    List<LiveParticipant> participants, List<LiveSubmission> answers) {}
