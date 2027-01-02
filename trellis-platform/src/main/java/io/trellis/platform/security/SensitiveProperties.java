package io.trellis.platform.security;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Classification of every {@code trellis.*} configuration property as sensitive (redacted in {@code
 * /actuator/env} and {@code /actuator/configprops}) or not. A guardrail test fails when a property
 * is in neither list or in both, so adding a property forces a conscious decision (after DataHub's
 * {@code PropertiesCollectorConfigurationTest}). Never disable that test.
 *
 * <p>Patterns: {@code *} matches one key segment, {@code **} any remaining segments; list indexes
 * ({@code [0]}) are ignored when matching.
 */
public final class SensitiveProperties {

  /** Secrets, credentials, connection strings that may embed credentials. */
  public static final List<String> SENSITIVE =
      List.of(
          "trellis.security.internal-key",
          "trellis.pagination.cursor-secret",
          "trellis.rate-limit.redis.uri",
          "trellis.rate-limit.key-secret",
          "trellis.identity.mail.encryption-key",
          "trellis.identity.google.client-secret",
          // Names the administrators' recovery accounts, which an attacker would target first.
          "trellis.identity.break-glass-emails",
          "trellis.storage.s3.secret-key",
          "trellis.assessment.answer-key.keys",
          "trellis.assessment.exam-device.pepper",
          "trellis.video.caption-sources.encryption-keys");

  /** Safe to show to an operator. */
  public static final List<String> NON_SENSITIVE =
      List.of(
          "trellis.app.**",
          "trellis.assessment.answer-key.active-id",
          "trellis.assessment.attempts.**",
          "trellis.assessment.guests.**",
          "trellis.assessment.live-challenge.**",
          "trellis.assessment.rounds.**",
          "trellis.audit.retention",
          "trellis.audit.export.max-rows",
          "trellis.maintenance.cache-ttl",
          "trellis.seo.cache-ttl",
          "trellis.notification-inbox.**",
          "trellis.web.**",
          "trellis.observability.**",
          "trellis.persistence.**",
          "trellis.security.external-jwt.enabled",
          "trellis.security.issuer-uri",
          "trellis.security.jwk-set-uri",
          "trellis.security.audiences",
          "trellis.security.roles-claim",
          "trellis.security.permissions-claim",
          "trellis.security.service-claim",
          "trellis.security.grants.**",
          "trellis.security.public-paths",
          "trellis.security.cors.**",
          "trellis.security.headers.**",
          "trellis.identity.access-token-ttl",
          "trellis.identity.refresh-token-ttl",
          "trellis.identity.verify-email-token-ttl",
          "trellis.identity.reset-password-code-ttl",
          "trellis.identity.bcrypt-strength",
          "trellis.identity.password-hash.max-concurrent",
          "trellis.identity.password-hash.wait-timeout",
          "trellis.identity.default-roles",
          "trellis.identity.verify-email-uri",
          "trellis.identity.web-uri",
          "trellis.identity.google.issuer-uri",
          "trellis.identity.google.authorization-uri",
          "trellis.identity.google.token-uri",
          "trellis.identity.google.jwk-set-uri",
          "trellis.identity.google.client-id",
          "trellis.identity.google.redirect-uris",
          "trellis.identity.google.connect-timeout",
          "trellis.identity.google.read-timeout",
          "trellis.identity.single-session.enabled",
          "trellis.identity.single-session.refresh-grace",
          "trellis.identity.session-purge.worker-enabled",
          "trellis.identity.session-purge.interval",
          "trellis.identity.session-purge.batch-size",
          "trellis.preview.ttl",
          "trellis.preview.max-active-per-user",
          "trellis.preview.purge.worker-enabled",
          "trellis.preview.purge.interval",
          "trellis.preview.purge.batch-size",
          "trellis.preview.purge.retention",
          "trellis.identity.mail.key-version",
          "trellis.identity.mail.allow-local-server",
          "trellis.identity.mail.allow-plaintext",
          "trellis.identity.mail.development-host",
          "trellis.identity.mail.development-port",
          "trellis.identity.mail.development-from",
          "trellis.identity.mail.lease",
          "trellis.identity.mail.retry-delay",
          "trellis.identity.mail.max-attempts",
          "trellis.identity.mail.worker-enabled",
          "trellis.identity.mail.poll-interval",
          "trellis.idempotency.**",
          "trellis.lock.**",
          "trellis.rate-limit.store",
          "trellis.rate-limit.cache-size",
          "trellis.rate-limit.namespace",
          "trellis.rate-limit.revision",
          "trellis.rate-limit.policies.**",
          "trellis.rate-limit.http.**",
          "trellis.events.**",
          "trellis.features.**",
          "trellis.video.assignments.**",
          "trellis.video.caption-sources.active-key-id",
          "trellis.video.caption-sources.available",
          "trellis.video.caption-sources.purge.**",
          "trellis.video.public-sorting.**",
          "trellis.video.readings.**",
          "trellis.video.transcript.**",
          "trellis.video.translation-providers.test-url",
          "trellis.dictionary.**",
          "trellis.setup.**",
          "trellis.storage.s3.endpoint",
          "trellis.storage.s3.region",
          "trellis.storage.s3.bucket",
          "trellis.storage.s3.access-key",
          "trellis.storage.s3.public-endpoint",
          "trellis.storage.s3.cors-origins",
          "trellis.storage.s3.connect-timeout",
          "trellis.storage.s3.request-timeout",
          "trellis.media.**");

  private static final Pattern LIST_INDEX = Pattern.compile("\\[\\d+]");

  private SensitiveProperties() {}

  public enum Classification {
    SENSITIVE,
    NON_SENSITIVE,
    UNCLASSIFIED,
    AMBIGUOUS
  }

  public static Classification classify(String key) {
    String normalized = LIST_INDEX.matcher(key).replaceAll("");
    boolean sensitive = SENSITIVE.stream().anyMatch(p -> matches(p, normalized));
    boolean safe = NON_SENSITIVE.stream().anyMatch(p -> matches(p, normalized));
    if (sensitive && safe) {
      return Classification.AMBIGUOUS;
    }
    if (sensitive) {
      return Classification.SENSITIVE;
    }
    return safe ? Classification.NON_SENSITIVE : Classification.UNCLASSIFIED;
  }

  public static boolean isSensitive(String key) {
    Classification c = classify(key);
    // Unknown and ambiguous keys are redacted too: fail closed if the guardrail test was skipped.
    return c != Classification.NON_SENSITIVE;
  }

  static boolean matches(String pattern, String key) {
    if (pattern.endsWith(".**") && key.equals(pattern.substring(0, pattern.length() - 3))) {
      return true; // "a.b.**" also covers the map/list property "a.b" itself
    }
    StringBuilder regex = new StringBuilder("^");
    for (int i = 0; i < pattern.length(); i++) {
      char c = pattern.charAt(i);
      if (c == '*' && i + 1 < pattern.length() && pattern.charAt(i + 1) == '*') {
        regex.append(".*");
        i++;
      } else if (c == '*') {
        regex.append("[^.]*");
      } else {
        regex.append(Pattern.quote(String.valueOf(c)));
      }
    }
    return key.matches(regex.append('$').toString());
  }
}
