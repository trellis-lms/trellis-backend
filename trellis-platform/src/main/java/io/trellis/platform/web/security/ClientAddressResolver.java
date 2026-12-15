package io.trellis.platform.web.security;

import io.trellis.platform.web.error.WebMessages;
import jakarta.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.springframework.security.web.util.matcher.IpAddressMatcher;

public final class ClientAddressResolver {
  /** Request attribute holding the resolved address once a quota filter has computed it. */
  public static final String ATTRIBUTE = ClientAddressResolver.class.getName() + ".ADDRESS";

  private static final String FORWARDED_FOR = "X-Forwarded-For";
  private final List<IpAddressMatcher> trusted;

  public ClientAddressResolver(String proxies) {
    trusted =
        Arrays.stream(proxies.split(","))
            .map(String::trim)
            .filter(value -> !value.isEmpty())
            .map(IpAddressMatcher::new)
            .toList();
  }

  public String resolve(HttpServletRequest request) {
    String address = canonical(request.getRemoteAddr());
    // A proxy may append its entry as a second header line; reading only the first would let the
    // client's own line decide the address.
    String header = String.join(",", Collections.list(request.getHeaders(FORWARDED_FOR)));
    if (header.isEmpty() || !isTrusted(address)) return address;
    String[] chain = header.split(",", -1);
    for (int i = chain.length - 1; i >= 0 && isTrusted(address); i--)
      address = canonical(chain[i].trim());
    return address;
  }

  private boolean isTrusted(String address) {
    return trusted.stream().anyMatch(proxy -> proxy.matches(address));
  }

  private String canonical(String address) {
    if (address == null
        || !(address.contains(":")
            ? address.matches("[0-9a-fA-F:.]+")
            : address.matches("[0-9]+(\\.[0-9]+){3}")))
      throw new IllegalArgumentException(WebMessages.CLIENT_ADDRESS_INVALID);
    try {
      return InetAddress.getByName(address).getHostAddress();
    } catch (UnknownHostException error) {
      throw new IllegalArgumentException(WebMessages.CLIENT_ADDRESS_INVALID, error);
    }
  }
}
