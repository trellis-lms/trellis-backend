package io.trellis.assessment.infrastructure.persistence.selfstudy;

import io.trellis.assessment.domain.selfstudy.model.PracticeOutcome;
import io.trellis.assessment.domain.selfstudy.model.PracticeQuestion;
import io.trellis.assessment.domain.selfstudy.model.PracticeQuestions;
import io.trellis.assessment.domain.selfstudy.model.PracticeRun;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
class SelfStudyEntityMapper {
  private static final TypeReference<List<PracticeQuestion>> QUESTIONS = new TypeReference<>() {};
  private static final TypeReference<List<PracticeOutcome>> OUTCOMES = new TypeReference<>() {};

  private final JsonMapper json;

  PracticeSet toDomain(final SelfStudySetEntity entity) {
    return new PracticeSet(
        entity.getId(),
        entity.getLearnerId(),
        entity.getTitle(),
        entity.getSubject(),
        entity.getExamText(),
        new PracticeQuestions(questions(entity), entity.getNextQuestionNumber()),
        entity.getVersion(),
        entity.getCreatedAt(),
        entity.getUpdatedAt(),
        entity.getLastPractisedAt(),
        entity.getBestScore());
  }

  PracticeRun toDomain(final SelfStudyRunEntity entity) {
    return new PracticeRun(
        entity.getId(),
        entity.getSetId(),
        entity.getLearnerId(),
        entity.getClientRunId(),
        entity.getScore(),
        json.readValue(entity.getOutcomes(), OUTCOMES),
        entity.getPractisedAt(),
        entity.getRecordedAt());
  }

  List<PracticeQuestion> questions(final SelfStudySetEntity entity) {
    return json.readValue(entity.getQuestions(), QUESTIONS);
  }

  String write(final PracticeQuestions questions) {
    return json.writeValueAsString(questions.items());
  }

  String write(final List<PracticeOutcome> outcomes) {
    return json.writeValueAsString(outcomes);
  }
}
