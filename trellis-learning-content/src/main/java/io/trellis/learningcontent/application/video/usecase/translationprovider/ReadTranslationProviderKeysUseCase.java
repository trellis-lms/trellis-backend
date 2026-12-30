package io.trellis.learningcontent.application.video.usecase.translationprovider;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.security.TranslationProviderPermissions;
import io.trellis.learningcontent.application.video.port.ProviderKeyCipher;
import io.trellis.learningcontent.application.video.support.TranslationAvailability;
import io.trellis.learningcontent.application.video.view.WorkerTranslationProviderView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The one place a translation key leaves the database in the clear: for the worker. */
@Service
@RequiredArgsConstructor
public class ReadTranslationProviderKeysUseCase {
  private final TranslationAvailability availability;
  private final ProviderKeyCipher cipher;

  @SecurityAudited(value = SecurityAction.TRANSLATION_PROVIDER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = TranslationProviderPermissions.READ_KEYS)
  @Transactional(readOnly = true)
  @Observed(name = "video.translation.provider.key.read")
  public List<WorkerTranslationProviderView> execute(final RequestContext ctx) {
    return availability.usable().stream()
        .map(
            usable ->
                new WorkerTranslationProviderView(
                    usable.setting().provider(),
                    usable.setting().model(),
                    String.valueOf(usable.key().id()),
                    usable.key().limit() != null,
                    cipher.open(
                        usable.setting().provider(), usable.key().id(), usable.key().sealed())))
        .toList();
  }
}
