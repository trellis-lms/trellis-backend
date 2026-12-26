package io.trellis.assessment.infrastructure.persistence.questionset;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.application.questionset.port.QuestionSetShares;
import io.trellis.assessment.application.questionset.view.QuestionSetListItemView;
import io.trellis.assessment.domain.questionset.model.QuestionSet;
import io.trellis.assessment.domain.questionset.model.QuestionSetRevision;
import io.trellis.assessment.domain.questionset.model.RevisionItem;
import java.util.Arrays;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
class QuestionSetEntityMapper {
  private final JsonMapper json;

  static QuestionSet toDomain(final QuestionSetEntity entity) {
    return new QuestionSet(
        entity.getId(),
        entity.getOwnerId(),
        entity.getBankId(),
        entity.getLatestRevision(),
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }

  static RevisionItem toDomain(final QuestionSetRevisionItemEntity entity) {
    return new RevisionItem(
        entity.getSectionPosition(),
        entity.getPosition(),
        entity.getQuestionId(),
        entity.getQuestionRevisionId(),
        entity.getPoints());
  }

  static QuestionSetListItemView toListItemView(
      final QuestionSetEntity head, final QuestionSetRevisionEntity latest) {
    return new QuestionSetListItemView(
        head.getId().toString(),
        head.getBankId().toString(),
        latest.getNumber(),
        latest.getTitle(),
        latest.getSubject(),
        latest.getQuestionCount(),
        latest.getTotalPoints(),
        head.getUpdatedAt());
  }

  static QuestionSetRevisionItemEntity toNewRow(final Long revisionId, final RevisionItem item) {
    final QuestionSetRevisionItemEntity entity = new QuestionSetRevisionItemEntity();
    entity.setRevisionId(revisionId);
    entity.setSectionPosition(item.sectionPosition());
    entity.setPosition(item.position());
    entity.setQuestionId(item.questionId());
    entity.setQuestionRevisionId(item.questionRevisionId());
    entity.setPoints(item.points());
    return entity;
  }

  QuestionSetRevision toDomain(final QuestionSetRevisionEntity entity) {
    try {
      return new QuestionSetRevision(
          entity.getId(),
          entity.getQuestionSetId(),
          entity.getNumber(),
          entity.getTitle(),
          entity.getDescription(),
          entity.getSubject(),
          entity.getEssayRubricLabel(),
          Arrays.asList(json.readValue(entity.getSectionTitles(), String[].class)),
          entity.getQuestionCount(),
          entity.getTotalPoints(),
          entity.getCreatedAt());
    } catch (JacksonException failure) {
      throw new IllegalStateException(AssessmentMessages.DOCUMENT_UNREADABLE, failure);
    }
  }

  QuestionSetRevisionEntity toNewRow(final QuestionSetRevision revision) {
    final QuestionSetRevisionEntity entity = new QuestionSetRevisionEntity();
    entity.setQuestionSetId(revision.questionSetId());
    entity.setNumber(revision.number());
    entity.setTitle(revision.title());
    entity.setDescription(revision.description());
    entity.setSubject(revision.subject());
    entity.setEssayRubricLabel(revision.essayRubricLabel());
    try {
      entity.setSectionTitles(json.writeValueAsString(revision.sectionTitles()));
    } catch (JacksonException failure) {
      throw new IllegalStateException(AssessmentMessages.DOCUMENT_UNWRITABLE, failure);
    }
    entity.setQuestionCount(revision.questionCount());
    entity.setTotalPoints(revision.totalPoints());
    entity.setCreatedAt(revision.createdAt());
    return entity;
  }

  static QuestionSetShares.Share toShare(final QuestionSetShareEntity entity) {
    return new QuestionSetShares.Share(
        entity.getId(), entity.getQuestionSetId(), entity.getUserId(), entity.getCreatedAt());
  }

  static QuestionSetShares.SharedExam toSharedExam(
      final QuestionSetShareJpaRepository.SharedRow row) {
    return new QuestionSetShares.SharedExam(
        row.getQuestionSetId(),
        row.getOwnerId(),
        row.getTitle(),
        row.getSubject(),
        row.getQuestionCount(),
        row.getTotalPoints(),
        row.getSharedAt(),
        row.getUpdatedAt());
  }
}
