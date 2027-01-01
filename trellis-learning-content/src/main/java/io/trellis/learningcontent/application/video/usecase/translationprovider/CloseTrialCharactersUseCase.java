package io.trellis.learningcontent.application.video.usecase.translationprovider;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.security.TranslationProviderPermissions;
import io.trellis.learningcontent.application.video.support.TranslationCharacterLedger;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Settles a test's booking when its request may have left, else gives it back. */
@Service
@RequiredArgsConstructor
public class CloseTrialCharactersUseCase {
  private final TranslationCharacterLedger ledger;

  @SecurityAudited(value = SecurityAction.TRANSLATION_PROVIDER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = TranslationProviderPermissions.MANAGE_KEYS)
  @Transactional
  @Observed(name = "video.translation.provider.trial.characters.close")
  public void execute(
      final RequestContext ctx, final String key, final boolean sent, final long characters) {
    if (sent) {
      ledger.settle(key, characters);
    } else {
      ledger.release(key);
    }
  }
}
