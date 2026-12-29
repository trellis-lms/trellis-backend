package io.trellis.identity.infrastructure.client;

import io.trellis.identity.MailServerProperties;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.application.port.MailServerPolicy;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Keeps the mail server setting from reaching into the deployment's own network: only the mail
 * submission ports, and only a public name that resolves to public addresses. A connection goes to
 * an address this class checked, so a name cannot resolve differently between check and use.
 */
@Component
public class GuardedMailServerPolicy implements MailServerPolicy {
  private static final Set<Integer> PORTS = Set.of(465, 587, 2525);
  private static final Pattern PUBLIC_NAME =
      Pattern.compile("(?=.{1,253}$)([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z][a-z0-9-]{1,62}");
  private static final List<String> PRIVATE_SUFFIXES =
      List.of(".localhost", ".local", ".internal", ".lan", ".home.arpa");

  private final MailServerProperties properties;
  private final Resolver resolver;

  @Autowired
  public GuardedMailServerPolicy(final MailServerProperties properties) {
    this(properties, InetAddress::getAllByName);
  }

  GuardedMailServerPolicy(final MailServerProperties properties, final Resolver resolver) {
    this.properties = properties;
    this.resolver = resolver;
  }

  /** Name resolution, replaceable in tests. */
  interface Resolver {
    InetAddress[] resolve(String host) throws UnknownHostException;
  }

  @Override
  public void requireAllowed(final String host, final int port) {
    address(host, port);
  }

  @Override
  public boolean allowsAnonymous() {
    return properties.allowLocalServer();
  }

  /** The address to connect to, IPv4 first; throws when the host or port is not allowed. */
  InetAddress address(final String host, final int port) {
    final boolean local = properties.allowLocalServer();
    if (!local && !PORTS.contains(port)) {
      throw IdentityErrors.mailPortNotAllowed();
    }
    if (!local && !isPublicName(host)) {
      throw IdentityErrors.mailHostNotAllowed();
    }
    final InetAddress[] addresses;
    try {
      addresses = resolver.resolve(host);
    } catch (UnknownHostException unknown) {
      throw IdentityErrors.mailHostUnresolved();
    }
    if (addresses.length == 0) {
      throw IdentityErrors.mailHostUnresolved();
    }
    // One private answer is enough: which one gets used is not the administrator's to choose.
    if (!local && !Arrays.stream(addresses).allMatch(GuardedMailServerPolicy::isPublic)) {
      throw IdentityErrors.mailHostNotAllowed();
    }
    return Arrays.stream(addresses)
        .min(Comparator.comparingInt(found -> found instanceof Inet4Address ? 0 : 1))
        .orElseThrow();
  }

  private static boolean isPublicName(final String host) {
    return PUBLIC_NAME.matcher(host).matches()
        && PRIVATE_SUFFIXES.stream().noneMatch(host::endsWith);
  }

  static boolean isPublic(final InetAddress address) {
    if (address.isAnyLocalAddress()
        || address.isLoopbackAddress()
        || address.isLinkLocalAddress()
        || address.isSiteLocalAddress()
        || address.isMulticastAddress()) {
      return false;
    }
    final byte[] bytes = address.getAddress();
    final int first = bytes[0] & 0xff;
    final int second = bytes[1] & 0xff;
    if (address instanceof Inet6Address) {
      // Only global unicast, and not the ranges that carry an IPv4 address inside.
      final boolean globalUnicast = (first & 0xe0) == 0x20;
      final boolean sixToFour = first == 0x20 && second == 0x02;
      final boolean teredo = first == 0x20 && second == 0x01 && bytes[2] == 0 && bytes[3] == 0;
      return globalUnicast && !sixToFour && !teredo;
    }
    final int third = bytes[2] & 0xff;
    return first != 0
        && first < 224
        // Carrier-grade NAT, also a cloud's metadata range.
        && !(first == 100 && second >= 64 && second < 128)
        && !(first == 192 && second == 0 && third == 0)
        && !(first == 198 && (second == 18 || second == 19));
  }
}
