package io.trellis.assessment.infrastructure.persistence.selfstudy;

import io.trellis.assessment.domain.selfstudy.model.MockAnswer;
import io.trellis.assessment.domain.selfstudy.model.MockExam;
import io.trellis.assessment.domain.selfstudy.model.MockQuestion;
import io.trellis.assessment.domain.selfstudy.model.MockScore;
import io.trellis.assessment.domain.selfstudy.model.MockSettings;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
class MockExamEntityMapper {
  private static final TypeReference<List<MockQuestion>> QUESTIONS = new TypeReference<>() {};
  private static final TypeReference<List<MockAnswer>> ANSWERS = new TypeReference<>() {};

  private final JsonMapper json;

  String write(final Object value) {
    return json.writeValueAsString(value);
  }

  SelfStudyMockEntity toEntity(final MockExam exam) {
    final SelfStudyMockEntity entity = new SelfStudyMockEntity();
    entity.setSetId(exam.setId());
    entity.setLearnerId(exam.learnerId());
    entity.setClientAttemptId(exam.clientAttemptId());
    entity.setSettings(write(exam.settings()));
    entity.setQuestions(write(exam.questions()));
    entity.setAnswers(write(exam.answers()));
    entity.setStartedAt(exam.startedAt());
    entity.setDeadlineAt(exam.deadlineAt());
    return entity;
  }

  MockExam toDomain(final SelfStudyMockEntity entity) {
    return new MockExam(
        entity.getId(),
        entity.getSetId(),
        entity.getLearnerId(),
        entity.getClientAttemptId(),
        json.readValue(entity.getSettings(), MockSettings.class),
        json.readValue(entity.getQuestions(), QUESTIONS),
        json.readValue(entity.getAnswers(), ANSWERS),
        entity.getStartedAt(),
        entity.getDeadlineAt(),
        entity.getSubmittedAt(),
        entity.getSubmittedAt() == null
            ? null
            : new MockScore(entity.getScore(), entity.getRightCount(), entity.getMarkedCount()));
  }
}
