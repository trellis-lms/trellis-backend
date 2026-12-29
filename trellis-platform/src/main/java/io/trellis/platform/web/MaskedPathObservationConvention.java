package io.trellis.platform.web;

import io.micrometer.common.KeyValue;
import io.trellis.platform.web.path.LoggablePath;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.server.observation.DefaultServerRequestObservationConvention;
import org.springframework.http.server.observation.ServerRequestObservationContext;

/** Spring's server span, with {@code http.url} as {@link LoggablePath} shows it. */
@RequiredArgsConstructor
final class MaskedPathObservationConvention extends DefaultServerRequestObservationConvention {
  private final LoggablePath paths;

  @Override
  protected KeyValue httpUrl(final ServerRequestObservationContext context) {
    final KeyValue url = super.httpUrl(context);
    final HttpServletRequest request = context.getCarrier();
    return request == null ? url : KeyValue.of(url.getKey(), paths.of(request.getRequestURI()));
  }
}
