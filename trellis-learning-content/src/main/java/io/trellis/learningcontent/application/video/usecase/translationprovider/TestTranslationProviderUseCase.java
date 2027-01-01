package io.trellis.learningcontent.application.video.usecase.translationprovider;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationProviderTestOutcome;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.security.TranslationProviderPermissions;
import io.trellis.learningcontent.application.video.port.ProviderKeyCipher;
import io.trellis.learningcontent.application.video.port.TranslationPreviewRequest;
import io.trellis.learningcontent.application.video.port.TranslationPreviewResult;
import io.trellis.learningcontent.application.video.port.TranslationProviderGateway;
import io.trellis.learningcontent.application.video.port.TranslationProviderKeyRecord;
import io.trellis.learningcontent.application.video.port.TranslationProviderKeyRepository;
import io.trellis.learningcontent.application.video.port.TranslationProviderRepository;
import io.trellis.learningcontent.application.video.view.TranslationProviderTestView;
import io.trellis.learningcontent.domain.video.value.TranslationProviderSetting;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * One tiny call with the saved key. No transaction is open while the provider is talked to, and
 * only the outcome leaves: never the key or the provider's own words.
 */
@Service
@RequiredArgsConstructor
public class TestTranslationProviderUseCase {
  private static final String TEST_TEXT = "OK";
  private static final String TEST_SOURCE = "en";
  private static final String TEST_TARGET = "vi";
  private final TranslationProviderKeyRepository providerKeys;
  private final TranslationProviderRepository repository;
  private final ProviderKeyCipher cipher;
  private final TranslationProviderGateway gateway;
  private final ValidationPipeline<TestTranslationProviderCommand> validationPipeline;
  private final RecordTranslationProviderTestUseCase recordTest;
  private final BookTrialCharactersUseCase book;
  private final CloseTrialCharactersUseCase close;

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

    final String secret = cipher.open(command.provider(), key.id(), key.sealed());
    final TranslationProviderTestOutcome outcome =
        command.provider().meteredByCharacter()
            ? testByTranslating(ctx, command.provider(), model, secret)
            : gateway.test(command.provider(), model, secret);
    recordTest.execute(ctx, command.provider(), key.id(), outcome);
    return new TranslationProviderTestView(outcome);
  }

  // A provider billed by the character is tested with a translation of two of them, counted like
  // any.
  private TranslationProviderTestOutcome testByTranslating(
      final RequestContext ctx,
      final TranslationAiProvider provider,
      final String model,
      final String secret) {
    final String booking = UUID.randomUUID().toString();
    if (!book.execute(ctx, booking, provider, TEST_TEXT.length())) {
      return TranslationProviderTestOutcome.CAP_REACHED;
    }
    final TranslationPreviewResult result =
        gateway.translate(
            provider,
            model,
            secret,
            new TranslationPreviewRequest(List.of(TEST_TEXT), TEST_SOURCE, TEST_TARGET));
    close.execute(ctx, booking, result.sent(), TEST_TEXT.length());
    return result.outcome();
  }
}
