package io.trellis.assessment.application.question.support;

import io.trellis.assessment.application.question.port.QuestionRepository;
import io.trellis.assessment.domain.question.model.Question;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.question.model.QuestionRevision;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** The two ways a question changes: it is born with revision 1, or gains the next revision. */
@Service
@RequiredArgsConstructor
public class QuestionWriter {

  private final QuestionRepository questionRepository;
  private final QuestionPictures pictures;
  private final Clock clock;

  public Written create(final Long ownerId, final Long bankId, final QuestionBody authored) {
    final QuestionBody body = authored.neutralized();
    final Instant now = clock.instant();
    final Question question = questionRepository.create(ownerId, bankId, now);
    final QuestionRevision revision =
        questionRepository.addRevision(question.id(), Question.FIRST_REVISION, body, now);
    pictures.record(ownerId, revision);
    return new Written(question, revision);
  }

  /**
   * Adds a revision when the body differs from the current one, and files the question in {@code
   * bankId}. The stored head moves only if it is still at {@code current}'s revision.
   */
  public Written revise(
      final Question question,
      final QuestionRevision current,
      final Long bankId,
      final QuestionBody authored) {
    final QuestionBody body = authored.neutralized();
    final Instant now = clock.instant();
    final boolean sameBody = current.body().equals(body);
    if (sameBody && question.bankId().equals(bankId)) {
      return new Written(question, current);
    }

    final Question next =
        new Question(
            question.id(),
            question.ownerId(),
            bankId,
            sameBody ? current.number() : current.number() + 1,
            question.createdAt(),
            now);
    questionRepository.update(next, current.number());
    if (sameBody) {
      return new Written(next, current);
    }
    final QuestionRevision revision =
        questionRepository.addRevision(question.id(), next.currentRevision(), body, now);
    pictures.record(question.ownerId(), revision);
    return new Written(next, revision);
  }

  public record Written(Question question, QuestionRevision revision) {}
}
