package io.trellis.learningcontent.application.video.usecase.captionsource;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.dto.CaptionChangeKind;
import io.trellis.learningcontent.api.security.CaptionSourcePermissions;
import io.trellis.learningcontent.application.video.port.CaptionSourceRepository;
import io.trellis.learningcontent.application.video.port.ProviderKeyCipher;
import io.trellis.learningcontent.application.video.port.ProviderKeyRecord;
import io.trellis.learningcontent.application.video.port.ProviderKeyRepository;
import io.trellis.learningcontent.application.video.support.CaptionSourcesReader;
import io.trellis.learningcontent.application.video.view.CaptionChangeView;
import io.trellis.learningcontent.application.video.view.CaptionSourcesView;
import io.trellis.platform.aspect.audit.AuditEntry;
import io.trellis.platform.aspect.audit.AuditRecorder;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Stores a paying account's key sealed. Not {@code @Idempotent}: that would store the request, and
 * saving the same key twice only makes a new revision of it.
 */
@Service
@RequiredArgsConstructor
public class SaveProviderKeyUseCase {
  public static final String AUDIT_ACTION = "caption-source.key-saved";
  public static final String AGGREGATE_TYPE = "CaptionProviderKey";
  private static final int VISIBLE_CHARACTERS = 4;

  private final ProviderKeyRepository providerKeys;
  private final ProviderKeyCipher cipher;
  private final CaptionSourceRepository repository;
  private final CaptionSourcesReader reader;
  private final ValidationPipeline<SaveProviderKeyCommand> validationPipeline;
  private final AuditRecorder auditRecorder;

  @SecurityAudited(value = SecurityAction.CAPTION_SOURCE_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = CaptionSourcePermissions.MANAGE_KEYS)
  @Transactional
  @Observed(name = "video.caption.source.key.save")
  public CaptionSourcesView execute(
      final RequestContext ctx, final SaveProviderKeyCommand command) {
    validationPipeline.validate(ctx, command);

    final Instant now = ctx.requestTime();
    final Long author = ActorIds.userIdOf(ctx.actor()).orElse(null);
    final long id = providerKeys.nextId();
    final String key = command.key();

    // Touching the policy row first locks it, so two saves of one provider run one after the other.
    repository.touch(now, author);
    providerKeys.replace(
        new ProviderKeyRecord(
            id,
            command.provider(),
            cipher.seal(command.provider(), id, key),
            key.substring(key.length() - VISIBLE_CHARACTERS),
            null,
            author,
            now));
    // A rest was earned by the key that is gone.
    repository.clearRests(command.provider());
    repository.recordChanges(
        List.of(new CaptionChangeView(CaptionChangeKind.KEY_SAVED, null, command.provider())),
        now,
        author);
    auditRecorder.record(
        new AuditEntry(now, ctx, AUDIT_ACTION, AGGREGATE_TYPE, command.provider().name()));

    return reader.current();
  }
}
