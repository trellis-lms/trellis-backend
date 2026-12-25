package io.trellis.assessment.application.livechallenge.support;

import io.trellis.assessment.api.error.AssessmentMessages;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.stereotype.Service;

/**
 * Makes and hashes tickets. A ticket has to be a valid WebSocket subprotocol token, hence URL-safe
 * Base64 without padding.
 */
@Service
public class LiveTickets {
  private static final int RANDOM_BYTES = 32;
  private static final String DIGEST = "SHA-256";

  private final SecureRandom random = new SecureRandom();

  public String next() {
    final byte[] bytes = new byte[RANDOM_BYTES];
    random.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  public String hashOf(final String ticket) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance(DIGEST).digest(ticket.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException unsupported) {
      // Every Java runtime is required to provide SHA-256.
      throw new IllegalStateException(AssessmentMessages.LIVE_TICKET_HASH_UNAVAILABLE, unsupported);
    }
  }
}
