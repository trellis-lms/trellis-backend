package io.trellis.assessment.application.selfstudy.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.selfstudy.mapper.PracticeSetMapper;
import io.trellis.assessment.application.selfstudy.port.PracticeSetRepository;
import io.trellis.assessment.application.selfstudy.support.PracticeSetPictures;
import io.trellis.assessment.application.selfstudy.validation.PracticeSetContent;
import io.trellis.assessment.application.selfstudy.view.PracticeSetView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import io.trellis.assessment.domain.selfstudy.policy.QuestionIdentity;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CreatePracticeSetUseCase {
  private static final long FIRST_VERSION = 1;

  private final PracticeSetRepository sets;
  private final PracticeSetPictures pictures;
  private final ValidationPipeline<PracticeSetContent> validationPipeline;
  private final Clock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.PRACTICE_SET_USE)
  // The key is scoped to the caller: two users may well pick the same client-generated key.
  @Idempotent(key = "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #idempotencyKey")
  @Transactional
  @Observed(name = "practice-set.create")
  public PracticeSetView execute(
      final RequestContext ctx, final PracticeSetContent content, final String idempotencyKey) {
    validationPipeline.validate(ctx, content);

    final Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
    final PracticeSet created =
        sets.create(
            new PracticeSet(
                null,
                Caller.ownerId(ctx),
                content.title(),
                content.subject(),
                content.text(),
                content.described(QuestionIdentity.identifyNew(content.questionContents())),
                FIRST_VERSION,
                now,
                now,
                null,
                null));
    pictures.keep(created, content.pictureRefs());
    return PracticeSetMapper.toPracticeSetView(created);
  }
}
