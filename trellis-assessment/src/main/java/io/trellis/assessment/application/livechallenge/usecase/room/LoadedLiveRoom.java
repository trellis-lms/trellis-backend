package io.trellis.assessment.application.livechallenge.usecase.room;

import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.assessment.domain.livechallenge.model.LiveParticipant;
import io.trellis.assessment.domain.livechallenge.model.LiveQuestionSlot;
import io.trellis.assessment.domain.livechallenge.model.LiveSubmission;
import io.trellis.assessment.domain.question.model.QuestionBody;
import java.util.List;
import java.util.Map;

/**
 * A room as the database holds it.
 *
 * @param answers those of the current question, when it is revealed
 * @param voided the current question was cut off by a restart just now
 */
public record LoadedLiveRoom(
    LiveChallenge room,
    Map<Integer, QuestionBody> bodies,
    List<LiveQuestionSlot> slots,
    List<LiveParticipant> participants,
    List<LiveSubmission> answers,
    boolean voided) {}
