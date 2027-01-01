package io.trellis.learningcontent.web.rest;

import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.error.VideoErrorCode;
import io.trellis.learningcontent.api.security.VideoRateLimitPolicies;
import io.trellis.learningcontent.application.video.support.PolicyChangesRequest;
import io.trellis.learningcontent.application.video.usecase.translationprovider.GetTranslationProvidersUseCase;
import io.trellis.learningcontent.application.video.usecase.translationprovider.ListTranslationProviderChangesUseCase;
import io.trellis.learningcontent.application.video.usecase.translationprovider.PreviewTranslationCommand;
import io.trellis.learningcontent.application.video.usecase.translationprovider.PreviewTranslationUseCase;
import io.trellis.learningcontent.application.video.usecase.translationprovider.ReadTranslationProviderKeysUseCase;
import io.trellis.learningcontent.application.video.usecase.translationprovider.ReleaseTranslationCharactersUseCase;
import io.trellis.learningcontent.application.video.usecase.translationprovider.RemoveTranslationKeyUseCase;
import io.trellis.learningcontent.application.video.usecase.translationprovider.ReportTranslationKeyAnsweredUseCase;
import io.trellis.learningcontent.application.video.usecase.translationprovider.ReportTranslationKeyLimitedUseCase;
import io.trellis.learningcontent.application.video.usecase.translationprovider.ReportTranslationKeyRefusedUseCase;
import io.trellis.learningcontent.application.video.usecase.translationprovider.ReportTranslationTokensUseCase;
import io.trellis.learningcontent.application.video.usecase.translationprovider.ReserveTranslationCharactersUseCase;
import io.trellis.learningcontent.application.video.usecase.translationprovider.SaveTranslationKeyCommand;
import io.trellis.learningcontent.application.video.usecase.translationprovider.SaveTranslationKeyUseCase;
import io.trellis.learningcontent.application.video.usecase.translationprovider.SaveTranslationProvidersUseCase;
import io.trellis.learningcontent.application.video.usecase.translationprovider.SettleTranslationCharactersUseCase;
import io.trellis.learningcontent.application.video.usecase.translationprovider.TestTranslationProviderCommand;
import io.trellis.learningcontent.application.video.usecase.translationprovider.TestTranslationProviderUseCase;
import io.trellis.learningcontent.application.video.view.TranslationBookingClosedView;
import io.trellis.learningcontent.application.video.view.TranslationPreviewView;
import io.trellis.learningcontent.application.video.view.TranslationProviderTestView;
import io.trellis.learningcontent.application.video.view.TranslationProvidersView;
import io.trellis.learningcontent.application.video.view.TranslationReservationView;
import io.trellis.learningcontent.application.video.view.WorkerTranslationProviderView;
import io.trellis.learningcontent.web.rest.dto.translationprovider.PreviewTranslationRequest;
import io.trellis.learningcontent.web.rest.dto.translationprovider.ReleaseTranslationCharactersRequest;
import io.trellis.learningcontent.web.rest.dto.translationprovider.ReportTranslationKeyAnsweredRequest;
import io.trellis.learningcontent.web.rest.dto.translationprovider.ReportTranslationKeyLimitedRequest;
import io.trellis.learningcontent.web.rest.dto.translationprovider.ReportTranslationKeyRefusedRequest;
import io.trellis.learningcontent.web.rest.dto.translationprovider.ReportTranslationTokensRequest;
import io.trellis.learningcontent.web.rest.dto.translationprovider.ReserveTranslationCharactersRequest;
import io.trellis.learningcontent.web.rest.dto.translationprovider.SaveTranslationKeyRequest;
import io.trellis.learningcontent.web.rest.dto.translationprovider.SaveTranslationProvidersRequest;
import io.trellis.learningcontent.web.rest.dto.translationprovider.SettleTranslationCharactersRequest;
import io.trellis.learningcontent.web.rest.dto.translationprovider.TestTranslationProviderRequest;
import io.trellis.learningcontent.web.rest.dto.translationprovider.TranslationProviderChangePage;
import io.trellis.learningcontent.web.rest.mapper.TranslationProviderResponseMapper;
import io.trellis.platform.web.rest.VersionETags;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The AI services that translate subtitles. Admin routes manage them; {@code /worker}, {@code
 * /rejected-keys}, {@code /limited-keys}, {@code /answering-keys}, {@code /token-usage} and the
 * {@code /character-*} routes are the translation worker's. The ETag is the version of the whole
 * policy.
 */
@RestController
@RequestMapping("/api/translation-providers")
@RequiredArgsConstructor
class TranslationProviderController {
  private final GetTranslationProvidersUseCase getProviders;
  private final SaveTranslationProvidersUseCase saveProviders;
  private final ListTranslationProviderChangesUseCase listChanges;
  private final SaveTranslationKeyUseCase saveKey;
  private final RemoveTranslationKeyUseCase removeKey;
  private final TestTranslationProviderUseCase testProvider;
  private final ReadTranslationProviderKeysUseCase readKeys;
  private final ReportTranslationKeyRefusedUseCase reportRefused;
  private final ReportTranslationKeyLimitedUseCase reportLimited;
  private final ReportTranslationKeyAnsweredUseCase reportAnswered;
  private final ReportTranslationTokensUseCase reportTokens;
  private final ReserveTranslationCharactersUseCase reserveCharacters;
  private final SettleTranslationCharactersUseCase settleCharacters;
  private final ReleaseTranslationCharactersUseCase releaseCharacters;
  private final PreviewTranslationUseCase previewTranslation;

