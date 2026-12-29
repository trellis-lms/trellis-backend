package io.trellis.identity.infrastructure.client;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.trellis.common.error.TrellisException;
import io.trellis.identity.MailServerProperties;
import io.trellis.identity.api.error.IdentityErrorCode;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class GuardedMailServerPolicyTest {
  private static final MailServerProperties PRODUCTION =
      new MailServerProperties(false, false, "", 1025, "no-reply@example.test");

  @ParameterizedTest
  @ValueSource(
      strings = {
        "127.0.0.1",
        "10.0.0.5",
        "172.16.1.1",
        "192.168.1.1",
        "169.254.169.254",
        "100.100.100.200",
        "0.0.0.0",
        "224.0.0.1",
        "255.255.255.255",
        "::1",
        "fe80::1",
        "fd00:ec2::254",
        "64:ff9b::a9fe:a9fe",
        "2002:7f00:1::1",
        "::ffff:127.0.0.1"
      })
  void aNameResolvingIntoTheDeploymentIsRefused(final String address) {
    // Given one public answer beside the private one
    final GuardedMailServerPolicy policy = resolving("93.184.216.34", address);

    // When
    final TrellisException refused =
        assertThrows(TrellisException.class, () -> policy.requireAllowed("smtp.example.com", 587));

    // Then
    assertEquals(IdentityErrorCode.MAIL_HOST_NOT_ALLOWED, refused.errorCode());
  }

  @ParameterizedTest
  @CsvSource({
    "localhost,587,MAIL_HOST_NOT_ALLOWED",
    "127.0.0.1,587,MAIL_HOST_NOT_ALLOWED",
    "mailpit,587,MAIL_HOST_NOT_ALLOWED",
    "metadata.google.internal,587,MAIL_HOST_NOT_ALLOWED",
    "printer.local,587,MAIL_HOST_NOT_ALLOWED",
    "smtp.example.com,25,MAIL_PORT_NOT_ALLOWED",
    "smtp.example.com,6379,MAIL_PORT_NOT_ALLOWED"
  })
  void onlyAPublicNameOnAMailPortIsAccepted(
      final String host, final int port, final IdentityErrorCode code) {
    // Given
    final GuardedMailServerPolicy policy = resolving("93.184.216.34");

    // When
    final TrellisException refused =
        assertThrows(TrellisException.class, () -> policy.requireAllowed(host, port));

    // Then
    assertEquals(code, refused.errorCode());
  }

  @Test
  void aPublicProviderIsAcceptedOnEachMailPort() {
    // Given
    final GuardedMailServerPolicy policy =
        resolving("2606:2800:220:1:248:1893:25c8:1946", "93.184.216.34");

    // When & Then
    for (final int port : new int[] {465, 587, 2525}) {
      assertDoesNotThrow(() -> policy.requireAllowed("smtp.example.com", port));
    }
    assertEquals("93.184.216.34", policy.address("smtp.example.com", 587).getHostAddress());
  }

  private static GuardedMailServerPolicy resolving(final String... addresses) {
    return new GuardedMailServerPolicy(
        PRODUCTION,
        host ->
            Arrays.stream(addresses)
                .map(GuardedMailServerPolicyTest::parsed)
                .toArray(InetAddress[]::new));
  }

  private static InetAddress parsed(final String literal) {
    try {
      return InetAddress.getByName(literal);
    } catch (UnknownHostException invalid) {
      throw new IllegalArgumentException(invalid);
    }
  }
}
