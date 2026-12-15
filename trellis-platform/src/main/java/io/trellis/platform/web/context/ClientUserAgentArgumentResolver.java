package io.trellis.platform.web.context;

import io.trellis.common.http.HttpHeaderNames;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/** Lets a controller declare {@code ClientUserAgent userAgent}; see {@link ClientUserAgent}. */
public final class ClientUserAgentArgumentResolver implements HandlerMethodArgumentResolver {

  @Override
  public boolean supportsParameter(final MethodParameter parameter) {
    return ClientUserAgent.class.equals(parameter.getParameterType());
  }

  @Override
  public Object resolveArgument(
      final MethodParameter parameter,
      final ModelAndViewContainer mavContainer,
      final NativeWebRequest webRequest,
      final WebDataBinderFactory binderFactory) {
    return new ClientUserAgent(webRequest.getHeader(HttpHeaderNames.USER_AGENT));
  }
}
