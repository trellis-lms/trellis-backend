package io.trellis.assessment.infrastructure.persistence.livechallenge;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.assessment.domain.livechallenge.model.LiveParticipant;
import io.trellis.assessment.domain.livechallenge.model.LiveQuestionSlot;
import io.trellis.assessment.domain.livechallenge.model.LiveRules;
import io.trellis.assessment.domain.livechallenge.model.LiveSubmission;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
class LiveChallengeEntityMapper {
  private static final TypeReference<List<String>> CHOICES = new TypeReference<>() {};

  private final JsonMapper json;

  LiveChallenge toDomain(final LiveChallengeEntity row) {
    return LiveChallenge.builder()
        .id(row.getId())
        .classId(row.getClassId())
        .ownerId(row.getOwnerId())
        .questionSetId(row.getQuestionSetId())
        .revision(row.getQuestionSetRevision())
        .rules(
            new LiveRules(
                row.getSecondsPerQuestion(), row.isSpeedPoints(), row.isShowLeaderboard()))
        .phase(row.getPhase())
        .position(row.getPosition())
        .questionCount(row.getQuestionCount())
        .skippedCount(row.getSkippedCount())
        .epoch(row.getEpoch())
        .paused(row.isPaused())
        .createdAt(row.getCreatedAt())
        .startedAt(row.getStartedAt())
        .finishedAt(row.getFinishedAt())
        .build();
  }

  LiveQuestionSlot toSlot(final LiveChallengeQuestionEntity row) {
    return new LiveQuestionSlot(
        row.getPosition(),
        row.getQuestionRevisionId(),
        row.getOpenedAt(),
        row.getClosesAt(),
        row.getClosedAt(),
        row.isVoided());
  }

  LiveParticipant toParticipant(final LiveChallengePlayerEntity row) {
    return new LiveParticipant(
        row.getStudentId(),
        row.getPoints(),
        row.getCorrectCount(),
        row.getJoinedAt(),
        row.getRemovedAt());
  }

  LiveSubmission toSubmission(final LiveChallengeAnswerEntity row) {
    return new LiveSubmission(
        row.getPosition(),
        row.getStudentId(),
        read(row.getChoices()),
        row.getTimeMs(),
        row.isCorrect(),
        row.getPoints(),
        row.getReceivedAt());
  }

  /** The answers as the rows {@code jsonb_to_recordset} reads, keyed by column name. */
  String toRows(final List<LiveSubmission> answers) {
    final List<Map<String, Object>> rows =
        answers.stream()
            .map(
                answer ->
                    Map.<String, Object>of(
                        "student_id", answer.studentId(),
                        "choices", answer.choices(),
                        "time_ms", answer.timeMillis(),
                        "correct", answer.correct(),
                        "points", answer.points(),
                        "received_at", answer.receivedAt().toString()))
            .toList();
    try {
      return json.writeValueAsString(rows);
    } catch (final JacksonException unwritable) {
      throw new IllegalStateException(AssessmentMessages.DOCUMENT_UNWRITABLE, unwritable);
    }
  }

  private List<String> read(final String choices) {
    try {
      return json.readValue(choices, CHOICES);
    } catch (final JacksonException unreadable) {
      throw new IllegalStateException(AssessmentMessages.DOCUMENT_UNREADABLE, unreadable);
    }
  }
}
