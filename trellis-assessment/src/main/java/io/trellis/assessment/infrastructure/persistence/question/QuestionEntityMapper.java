package io.trellis.assessment.infrastructure.persistence.question;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.application.question.port.AnswerKeyCipher;
import io.trellis.assessment.application.question.view.QuestionView;
import io.trellis.assessment.domain.question.model.AnswerKey;
import io.trellis.assessment.domain.question.model.Question;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.question.model.QuestionContent;
import io.trellis.assessment.domain.question.model.QuestionRevision;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** The only code that reads or writes the content and the encrypted answer key of a revision. */
@Component
@RequiredArgsConstructor
class QuestionEntityMapper {
  private final JsonMapper json;
  private final AnswerKeyCipher cipher;

  static Question toDomain(final QuestionEntity entity) {
    return new Question(
        entity.getId(),
        entity.getOwnerId(),
        entity.getBankId(),
        entity.getCurrentRevision(),
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }

  QuestionRevision toDomain(final QuestionRevisionEntity entity) {
    return new QuestionRevision(
        entity.getId(),
        entity.getQuestionId(),
        entity.getNumber(),
        toBody(entity),
        entity.getCreatedAt());
  }

  QuestionView toQuestionView(
      final QuestionEntity question, final QuestionRevisionEntity revision) {
    final QuestionBody body = toBody(revision);
    return new QuestionView(
        question.getId().toString(),
        question.getBankId().toString(),
        revision.getId().toString(),
        revision.getNumber(),
        body.type(),
        body.prompt(),
        body.content(),
        body.answerKey(),
        body.explanation(),
        body.subject(),
        body.topic(),
        body.difficulty(),
        body.language(),
        question.getUpdatedAt());
  }

  QuestionRevisionEntity toNewRow(
      final Long questionId, final int number, final QuestionBody body, final Instant now) {
    final QuestionRevisionEntity entity = new QuestionRevisionEntity();
    entity.setQuestionId(questionId);
    entity.setNumber(number);
    entity.setType(body.type());
    entity.setPrompt(body.prompt());
    entity.setContent(write(body.content()));
    final AnswerKeyCipher.Sealed sealed = cipher.seal(questionId, number, write(body.answerKey()));
    entity.setAnswerKeyId(sealed.keyId());
    entity.setAnswerKeyNonce(sealed.nonce());
    entity.setAnswerKey(sealed.ciphertext());
    entity.setExplanation(body.explanation());
    entity.setSubject(body.subject());
    entity.setTopic(body.topic());
    entity.setDifficulty(body.difficulty());
    entity.setLanguage(body.language());
    entity.setCreatedAt(now);
    return entity;
  }

  private QuestionBody toBody(final QuestionRevisionEntity entity) {
    final String answerKey =
        cipher.open(
            entity.getQuestionId(),
            entity.getNumber(),
            new AnswerKeyCipher.Sealed(
                entity.getAnswerKeyId(), entity.getAnswerKeyNonce(), entity.getAnswerKey()));

    return new QuestionBody(
        entity.getType(),
        entity.getPrompt(),
        read(entity.getContent(), QuestionContent.class),
        read(answerKey, AnswerKey.class),
        entity.getExplanation(),
        entity.getSubject(),
        entity.getTopic(),
        entity.getDifficulty(),
        entity.getLanguage());
  }

  private <T> T read(final String document, final Class<T> type) {
    try {
      return json.readValue(document, type);
    } catch (JacksonException failure) {
      throw new IllegalStateException(AssessmentMessages.DOCUMENT_UNREADABLE, failure);
    }
  }

  private String write(final Object document) {
    try {
      return json.writeValueAsString(document);
    } catch (JacksonException failure) {
      throw new IllegalStateException(AssessmentMessages.DOCUMENT_UNWRITABLE, failure);
    }
  }
}