  @GetMapping
  public ResponseEntity<TranslationProvidersView> getTranslationProviders(
      final RequestContext ctx) {
    return withETag(getProviders.execute(ctx));
  }

  @PutMapping
  @RateLimited(policy = VideoRateLimitPolicies.TRANSLATION_ADMIN)
  public ResponseEntity<TranslationProvidersView> saveTranslationProviders(
      final RequestContext ctx,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch,
      @Valid @RequestBody final SaveTranslationProvidersRequest request) {
    final long expected =
        VersionETags.parse(ifMatch, VideoErrorCode.TRANSLATION_PROVIDER_INVALID_PRECONDITION);
    return withETag(saveProviders.execute(ctx, request.toCommand(expected)));
  }

  @GetMapping("/changes")
  public TranslationProviderChangePage listTranslationProviderChanges(
      final RequestContext ctx,
      @RequestParam(defaultValue = "" + PolicyChangesRequest.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    return TranslationProviderResponseMapper.toTranslationProviderChangePage(
        listChanges.execute(ctx, new PolicyChangesRequest(first, after)));
  }

  @PutMapping("/{provider}/key")
  @RateLimited(policy = VideoRateLimitPolicies.TRANSLATION_ADMIN)
  public TranslationProvidersView saveTranslationKey(
      final RequestContext ctx,
      @PathVariable final TranslationAiProvider provider,
      @Valid @RequestBody final SaveTranslationKeyRequest request) {
    return saveKey.execute(ctx, new SaveTranslationKeyCommand(provider, request.key()));
  }

  @DeleteMapping("/{provider}/key")
  @RateLimited(policy = VideoRateLimitPolicies.TRANSLATION_ADMIN)
  public TranslationProvidersView removeTranslationKey(
      final RequestContext ctx, @PathVariable final TranslationAiProvider provider) {
    return removeKey.execute(ctx, provider);
  }

  /** Its own, tighter limit: every press is a call to a provider. */
  @PostMapping("/{provider}/test")
  @RateLimited(policy = VideoRateLimitPolicies.TRANSLATION_TEST)
  public TranslationProviderTestView testTranslationProvider(
      final RequestContext ctx,
      @PathVariable final TranslationAiProvider provider,
      @Valid @RequestBody final TestTranslationProviderRequest request) {
    return testProvider.execute(ctx, new TestTranslationProviderCommand(provider, request.model()));
  }

  /** Limited like a test: every press is a call to a provider. */
  @PostMapping("/{provider}/preview")
  @RateLimited(policy = VideoRateLimitPolicies.TRANSLATION_TEST)
  public TranslationPreviewView previewTranslation(
      final RequestContext ctx,
      @PathVariable final TranslationAiProvider provider,
      @Valid @RequestBody final PreviewTranslationRequest request) {
    return previewTranslation.execute(
        ctx,
        new PreviewTranslationCommand(
            provider,
            request.model(),
            request.sourceLanguage(),
            request.targetLanguage(),
            request.text()));
  }

  /** The worker's read; no cache may keep a key. */
  @GetMapping("/worker")
  public ResponseEntity<List<WorkerTranslationProviderView>> readTranslationProviderKeys(
      final RequestContext ctx) {
    return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(readKeys.execute(ctx));
  }

  @PutMapping("/rejected-keys")
  public ResponseEntity<Void> reportTranslationKeyRefused(
      final RequestContext ctx,
      @Valid @RequestBody final ReportTranslationKeyRefusedRequest request) {
    reportRefused.execute(ctx, request.provider(), request.revision());
    return ResponseEntity.noContent().build();
  }

  @PutMapping("/limited-keys")
  public ResponseEntity<Void> reportTranslationKeyLimited(
      final RequestContext ctx,
      @Valid @RequestBody final ReportTranslationKeyLimitedRequest request) {
    reportLimited.execute(ctx, request.provider(), request.revision(), request.limit());
    return ResponseEntity.noContent().build();
  }

  @PutMapping("/answering-keys")
  public ResponseEntity<Void> reportTranslationKeyAnswered(
      final RequestContext ctx,
      @Valid @RequestBody final ReportTranslationKeyAnsweredRequest request) {
    reportAnswered.execute(ctx, request.provider(), request.revision());
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/token-usage")
  public ResponseEntity<Void> reportTranslationTokens(
      final RequestContext ctx, @Valid @RequestBody final ReportTranslationTokensRequest request) {
    reportTokens.execute(ctx, request.toCommand());
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/character-reservations")
  public TranslationReservationView reserveTranslationCharacters(
      final RequestContext ctx,
      @Valid @RequestBody final ReserveTranslationCharactersRequest request) {
    return reserveCharacters.execute(ctx, request.key(), request.provider(), request.characters());
  }

  @PostMapping("/character-settlements")
  public TranslationBookingClosedView settleTranslationCharacters(
      final RequestContext ctx,
      @Valid @RequestBody final SettleTranslationCharactersRequest request) {
    return settleCharacters.execute(ctx, request.key(), request.characters());
  }

  @PostMapping("/character-releases")
  public TranslationBookingClosedView releaseTranslationCharacters(
      final RequestContext ctx,
      @Valid @RequestBody final ReleaseTranslationCharactersRequest request) {
    return releaseCharacters.execute(ctx, request.key());
  }

  private static ResponseEntity<TranslationProvidersView> withETag(
      final TranslationProvidersView view) {
    return ResponseEntity.ok().eTag(VersionETags.of(view.version())).body(view);
  }
}
