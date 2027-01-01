package io.trellis.learningcontent.application.video.usecase.translationprovider;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.security.TranslationProviderPermissions;
import io.trellis.learningcontent.application.video.support.TranslationCharacterLedger;
import io.trellis.learningcontent.application.video.view.TranslationBookingClosedView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The worker's word that a request was sent, or may have been: its characters are spent. */
@Service
@RequiredArgsConstructor
public class SettleTranslationCharactersUseCase {
  private final TranslationCharacterLedger ledger;

  @SecurityAudited(value = SecurityAction.TRANSLATION_PROVIDER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = TranslationProviderPermissions.READ_KEYS)
  @Transactional
  @Observed(name = "video.translation.provider.characters.settle")
  public TranslationBookingClosedView execute(
      final RequestContext ctx, final String key, final long characters) {
    return new TranslationBookingClosedView(ledger.settle(key, characters));
  }
}
