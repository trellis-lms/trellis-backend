package io.trellis.learningcontent.application.video.usecase.translationprovider;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.dto.TranslationRouting;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.security.TranslationProviderPermissions;
import io.trellis.learningcontent.application.video.mapper.TranslationProviderMapper;
import io.trellis.learningcontent.application.video.port.TranslationProviderRepository;
import io.trellis.learningcontent.application.video.support.TranslationProvidersReader;
import io.trellis.learningcontent.application.video.view.TranslationProvidersView;
import io.trellis.learningcontent.domain.video.model.TranslationProviderPolicy;
import io.trellis.learningcontent.domain.video.value.TranslationLimits;
import io.trellis.learningcontent.domain.video.value.TranslationProviderPolicyChange;
import io.trellis.learningcontent.domain.video.value.TranslationProviderSetting;
import io.trellis.platform.aspect.audit.AuditEntry;
import io.trellis.platform.aspect.audit.AuditRecorder;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Saves the order, the switches, the models, the limits and the routing at once. */
@Service
@RequiredArgsConstructor
public class SaveTranslationProvidersUseCase {
  public static final String AUDIT_ACTION = "translation-provider.policy-updated";
  public static final String AGGREGATE_TYPE = "TranslationProviderPolicy";
  private static final String SINGLETON_ID = "1";

  private final TranslationProviderRepository repository;
  private final TranslationProvidersReader reader;
  private final ValidationPipeline<SaveTranslationProvidersCommand> validationPipeline;
  private final AuditRecorder auditRecorder;

  @SecurityAudited(value = SecurityAction.TRANSLATION_PROVIDER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = TranslationProviderPermissions.MANAGE)
  @Transactional
  @Observed(name = "video.translation.provider.save")
  public TranslationProvidersView execute(
      final RequestContext ctx, final SaveTranslationProvidersCommand command) {
    validationPipeline.validate(ctx, command);

    final TranslationProviderPolicy before =
        new TranslationProviderPolicy(
            repository.version(), repository.settings(), repository.limits(), repository.routing());
    if (before.version() != command.expectedVersion()) {
      throw VideoErrors.translationProviderConflict(reader.current());
    }

    final TranslationLimits kept = before.limits();
    final TranslationLimits limits =
        new TranslationLimits(
            Objects.requireNonNullElse(command.dailyRequestsPerUser(), kept.dailyRequestsPerUser()),
            Objects.requireNonNullElse(command.dailyRequestsTotal(), kept.dailyRequestsTotal()),
            Objects.requireNonNullElse(command.maxTranscriptChars(), kept.maxTranscriptChars()));
    final TranslationRouting routing =
        Objects.requireNonNullElse(command.routing(), before.routing());
    final List<TranslationProviderSetting> settings =
        command.settings().stream().map(next -> keepingLimit(before, next)).toList();
    final List<TranslationProviderPolicyChange> changes =
        before.changesTo(settings, limits, routing);
    if (changes.isEmpty()) {
      return reader.current();
    }

    final Instant now = ctx.requestTime();
    final Long author = ActorIds.userIdOf(ctx.actor()).orElse(null);
    if (!repository.advanceVersion(command.expectedVersion(), now, author)) {
      throw VideoErrors.translationProviderConflict(reader.current());
    }

    repository.replaceSettings(settings);
    repository.setLimits(limits);
    repository.setRouting(routing);
    repository.recordChanges(
        changes.stream().map(TranslationProviderMapper::toTranslationProviderChangeView).toList(),
        now,
        author);
    auditRecorder.record(new AuditEntry(now, ctx, AUDIT_ACTION, AGGREGATE_TYPE, SINGLETON_ID));

    return reader.current();
  }

  private static TranslationProviderSetting keepingLimit(
      final TranslationProviderPolicy before, final TranslationProviderSetting next) {
    return before.settings().stream()
        .filter(stored -> stored.provider() == next.provider())
        .findFirst()
        .map(next::keepingLimitOf)
        .orElse(next);
  }
}
