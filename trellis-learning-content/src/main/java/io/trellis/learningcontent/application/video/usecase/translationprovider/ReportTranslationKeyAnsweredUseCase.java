package io.trellis.learningcontent.application.video.usecase.translationprovider;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.security.TranslationProviderPermissions;
import io.trellis.learningcontent.application.video.port.TranslationProviderKeyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The worker's report that a key once at its limit answers again. */
@Service
@RequiredArgsConstructor
public class ReportTranslationKeyAnsweredUseCase {
  private final TranslationProviderKeyRepository providerKeys;

  @SecurityAudited(value = SecurityAction.TRANSLATION_PROVIDER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = TranslationProviderPermissions.READ_KEYS)
  @Transactional
  @Observed(name = "video.translation.provider.key.answered")
  public void execute(
      final RequestContext ctx, final TranslationAiProvider provider, final long revision) {
    providerKeys.clearLimit(provider, revision);
  }
}
