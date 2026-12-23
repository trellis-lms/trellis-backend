package io.trellis.learningcontent.application.video.usecase.captionsource;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.CaptionSourcePermissions;
import io.trellis.learningcontent.application.video.port.ProviderKeyCipher;
import io.trellis.learningcontent.application.video.port.ProviderKeyRepository;
import io.trellis.learningcontent.application.video.view.WorkerProviderKeyView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The one place a key leaves the database in the clear: for the worker. */
@Service
@RequiredArgsConstructor
public class ReadProviderKeysUseCase {
  private final ProviderKeyRepository providerKeys;
  private final ProviderKeyCipher cipher;

  @RequiresPermission(anyOf = CaptionSourcePermissions.READ_KEYS)
  @Transactional(readOnly = true)
  @Observed(name = "video.caption.source.key.read")
  public List<WorkerProviderKeyView> execute(final RequestContext ctx) {
    // A refused key stays refused until it is replaced, also for a worker that just started.
    return providerKeys.all().stream()
        .filter(record -> record.rejectedAt() == null)
        .map(
            record ->
                new WorkerProviderKeyView(
                    record.provider(),
                    String.valueOf(record.id()),
                    cipher.open(record.provider(), record.id(), record.sealed())))
        .toList();
  }
}
