package io.trellis.platform.web.feature;

import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.error.NotFoundException;
import io.trellis.common.error.PlatformErrorCode;
import io.trellis.platform.aspect.feature.FeatureFlagSource;
import io.trellis.platform.error.PlatformMessages;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.lang.reflect.AnnotatedElement;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/** Enforces {@link FeatureSwitched}. Without a flag source every switch counts as off. */
@RequiredArgsConstructor
public final class FeatureSwitchInterceptor implements HandlerInterceptor {
  private final ObjectProvider<FeatureFlagSource> flags;

  @Override
  public boolean preHandle(
      final HttpServletRequest request, final HttpServletResponse response, final Object handler) {
    if (handler instanceof HandlerMethod method) {
      require(method.getBeanType());
      require(method.getMethod());
    }
    return true;
  }

  private void require(final AnnotatedElement element) {
    final FeatureSwitched switched =
        AnnotatedElementUtils.findMergedAnnotation(element, FeatureSwitched.class);
    if (switched == null) {
      return;
    }
    final FeatureFlagSource source = flags.getIfAvailable();
    for (final String flag : switched.value()) {
      if (source == null || !source.isEnabled(flag)) {
        throw new NotFoundException(
            PlatformErrorCode.FEATURE_DISABLED, PlatformMessages.FEATURE_NOT_AVAILABLE);
      }
    }
  }
}
