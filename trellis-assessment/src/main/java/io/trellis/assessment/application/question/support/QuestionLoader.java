package io.trellis.assessment.application.question.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.application.question.port.QuestionRepository;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.question.model.Question;
import io.trellis.assessment.domain.question.model.QuestionRevision;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Loads a question the caller owns, or reports it missing. */
@Service
@RequiredArgsConstructor
public class QuestionLoader {

  private final QuestionRepository questionRepository;

  public Question requireOwned(final RequestContext ctx, final String id) {
    final Long ownerId = Caller.ownerId(ctx);
    return Caller.parseId(id)
        .flatMap(questionRepository::findById)
        .filter(question -> question.ownerId().equals(ownerId))
        .orElseThrow(() -> AssessmentErrors.questionNotFound(id));
  }

  public QuestionRevision currentRevisionOf(final Question question) {
    return questionRepository
        .findRevision(question.id(), question.currentRevision())
        .orElseThrow(
            () ->
                new IllegalStateException(
                    AssessmentMessages.QUESTION_NOT_FOUND.formatted(question.id())));
  }
}
