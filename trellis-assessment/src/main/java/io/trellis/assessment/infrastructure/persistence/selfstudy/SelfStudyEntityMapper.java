package io.trellis.assessment.infrastructure.persistence.selfstudy;

import io.trellis.assessment.domain.selfstudy.model.MockMark;
import io.trellis.assessment.domain.selfstudy.model.PracticeQuestion;
import io.trellis.assessment.domain.selfstudy.model.PracticeQuestions;
import io.trellis.assessment.domain.selfstudy.model.PracticeRun;
import io.trellis.assessment.domain.selfstudy.model.PracticeRunAnswer;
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

  PracticeRun toDomain(
      final SelfStudyRunEntity entity, final List<SelfStudyRunAnswerEntity> answers) {
    return new PracticeRun(
        entity.getId(),
        entity.getSetId(),
        entity.getLearnerId(),
        entity.getClientRunId(),
        entity.getScore(),
        answers.stream()
            .map(
                answer ->
                    new PracticeRunAnswer(
                        answer.getQuestionId(),
                        answer.getStatementId(),
                        List.of(),
                        answer.getTyped(),
                        MockMark.valueOf(answer.getMark()),
                        answer.isKnown()))
            .toList(),
        entity.getPractisedAt(),
        entity.getRecordedAt());
  }

  SelfStudyRunAnswerEntity toEntity(
      final Long runId, final int position, final PracticeRunAnswer answer) {
    final SelfStudyRunAnswerEntity entity = new SelfStudyRunAnswerEntity();
    entity.setRunId(runId);
    entity.setPosition(position);
    entity.setQuestionId(answer.questionId());
    entity.setStatementId(answer.statementId());
    entity.setTyped(answer.typed());
    entity.setMark(answer.mark().name());
    entity.setKnown(answer.known());
    return entity;
  }

  SelfStudyRunChoiceEntity toEntity(final Long runId, final int position, final String choiceId) {
    final SelfStudyRunChoiceEntity entity = new SelfStudyRunChoiceEntity();
    entity.setRunId(runId);
    entity.setPosition(position);
    entity.setChoiceId(choiceId);
    return entity;
  }

  List<PracticeQuestion> questions(final SelfStudySetEntity entity) {
    return json.readValue(entity.getQuestions(), QUESTIONS);
  }

  String write(final PracticeQuestions questions) {
    return json.writeValueAsString(questions.items());
  }
}
