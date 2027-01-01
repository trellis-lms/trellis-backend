package io.trellis.learningcontent.application.video.usecase.translationprovider;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationProviderLimit;
import io.trellis.learningcontent.api.security.TranslationProviderPermissions;
import io.trellis.learningcontent.application.video.port.TranslationProviderKeyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The worker's report of a key at its limit; one about a replaced key changes nothing. */
@Service
@RequiredArgsConstructor
public class ReportTranslationKeyLimitedUseCase {
  private final TranslationProviderKeyRepository providerKeys;

  @SecurityAudited(value = SecurityAction.TRANSLATION_PROVIDER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = TranslationProviderPermissions.READ_KEYS)
  @Transactional
  @Observed(name = "video.translation.provider.key.limited")
  public void execute(
      final RequestContext ctx,
      final TranslationAiProvider provider,
      final long revision,
      final TranslationProviderLimit limit) {
    providerKeys.markLimited(provider, revision, limit, ctx.requestTime());
  }
}
