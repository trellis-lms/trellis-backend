package io.trellis.learningcontent.application.video.usecase.captionsource;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.dto.CaptionProvider;
import io.trellis.learningcontent.api.dto.CaptionSource;
import io.trellis.learningcontent.api.security.CaptionSourcePermissions;
import io.trellis.learningcontent.application.video.port.ProviderKeyCipher;
import io.trellis.learningcontent.application.video.port.ProviderKeyRepository;
import io.trellis.learningcontent.application.video.support.CaptionCallAccess;
import io.trellis.learningcontent.application.video.view.WorkerProviderKeyView;
import java.util.Arrays;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The one place a key leaves the database in the clear: for the workers, each of which gets only
 * the accounts of the sources it may spend under.
 */
@Service
@RequiredArgsConstructor
public class ReadProviderKeysUseCase {
  private final ProviderKeyRepository providerKeys;
  private final ProviderKeyCipher cipher;
  private final CaptionCallAccess access;

  @SecurityAudited(value = SecurityAction.CAPTION_SOURCE_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = CaptionSourcePermissions.READ_KEYS)
  @Transactional(readOnly = true)
  @Observed(name = "video.caption.source.key.read")
  public List<WorkerProviderKeyView> execute(final RequestContext ctx) {
    // A refused key stays refused until it is replaced, also for a worker that just started.
    return providerKeys.all().stream()
        .filter(record -> record.rejectedAt() == null)
        .filter(record -> paysFor(ctx, record.provider()))
        .map(
            record ->
                new WorkerProviderKeyView(
                    record.provider(),
                    String.valueOf(record.id()),
                    cipher.open(record.provider(), record.id(), record.sealed())))
        .toList();
  }

  private boolean paysFor(final RequestContext ctx, final CaptionProvider provider) {
    return Arrays.stream(CaptionSource.values())
        .anyMatch(
            source ->
                source.provider().filter(provider::equals).isPresent()
                    && access.allows(ctx, source));
  }
}
