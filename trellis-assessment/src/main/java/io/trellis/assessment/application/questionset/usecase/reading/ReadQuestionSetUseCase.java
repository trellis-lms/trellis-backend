package io.trellis.assessment.application.questionset.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.support.AttemptPapers;
import io.trellis.assessment.application.questionset.mapper.QuestionSetReadMapper;
import io.trellis.assessment.application.questionset.port.QuestionSetRepository;
import io.trellis.assessment.application.questionset.support.QuestionSetAccess;
import io.trellis.assessment.application.questionset.view.QuestionSetReadView;
import io.trellis.assessment.domain.questionset.model.QuestionSet;
import io.trellis.assessment.domain.questionset.model.QuestionSetRevision;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.UserDisplayNames;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** An exam as anyone with a way into it reads it, at its latest revision. */
@Service
@RequiredArgsConstructor
public class ReadQuestionSetUseCase {

  private final QuestionSetAccess access;
  private final QuestionSetRepository questionSetRepository;
  private final AttemptPapers papers;
  private final UserDisplayNames displayNames;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.QUESTION_SET_VIEW)
  @Transactional(readOnly = true)
  @Observed(name = "question-set.read")
  public QuestionSetReadView execute(final RequestContext ctx, final String id) {
    final QuestionSetAccess.Access found = access.requireReadable(ctx, id);
    final QuestionSet questionSet = found.questionSet();
    final QuestionSetRevision revision =
        questionSetRepository
            .findRevision(questionSet.id(), questionSet.latestRevision())
            .orElseThrow(
                () ->
                    AssessmentErrors.questionSetRevisionNotFound(id, questionSet.latestRevision()));

    return QuestionSetReadMapper.toReadView(
        revision,
        displayNames.namesOf(List.of(questionSet.ownerId())).get(questionSet.ownerId()),
        List.copyOf(found.paths()),
        QuestionSetReadMapper.toSectionViews(
            papers.read(questionSet.id(), questionSet.latestRevision())));
  }
}
