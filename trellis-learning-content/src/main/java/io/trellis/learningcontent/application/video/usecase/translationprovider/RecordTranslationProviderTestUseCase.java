package io.trellis.learningcontent.application.video.usecase.translationprovider;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationProviderTestOutcome;
import io.trellis.learningcontent.api.security.TranslationProviderPermissions;
import io.trellis.learningcontent.application.video.port.TranslationProviderKeyRepository;
import io.trellis.learningcontent.application.video.port.TranslationProviderRepository;
import io.trellis.platform.aspect.audit.AuditEntry;
import io.trellis.platform.aspect.audit.AuditRecorder;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Keeps what is noted about the key in step with what a test just found. */
@Service
@RequiredArgsConstructor
public class RecordTranslationProviderTestUseCase {
  public static final String AUDIT_ACTION = "translation-provider.tested";

  private final TranslationProviderKeyRepository providerKeys;
  private final TranslationProviderRepository repository;
  private final AuditRecorder auditRecorder;

  @SecurityAudited(value = SecurityAction.TRANSLATION_PROVIDER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = TranslationProviderPermissions.MANAGE_KEYS)
  @Transactional
  @Observed(name = "video.translation.provider.test.record")
  public void execute(
      final RequestContext ctx,
      final TranslationAiProvider provider,
      final long revision,
      final TranslationProviderTestOutcome outcome) {
    final Instant now = ctx.requestTime();
    repository.lockPolicy();
    if (outcome == TranslationProviderTestOutcome.KEY_REFUSED) {
      providerKeys.markRejected(provider, revision, now);
    } else if (outcome == TranslationProviderTestOutcome.OK) {
      providerKeys.clearRejected(provider, revision);
      providerKeys.clearLimit(provider, revision);
    }
    auditRecorder.record(
        new AuditEntry(
            now, ctx, AUDIT_ACTION, SaveTranslationKeyUseCase.AGGREGATE_TYPE, provider.name()));
  }
}
