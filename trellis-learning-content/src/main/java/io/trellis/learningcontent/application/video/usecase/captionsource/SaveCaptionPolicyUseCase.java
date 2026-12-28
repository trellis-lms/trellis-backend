package io.trellis.learningcontent.application.video.usecase.captionsource;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.security.CaptionSourcePermissions;
import io.trellis.learningcontent.application.video.mapper.CaptionSourceMapper;
import io.trellis.learningcontent.application.video.port.CaptionSourceRepository;
import io.trellis.learningcontent.application.video.support.CaptionSourcesReader;
import io.trellis.learningcontent.application.video.view.CaptionSourcesView;
import io.trellis.learningcontent.domain.video.model.CaptionPolicy;
import io.trellis.learningcontent.domain.video.value.CaptionPolicyChange;
import io.trellis.platform.aspect.audit.AuditEntry;
import io.trellis.platform.aspect.audit.AuditRecorder;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Saves the order, the switches and the caps at once, so a reorder is never half applied. */
@Service
@RequiredArgsConstructor
public class SaveCaptionPolicyUseCase {
  public static final String AUDIT_ACTION = "caption-source.policy-updated";
  public static final String AGGREGATE_TYPE = "CaptionSourcePolicy";
  private static final String SINGLETON_ID = "1";

  private final CaptionSourceRepository repository;
  private final CaptionSourcesReader reader;
  private final ValidationPipeline<SaveCaptionPolicyCommand> validationPipeline;
  private final AuditRecorder auditRecorder;

  @SecurityAudited(value = SecurityAction.CAPTION_SOURCE_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = CaptionSourcePermissions.MANAGE)
  @Transactional
  @Observed(name = "video.caption.source.save")
  public CaptionSourcesView execute(
      final RequestContext ctx, final SaveCaptionPolicyCommand command) {
    validationPipeline.validate(ctx, command);

    final CaptionPolicy before =
        CaptionSourceMapper.toCaptionPolicy(
            repository.version(), repository.sources(), repository.dailyRequestsPerUser());
    if (before.version() != command.expectedVersion()) {
      throw VideoErrors.captionPolicyConflict(reader.current());
    }

    final int requests =
        command.dailyRequestsPerUser() == null
            ? before.dailyRequestsPerUser()
            : command.dailyRequestsPerUser();
    final List<CaptionPolicyChange> changes = before.changesTo(command.settings(), requests);
    if (changes.isEmpty()) {
      return reader.current();
    }

    final Instant now = ctx.requestTime();
    final Long author = ActorIds.userIdOf(ctx.actor()).orElse(null);
    if (!repository.advanceVersion(command.expectedVersion(), now, author)) {
      throw VideoErrors.captionPolicyConflict(reader.current());
    }

    repository.replaceSettings(command.settings());
    repository.setDailyRequestsPerUser(requests);
    repository.recordChanges(
        changes.stream().map(CaptionSourceMapper::toCaptionChangeView).toList(), now, author);
    auditRecorder.record(new AuditEntry(now, ctx, AUDIT_ACTION, AGGREGATE_TYPE, SINGLETON_ID));

    return reader.current();
  }
}
