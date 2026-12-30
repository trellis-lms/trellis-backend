package io.trellis.learningcontent.application.video.usecase.translationprovider;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationProviderChangeKind;
import io.trellis.learningcontent.api.security.TranslationProviderPermissions;
import io.trellis.learningcontent.application.video.port.TranslationProviderKeyRepository;
import io.trellis.learningcontent.application.video.port.TranslationProviderRepository;
import io.trellis.learningcontent.application.video.support.TranslationProvidersReader;
import io.trellis.learningcontent.application.video.view.TranslationProviderChangeView;
import io.trellis.learningcontent.application.video.view.TranslationProvidersView;
import io.trellis.platform.aspect.audit.AuditEntry;
import io.trellis.platform.aspect.audit.AuditRecorder;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Removing a key that is not there changes and records nothing. */
@Service
@RequiredArgsConstructor
public class RemoveTranslationKeyUseCase {
  public static final String AUDIT_ACTION = "translation-provider.key-removed";

  private final TranslationProviderKeyRepository providerKeys;
  private final TranslationProviderRepository repository;
  private final TranslationProvidersReader reader;
  private final AuditRecorder auditRecorder;

  @SecurityAudited(value = SecurityAction.TRANSLATION_PROVIDER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = TranslationProviderPermissions.MANAGE_KEYS)
  @Transactional
  @Observed(name = "video.translation.provider.key.remove")
  public TranslationProvidersView execute(
      final RequestContext ctx, final TranslationAiProvider provider) {
    // The policy row before the key row, the order every writer takes.
    repository.lockPolicy();
    if (providerKeys.remove(provider)) {
      final Instant now = ctx.requestTime();
      final Long author = ActorIds.userIdOf(ctx.actor()).orElse(null);
      repository.touch(now, author);
      repository.recordChanges(
          List.of(
              new TranslationProviderChangeView(
                  TranslationProviderChangeKind.KEY_REMOVED, provider)),
          now,
          author);
      auditRecorder.record(
          new AuditEntry(
              now, ctx, AUDIT_ACTION, SaveTranslationKeyUseCase.AGGREGATE_TYPE, provider.name()));
    }
    return reader.current();
  }
}
