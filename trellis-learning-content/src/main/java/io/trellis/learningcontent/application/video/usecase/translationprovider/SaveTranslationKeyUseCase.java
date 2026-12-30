package io.trellis.learningcontent.application.video.usecase.translationprovider;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.dto.TranslationProviderChangeKind;
import io.trellis.learningcontent.api.security.TranslationProviderPermissions;
import io.trellis.learningcontent.application.video.port.ProviderKeyCipher;
import io.trellis.learningcontent.application.video.port.TranslationProviderKeyRecord;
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

/**
 * Stores a provider's key sealed. Not {@code @Idempotent}: that would store the request, and saving
 * the same key twice only makes a new revision of it.
 */
@Service
@RequiredArgsConstructor
public class SaveTranslationKeyUseCase {
  public static final String AUDIT_ACTION = "translation-provider.key-saved";
  public static final String AGGREGATE_TYPE = "TranslationProviderKey";
  private static final int VISIBLE_CHARACTERS = 4;

  private final TranslationProviderKeyRepository providerKeys;
  private final ProviderKeyCipher cipher;
  private final TranslationProviderRepository repository;
  private final TranslationProvidersReader reader;
  private final ValidationPipeline<SaveTranslationKeyCommand> validationPipeline;
  private final AuditRecorder auditRecorder;

  @SecurityAudited(value = SecurityAction.TRANSLATION_PROVIDER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = TranslationProviderPermissions.MANAGE_KEYS)
  @Transactional
  @Observed(name = "video.translation.provider.key.save")
  public TranslationProvidersView execute(
      final RequestContext ctx, final SaveTranslationKeyCommand command) {
    validationPipeline.validate(ctx, command);

    final Instant now = ctx.requestTime();
    final Long author = ActorIds.userIdOf(ctx.actor()).orElse(null);
    final long id = providerKeys.nextId();
    final String key = command.key();

    // Touching the policy row first locks it, so two saves of one provider run one after the other.
    repository.touch(now, author);
    providerKeys.replace(
        new TranslationProviderKeyRecord(
            id,
            command.provider(),
            cipher.seal(command.provider(), id, key),
            key.substring(key.length() - VISIBLE_CHARACTERS),
            null,
            null,
            null,
            author,
            now));
    repository.recordChanges(
        List.of(
            new TranslationProviderChangeView(
                TranslationProviderChangeKind.KEY_SAVED, command.provider())),
        now,
        author);
    auditRecorder.record(
        new AuditEntry(now, ctx, AUDIT_ACTION, AGGREGATE_TYPE, command.provider().name()));

    return reader.current();
  }
}
