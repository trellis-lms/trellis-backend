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
import io.trellis.learningcontent.application.video.view.TranslationPreviewView;
import io.trellis.learningcontent.domain.video.value.TranslationProviderSetting;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Translates pasted lines with one provider and its saved key. Nothing is stored for learners. No
 * transaction is open while the provider is talked to; characters that are billed are booked first.
 */
@Service
@RequiredArgsConstructor
public class PreviewTranslationUseCase {
  private final TranslationProviderKeyRepository providerKeys;
  private final TranslationProviderRepository repository;
  private final ProviderKeyCipher cipher;
  private final TranslationProviderGateway gateway;
  private final ValidationPipeline<PreviewTranslationCommand> validationPipeline;
  private final BookTrialCharactersUseCase book;
  private final CloseTrialCharactersUseCase close;

  @SecurityAudited(value = SecurityAction.TRANSLATION_PROVIDER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = TranslationProviderPermissions.MANAGE_KEYS)
  @Observed(name = "video.translation.provider.preview")
  public TranslationPreviewView execute(
      final RequestContext ctx, final PreviewTranslationCommand command) {
    validationPipeline.validate(ctx, command);

    final TranslationAiProvider provider = command.provider();
    final TranslationProviderKeyRecord key =
        providerKeys.all().stream()
            .filter(record -> record.provider() == provider)
            .findFirst()
            .orElseThrow(() -> VideoErrors.translationKeyMissing(provider.name()));
    final String model =
        command.model() != null
            ? command.model()
            : repository.settings().stream()
                .filter(setting -> setting.provider() == provider)
                .map(TranslationProviderSetting::model)
                .findFirst()
                .orElseGet(provider::defaultModel);
    final List<String> lines = command.lines();
    // UTF-16 code units, the larger count: never fewer than Google bills.
    final int characters = lines.stream().mapToInt(String::length).sum();

    final String booking = provider.meteredByCharacter() ? UUID.randomUUID().toString() : null;
    if (booking != null && !book.execute(ctx, booking, provider, characters)) {
      return new TranslationPreviewView(
          TranslationProviderTestOutcome.CAP_REACHED, List.of(), characters, 0);
    }
    final long started = System.nanoTime();
    final TranslationPreviewResult result =
        gateway.translate(
            provider,
            model,
            cipher.open(provider, key.id(), key.sealed()),
            new TranslationPreviewRequest(
                lines, command.sourceLanguage(), command.targetLanguage()));
    final long millis = Duration.ofNanos(System.nanoTime() - started).toMillis();
    if (booking != null) {
      close.execute(ctx, booking, result.sent(), characters);
    }
    return new TranslationPreviewView(result.outcome(), result.lines(), characters, millis);
  }
}
