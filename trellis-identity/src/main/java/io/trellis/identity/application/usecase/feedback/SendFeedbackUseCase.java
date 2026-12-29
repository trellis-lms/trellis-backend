package io.trellis.identity.application.usecase.feedback;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.context.Actor;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.ForbiddenException;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.identity.application.mapper.FeedbackMapper;
import io.trellis.identity.application.port.FeedbackRepository;
import io.trellis.identity.application.support.SelfCallers;
import io.trellis.identity.application.view.FeedbackReceipt;
import io.trellis.identity.domain.feedback.NewFeedback;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Any signed-in person tells the administrators about a problem or an idea. */
@Service
@RequiredArgsConstructor
public class SendFeedbackUseCase {
  private final FeedbackRepository feedback;
  private final ValidationPipeline<SendFeedbackCommand> validationPipeline;

  @Idempotent(key = "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #idempotencyKey")
  @Transactional
  @Observed(name = "identity.feedback.send")
  public FeedbackReceipt execute(
      final RequestContext ctx, final SendFeedbackCommand command, final String idempotencyKey) {
    final Long userId = SelfCallers.userIdOf(ctx);
    // A program has an account too, but feedback is something a person says.
    if (!(ctx.actor() instanceof Actor.UserActor)) {
      throw new ForbiddenException();
    }
    validationPipeline.validate(ctx, command);

    final NewFeedback sent = FeedbackMapper.toNewFeedback(userId, command, ctx.requestTime());
    final Long id = feedback.create(sent);

    return new FeedbackReceipt(id, sent.createdAt());
  }
}
