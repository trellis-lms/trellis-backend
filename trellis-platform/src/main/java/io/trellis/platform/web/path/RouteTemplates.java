package io.trellis.platform.web.path;

import java.util.Collection;

/**
 * Route templates a module serves outside Spring MVC's request mappings, such as a WebSocket
 * handler, so {@link LoggablePath} can tell their fixed segments and record ids apart from the
 * rest.
 */
@FunctionalInterface
public interface RouteTemplates {
  Collection<String> templates();
}
