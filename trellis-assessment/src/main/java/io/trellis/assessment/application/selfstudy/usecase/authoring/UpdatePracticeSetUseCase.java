package io.trellis.assessment.application.selfstudy.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.selfstudy.mapper.PracticeSetMapper;
import io.trellis.assessment.application.selfstudy.port.PracticeSetRepository;
import io.trellis.assessment.application.selfstudy.support.PracticeSetPictures;
import io.trellis.assessment.application.selfstudy.support.PracticeSets;
import io.trellis.assessment.application.selfstudy.validation.PracticeSetContent;
import io.trellis.assessment.application.selfstudy.view.PracticeSetView;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import io.trellis.assessment.domain.selfstudy.policy.QuestionIdentity;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UpdatePracticeSetUseCase {
  private final PracticeSetRepository sets;
  private final PracticeSets practiceSets;
  private final PracticeSetPictures pictures;
  private final ValidationPipeline<PracticeSetContent> validationPipeline;
  private final Clock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.PRACTICE_SET_USE)
  @Transactional
  @Observed(name = "practice-set.update")
  public PracticeSetView execute(
      final RequestContext ctx,
      final String id,
      final long expectedVersion,
      final PracticeSetContent content) {
    final PracticeSet set = practiceSets.requireOwned(ctx, id);
    if (set.version() != expectedVersion) {
      throw AssessmentErrors.versionMismatch(id, set.version(), expectedVersion);
    }
    validationPipeline.validate(ctx, content);

    final PracticeSet next =
        new PracticeSet(
            set.id(),
            set.learnerId(),
            content.title(),
            content.subject(),
            content.text(),
            content.described(
                QuestionIdentity.identify(content.questionContents(), set.questions())),
            set.version() + 1,
            set.createdAt(),
            clock.instant().truncatedTo(ChronoUnit.MICROS),
            set.lastPractisedAt(),
            set.bestScore());
    sets.update(next);
    pictures.keep(next, content.pictureRefs());

    return PracticeSetMapper.toPracticeSetView(next);
  }
}
