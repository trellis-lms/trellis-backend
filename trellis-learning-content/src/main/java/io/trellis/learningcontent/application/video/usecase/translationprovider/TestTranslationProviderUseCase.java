package io.trellis.learningcontent.application.video.usecase.translationprovider;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.dto.TranslationProviderTestOutcome;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.security.TranslationProviderPermissions;
import io.trellis.learningcontent.application.video.port.ProviderKeyCipher;
import io.trellis.learningcontent.application.video.port.TranslationProviderGateway;
import io.trellis.learningcontent.application.video.port.TranslationProviderKeyRecord;
import io.trellis.learningcontent.application.video.port.TranslationProviderKeyRepository;
import io.trellis.learningcontent.application.video.port.TranslationProviderRepository;
import io.trellis.learningcontent.application.video.view.TranslationProviderTestView;
import io.trellis.learningcontent.domain.video.value.TranslationProviderSetting;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * One tiny call with the saved key. No transaction is open while the provider is talked to, and
 * only the outcome leaves: never the key or the provider's own words.
 */
@Service
@RequiredArgsConstructor
public class TestTranslationProviderUseCase {
  private final TranslationProviderKeyRepository providerKeys;
  private final TranslationProviderRepository repository;
  private final ProviderKeyCipher cipher;
  private final TranslationProviderGateway gateway;
  private final ValidationPipeline<TestTranslationProviderCommand> validationPipeline;
  private final RecordTranslationProviderTestUseCase recordTest;

  @SecurityAudited(value = SecurityAction.TRANSLATION_PROVIDER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = TranslationProviderPermissions.MANAGE_KEYS)
  @Observed(name = "video.translation.provider.test")
  public TranslationProviderTestView execute(
      final RequestContext ctx, final TestTranslationProviderCommand command) {
    validationPipeline.validate(ctx, command);

    final TranslationProviderKeyRecord key =
        providerKeys.all().stream()
            .filter(record -> record.provider() == command.provider())
            .findFirst()
            .orElseThrow(() -> VideoErrors.translationKeyMissing(command.provider().name()));
    final String model =
        command.model() != null
            ? command.model()
            : repository.settings().stream()
                .filter(setting -> setting.provider() == command.provider())
                .map(TranslationProviderSetting::model)
                .findFirst()
                .orElseGet(command.provider()::defaultModel);

    final TranslationProviderTestOutcome outcome =
        gateway.test(
            command.provider(), model, cipher.open(command.provider(), key.id(), key.sealed()));
    recordTest.execute(ctx, command.provider(), key.id(), outcome);
    return new TranslationProviderTestView(outcome);
  }
}
