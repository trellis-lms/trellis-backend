package io.trellis.learningcontent.application.video.usecase.translationprovider;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.security.TranslationProviderPermissions;
import io.trellis.learningcontent.application.video.support.TranslationCharacterLedger;
import io.trellis.learningcontent.application.video.view.TranslationReservationView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The worker's booking before it sends a request to a provider billed by the character. */
@Service
@RequiredArgsConstructor
public class ReserveTranslationCharactersUseCase {
  private final TranslationCharacterLedger ledger;

  @SecurityAudited(value = SecurityAction.TRANSLATION_PROVIDER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = TranslationProviderPermissions.READ_KEYS)
  @Transactional
  @Observed(name = "video.translation.provider.characters.reserve")
  public TranslationReservationView execute(
      final RequestContext ctx,
      final String key,
      final TranslationAiProvider provider,
      final long characters) {
    return new TranslationReservationView(
        ledger.reserve(key, provider, characters, ctx.requestTime()));
  }
}
