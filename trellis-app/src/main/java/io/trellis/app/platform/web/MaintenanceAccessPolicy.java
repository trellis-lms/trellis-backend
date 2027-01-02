package io.trellis.app.platform.web;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * Which requests the maintenance gate lets through for everyone: probes, sign-in (an administrator
 * must be able to authenticate to turn the mode off), the status the maintenance page reads, the
 * SEO tags every page renders, and the data the sign-in screen needs.
 */
final class MaintenanceAccessPolicy {
  private static final String GET = "GET";
  private static final String PATH_SEPARATOR = "/";
  private static final List<String> OPEN_ROOTS =
      List.of("/actuator", "/api/auth", "/api/me", "/api/app-config");

  private static final List<String> OPEN_READS =
      List.of(MaintenanceController.PATH, SeoController.PATH);

  private MaintenanceAccessPolicy() {}

  static boolean isOpen(final HttpServletRequest request) {
    final String path = request.getRequestURI().substring(request.getContextPath().length());
    if (GET.equals(request.getMethod()) && OPEN_READS.contains(path)) {
      return true;
    }
    return OPEN_ROOTS.stream().anyMatch(root -> isUnder(path, root));
  }

  private static boolean isUnder(final String path, final String root) {
    return path.equals(root) || path.startsWith(root + PATH_SEPARATOR);
  }
}
