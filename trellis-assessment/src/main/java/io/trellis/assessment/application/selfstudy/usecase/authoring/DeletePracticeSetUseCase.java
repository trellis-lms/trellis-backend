package io.trellis.assessment.application.selfstudy.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.mistake.support.MistakeRecorder;
import io.trellis.assessment.application.selfstudy.port.MockExamRepository;
import io.trellis.assessment.application.selfstudy.port.PracticeRunRepository;
import io.trellis.assessment.application.selfstudy.port.PracticeSetRepository;
import io.trellis.assessment.application.selfstudy.support.PracticeSetPictures;
import io.trellis.assessment.application.selfstudy.support.PracticeSets;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DeletePracticeSetUseCase {
  static final String AUDIT_ACTION = "practice-set.deleted";

  private final MistakeRecorder mistakes;
  private final PracticeSetRepository sets;
  private final PracticeRunRepository runs;
  private final MockExamRepository exams;
  private final PracticeSets practiceSets;
  private final PracticeSetPictures pictures;

  @RequiresPermission(anyOf = AssessmentPermissions.PRACTICE_SET_USE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = PracticeSet.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "practice-set.delete")
  public void execute(final RequestContext ctx, final String id) {
    // The lock keeps a run being recorded right now from outliving its set.
    final PracticeSet set = practiceSets.lockOwned(ctx, id);
    mistakes.forgetSet(set.id());
    runs.deleteOfSet(set.id());
    exams.deleteOfSet(set.id());
    pictures.release(set);
    sets.delete(set.id());
  }
}
