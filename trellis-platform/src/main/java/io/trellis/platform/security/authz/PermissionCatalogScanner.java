package io.trellis.platform.security.authz;

import io.trellis.common.security.Permission;
import io.trellis.common.security.PermissionCatalog;
import io.trellis.common.security.PermissionRegistry;
import io.trellis.platform.error.PlatformMessages;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.util.ClassUtils;

/**
 * Builds {@link PermissionRegistry} from every {@link PermissionCatalog} class under the given
 * packages.
 */
public final class PermissionCatalogScanner {
  // Matches the width of permission.module.
  private static final int MAX_MODULE_LENGTH = 60;
  private static final Pattern MODULE_FORMAT = Pattern.compile("^[a-z][a-z0-9]*(-[a-z0-9]+)*$");

  private PermissionCatalogScanner() {}

  public static PermissionRegistry scan(
      final List<String> basePackages, final ClassLoader classLoader) {
    final ClassPathScanningCandidateComponentProvider scanner =
        new ClassPathScanningCandidateComponentProvider(false);
    scanner.addIncludeFilter(new AnnotationTypeFilter(PermissionCatalog.class));

    final Set<Class<?>> visitedCatalogs = new HashSet<>();
    final Map<Permission, String> modules = new HashMap<>();
    final Map<Permission, String> declaringCatalogs = new HashMap<>();
    for (final String basePackage : basePackages) {
      for (final BeanDefinition candidate : scanner.findCandidateComponents(basePackage)) {
        final Class<?> catalog =
            ClassUtils.resolveClassName(candidate.getBeanClassName(), classLoader);
        if (!visitedCatalogs.add(catalog)) {
          continue;
        }
        final String module = moduleOf(catalog);
        for (final Permission permission : constantsOf(catalog)) {
          final String existingCatalog =
              declaringCatalogs.putIfAbsent(permission, catalog.getName());
          if (existingCatalog != null) {
            throw new IllegalStateException(
                PlatformMessages.PERMISSION_DUPLICATE_DECLARATION.formatted(
                    permission.value(), existingCatalog, catalog.getName()));
          }
          modules.put(permission, module);
        }
      }
    }

    final Map<Permission, String> frozen = Map.copyOf(modules);
    return () -> frozen;
  }

  private static String moduleOf(final Class<?> catalog) {
    // The scanner only yields classes carrying the annotation, and module() has no default.
    final String module = catalog.getAnnotation(PermissionCatalog.class).module();
    if (module.length() > MAX_MODULE_LENGTH || !MODULE_FORMAT.matcher(module).matches()) {
      throw new IllegalStateException(
          PlatformMessages.PERMISSION_CATALOG_MODULE_INVALID.formatted(module, catalog.getName()));
    }
    return module;
  }

  private static Set<Permission> constantsOf(final Class<?> catalog) {
    final Set<Permission> found = new HashSet<>();
    for (final Field field : catalog.getDeclaredFields()) {
      final int mod = field.getModifiers();
      if (Modifier.isPublic(mod)
          && Modifier.isStatic(mod)
          && Modifier.isFinal(mod)
          && field.getType() == String.class) {
        try {
          final Permission permission = Permission.of((String) field.get(null));
          if (!found.add(permission)) {
            throw new IllegalStateException(
                PlatformMessages.PERMISSION_DUPLICATE_IN_CATALOG.formatted(
                    permission.value(), catalog.getName()));
          }
        } catch (IllegalAccessException e) {
          throw new IllegalStateException(
              PlatformMessages.PERMISSION_CONSTANT_UNREADABLE.formatted(field), e);
        }
      }
    }
    return found;
  }
}
