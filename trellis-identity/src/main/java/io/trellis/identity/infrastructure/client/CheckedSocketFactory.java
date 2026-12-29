package io.trellis.identity.infrastructure.client;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketAddress;
import javax.net.SocketFactory;

/**
 * Sockets that connect to the address the policy approved for the host name, while TLS still checks
 * the certificate against that name. JavaMail creates the socket first and connects it after.
 */
final class CheckedSocketFactory extends SocketFactory {
  private final GuardedMailServerPolicy policy;

  CheckedSocketFactory(final GuardedMailServerPolicy policy) {
    this.policy = policy;
  }

  @Override
  public Socket createSocket() {
    return new Socket() {
      @Override
      public void connect(final SocketAddress endpoint) throws IOException {
        connect(endpoint, 0);
      }

      @Override
      public void connect(final SocketAddress endpoint, final int timeout) throws IOException {
        final InetSocketAddress target = (InetSocketAddress) endpoint;
        final InetAddress approved = policy.address(target.getHostString(), target.getPort());
        super.connect(new InetSocketAddress(approved, target.getPort()), timeout);
      }
    };
  }

  @Override
  public Socket createSocket(final String host, final int port) {
    throw new UnsupportedOperationException();
  }

  @Override
  public Socket createSocket(
      final String host, final int port, final InetAddress local, final int localPort) {
    throw new UnsupportedOperationException();
  }

  @Override
  public Socket createSocket(final InetAddress host, final int port) {
    throw new UnsupportedOperationException();
  }

  @Override
  public Socket createSocket(
      final InetAddress host, final int port, final InetAddress local, final int localPort) {
    throw new UnsupportedOperationException();
  }
}
