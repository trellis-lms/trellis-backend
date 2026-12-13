package io.trellis.identity.domain.session;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.regex.Pattern;

/**
 * Client network metadata captured once when a session is opened (ADR 0009). It is investigative
 * provenance, not device identity: shared networks share addresses and the user agent is
 * client-supplied.
 */
public record SessionClientMetadata(InetAddress clientIp, String userAgent) {
  public static final int MAX_USER_AGENT_LENGTH = 512;
  public static final SessionClientMetadata NONE = new SessionClientMetadata(null, null);

  private static final Pattern IPV4_LITERAL =
      Pattern.compile(
          "^(?:(?:25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(?:25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$");
  private static final Pattern IPV6_LITERAL =
      Pattern.compile("^(?=.*:)[0-9A-Fa-f:][0-9A-Fa-f:.]*$");

  public SessionClientMetadata {
    userAgent = truncate(normalize(userAgent));
  }

  /**
   * Builds the metadata from the resolved client address and the raw {@code User-Agent} header. An
   * address that is not an IP literal is stored as unknown rather than failing the sign-in.
   */
  public static SessionClientMetadata of(final String clientAddress, final String userAgent) {
    return new SessionClientMetadata(parseLiteral(normalize(clientAddress)), userAgent);
  }

  /**
   * Accepts only numeric literals. {@code InetAddress.getByName} resolves anything else through
   * DNS, so a value reaches it only once it is known to be a literal: dotted IPv4 by the pattern,
   * and IPv6 because the JDK parses text that starts with a hex digit or colon and contains a colon
   * as a literal, failing instead of looking it up.
   */
  private static InetAddress parseLiteral(final String address) {
    if (address == null
        || !(IPV4_LITERAL.matcher(address).matches() || IPV6_LITERAL.matcher(address).matches())) {
      return null;
    }
    try {
      return InetAddress.getByName(address);
    } catch (final UnknownHostException malformed) {
      return null;
    }
  }

  private static String normalize(final String value) {
    if (value == null) {
      return null;
    }
    final String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private static String truncate(final String value) {
    if (value == null || value.codePointCount(0, value.length()) <= MAX_USER_AGENT_LENGTH) {
      return value;
    }
    return value.substring(0, value.offsetByCodePoints(0, MAX_USER_AGENT_LENGTH));
  }
}
