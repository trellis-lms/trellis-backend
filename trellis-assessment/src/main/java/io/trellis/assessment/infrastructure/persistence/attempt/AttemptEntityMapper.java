package io.trellis.assessment.infrastructure.persistence.attempt;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.application.attempt.view.MarkingAnswer;
import io.trellis.assessment.domain.attempt.model.AnswerResponse;
import io.trellis.assessment.domain.attempt.model.AttemptAnswer;
import io.trellis.assessment.domain.attempt.model.AttemptOrder;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.round.model.Taker;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
class AttemptEntityMapper {
  private static final TypeReference<List<String>> QUESTIONS = new TypeReference<>() {};
  private static final TypeReference<Map<String, List<String>>> OPTIONS = new TypeReference<>() {};

  private final JsonMapper json;

  ExamAttemptEntity toEntity(final ExamAttempt attempt) {
    final ExamAttemptEntity row = new ExamAttemptEntity();
    row.setId(attempt.id());
    row.setRoundId(attempt.roundId());
    row.setStudentId(attempt.taker().studentId());
    row.setGuestId(attempt.taker().guestId());
    row.setNumber(attempt.number());
    row.setState(attempt.state());
    row.setQuestionSetRevision(attempt.revision());
    row.setStartedAt(attempt.startedAt());
    row.setDeadlineAt(attempt.deadlineAt());
    row.setHandedInAt(attempt.handedInAt());
    row.setHandInKind(attempt.handInKind());
    row.setQuestionOrder(write(attempt.order().questions()));
    row.setOptionOrder(write(attempt.order().options()));
    row.setLeaveCount(attempt.leaveCount());
    row.setVersion(attempt.version());
    row.setCreatedAt(attempt.createdAt());
    row.setUpdatedAt(attempt.updatedAt());
    return row;
  }

  ExamAttempt toDomain(final ExamAttemptEntity row) {
    return new ExamAttempt(
        row.getId(),
        row.getRoundId(),
        new Taker(row.getStudentId(), row.getGuestId()),
        row.getNumber(),
        row.getState(),
        row.getQuestionSetRevision(),
        row.getStartedAt(),
        row.getDeadlineAt(),
        row.getHandedInAt(),
        row.getHandInKind(),
        new AttemptOrder(
            read(row.getQuestionOrder(), QUESTIONS), read(row.getOptionOrder(), OPTIONS)),
        row.getLeaveCount(),
        row.getVersion(),
        row.getCreatedAt(),
        row.getUpdatedAt());
  }

  AttemptAnswer toAnswer(final ExamAttemptAnswerEntity row) {
    return new AttemptAnswer(
        row.getQuestionRevisionId(),
        read(row.getResponse(), new TypeReference<AnswerResponse>() {}),
        row.getVersion(),
        row.getSavedAt());
  }

  MarkingAnswer toMarkingAnswer(final ExamAttemptAnswerEntity row) {
    return new MarkingAnswer(
        row.getAttemptId(), row.getQuestionRevisionId(), readOrNull(row.getResponse()));
  }

  /** An unreadable answer is left to a person instead of failing the batch it is marked in. */
  private AnswerResponse readOrNull(final String document) {
    try {
      return json.readValue(document, AnswerResponse.class);
    } catch (JacksonException unreadable) {
      return null;
    }
  }

  String write(final Object document) {
    if (document == null) {
      return null;
    }
    try {
      return json.writeValueAsString(document);
    } catch (JacksonException failure) {
      throw new IllegalStateException(AssessmentMessages.DOCUMENT_UNWRITABLE, failure);
    }
  }

  private <T> T read(final String document, final TypeReference<T> type) {
    if (document == null) {
      return null;
    }
    try {
      return json.readValue(document, type);
    } catch (JacksonException failure) {
      throw new IllegalStateException(AssessmentMessages.DOCUMENT_UNREADABLE, failure);
    }
  }
}
