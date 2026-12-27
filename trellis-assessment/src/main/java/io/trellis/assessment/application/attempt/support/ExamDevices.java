package io.trellis.assessment.application.attempt.support;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.domain.attempt.model.AttemptWriter;
import io.trellis.common.context.Actor;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.Algorithms;
import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Who is writing a paper. The browser's device token is a secret of that browser, so only its keyed
 * hash is kept. It is best effort: another profile, a private window or a hand-made client sends
 * another token or none. An address is never used instead, since a school shares one.
 */
@Component
public class ExamDevices {
  private static final int MIN_PEPPER = 32;

  /** Base64url of at least 128 random bits. */
  private static final Pattern TOKEN = Pattern.compile("[A-Za-z0-9_-]{22,128}");

  @Value("${trellis.assessment.exam-device.pepper}")
  private String pepper;

  @PostConstruct
  void requirePepper() {
    if (pepper.length() < MIN_PEPPER) {
      throw new IllegalStateException(
          AssessmentMessages.DEVICE_PEPPER_TOO_SHORT.formatted(MIN_PEPPER));
    }
  }

  /** A token that is missing or malformed leaves the browser unknown. */
  public AttemptWriter writerOf(final RequestContext ctx, final String deviceToken) {
    final Long sessionId =
        ctx.actor() instanceof Actor.UserActor user ? user.findLoginSessionId().orElse(null) : null;
    return new AttemptWriter(
        sessionId,
        deviceToken != null && TOKEN.matcher(deviceToken).matches() ? hash(deviceToken) : null);
  }

  private String hash(final String token) {
    try {
      final Mac mac = Mac.getInstance(Algorithms.HMAC_SHA_256);
      mac.init(new SecretKeySpec(pepper.getBytes(StandardCharsets.UTF_8), Algorithms.HMAC_SHA_256));
      return HexFormat.of().formatHex(mac.doFinal(token.getBytes(StandardCharsets.UTF_8)));
    } catch (GeneralSecurityException error) {
      throw new IllegalStateException(error);
    }
  }
}
