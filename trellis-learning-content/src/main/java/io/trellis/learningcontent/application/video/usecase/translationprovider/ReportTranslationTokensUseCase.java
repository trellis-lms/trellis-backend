package io.trellis.learningcontent.application.video.usecase.translationprovider;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.security.TranslationProviderPermissions;
import io.trellis.learningcontent.application.video.port.TranslationUsageRepository;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import java.time.LocalDate;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Adds the tokens a provider said a job took to the day's count. */
@Service
@RequiredArgsConstructor
public class ReportTranslationTokensUseCase {
  private static final long MAX_TOKENS_PER_REPORT = 100_000_000L;
  private static final String FIELD_TOKENS = "tokens";

  private final TranslationUsageRepository usage;

  @SecurityAudited(value = SecurityAction.TRANSLATION_PROVIDER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = TranslationProviderPermissions.READ_KEYS)
  @Transactional
  @Observed(name = "video.translation.provider.tokens")
  public void execute(final RequestContext ctx, final ReportTranslationTokensCommand command) {
    final Violations violations = new Violations();
    violations.check(
        countable(command.inputTokens()) && countable(command.outputTokens()),
        FIELD_TOKENS,
        VideoValidationCodes.OUT_OF_RANGE,
        "token counts must be between 0 and 100000000");
    violations.throwIfAny();

    usage.addTokens(
        command.provider(),
        LocalDate.ofInstant(ctx.requestTime(), ZoneOffset.UTC),
        command.inputTokens(),
        command.outputTokens());
  }

  private static boolean countable(final long tokens) {
    return tokens >= 0 && tokens <= MAX_TOKENS_PER_REPORT;
  }
}
