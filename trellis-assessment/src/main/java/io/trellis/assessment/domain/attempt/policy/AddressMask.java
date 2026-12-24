package io.trellis.assessment.domain.attempt.policy;

import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * What a teacher sees of a student's network address: the network, never the device. An IPv4
 * address loses its last part, an IPv6 address the half that names the device.
 */
public final class AddressMask {
  private static final String HIDDEN = "*";
  private static final int IPV6_NETWORK_GROUPS = 4;

  private AddressMask() {}

  /**
   * @param address an address literal, or null
   * @return null for none and for text that is no address
   */
  public static String mask(final String address) {
    if (address == null) {
      return null;
    }
    if (address.indexOf(':') < 0) {
      final int last = address.lastIndexOf('.');
      return last < 0 ? null : address.substring(0, last + 1) + HIDDEN;
    }
    try {
      // A text with a colon is read as a literal, so no name is ever looked up.
      final byte[] bytes = InetAddress.getByName(address).getAddress();
      final StringBuilder network = new StringBuilder();
      for (int group = 0; group < IPV6_NETWORK_GROUPS; group++) {
        final int value = (bytes[group * 2] & 0xff) << 8 | bytes[group * 2 + 1] & 0xff;
        network.append(Integer.toHexString(value)).append(':');
      }
      return network.append(HIDDEN).toString();
    } catch (UnknownHostException notAnAddress) {
      return null;
    }
  }
}
