package io.trellis.platform.aspect.feature;

import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.platform.error.PlatformMessages;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Method;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.util.ClassUtils;
import org.springframework.util.ReflectionUtils;

/**
 * Fails startup when a {@link RequiresFeature} or {@link FeatureSwitched} names an undeclared flag,
 * or a fallback is missing.
 */
@RequiredArgsConstructor
public final class FeatureFlagUsageVerifier implements SmartInitializingSingleton {
  private final ListableBeanFactory beans;
  private final FeatureFlagSource flags;

  @Override
  public void afterSingletonsInstantiated() {
    for (String name : beans.getBeanDefinitionNames()) {
      Class<?> type = beans.getType(name, false);
      if (type != null) {
        Class<?> userClass = ClassUtils.getUserClass(type);
        verifySwitch(userClass);
        ReflectionUtils.doWithMethods(
            userClass,
            this::verifySwitch,
            method -> AnnotatedElementUtils.hasAnnotation(method, FeatureSwitched.class));
        ReflectionUtils.doWithMethods(
            userClass,
            method -> verify(userClass, method),
            method -> AnnotatedElementUtils.hasAnnotation(method, RequiresFeature.class));
      }
    }
  }

  private void verifySwitch(final AnnotatedElement element) {
    final FeatureSwitched switched =
        AnnotatedElementUtils.findMergedAnnotation(element, FeatureSwitched.class);
    if (switched == null) {
      return;
    }
    for (final String flag : switched.value()) {
      if (!flags.flagNames().contains(flag)) {
        throw new IllegalStateException(
            PlatformMessages.FEATURE_SWITCHED_UNDECLARED_FLAG.formatted(element, flag));
      }
    }
  }

  private void verify(Class<?> type, Method method) {
    RequiresFeature toggle =
        AnnotatedElementUtils.findMergedAnnotation(method, RequiresFeature.class);
    if (!flags.flagNames().contains(toggle.flag())) {
      throw new IllegalStateException(
          PlatformMessages.REQUIRES_FEATURE_UNDECLARED_FLAG.formatted(method, toggle.flag()));
    }
    if (!toggle.fallback().isEmpty()
        && ReflectionUtils.findMethod(type, toggle.fallback(), method.getParameterTypes())
            == null) {
      throw new IllegalStateException(
          PlatformMessages.REQUIRES_FEATURE_FALLBACK_MISSING.formatted(toggle.fallback(), method));
    }
  }
}
