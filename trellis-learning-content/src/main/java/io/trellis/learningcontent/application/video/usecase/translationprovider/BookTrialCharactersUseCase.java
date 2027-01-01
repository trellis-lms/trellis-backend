package io.trellis.learningcontent.application.video.usecase.translationprovider;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.security.TranslationProviderPermissions;
import io.trellis.learningcontent.application.video.support.TranslationCharacterLedger;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The same booking for an administrator's test, which sends characters too. */
@Service
@RequiredArgsConstructor
public class BookTrialCharactersUseCase {
  private final TranslationCharacterLedger ledger;

  @SecurityAudited(value = SecurityAction.TRANSLATION_PROVIDER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = TranslationProviderPermissions.MANAGE_KEYS)
  @Transactional
  @Observed(name = "video.translation.provider.trial.characters.reserve")
  public boolean execute(
      final RequestContext ctx,
      final String key,
      final TranslationAiProvider provider,
      final long characters) {
    return ledger.reserve(key, provider, characters, ctx.requestTime());
  }
}
