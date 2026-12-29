package io.trellis.platform.web.path;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The form of a request path that may leave the application: in logs, spans and problem bodies.
 *
 * <p>A path can carry a secret, such as the code of an exam link, so nothing is shown unless the
 * route table vouches for it: a fixed segment of a template, or digits where the template names a
 * record id ({@code {id}} or {@code {somethingId}}). Any other variable shows its name ({@code
 * :code}), and whatever follows a segment no template knows shows as {@code ***}. It needs no
 * handler to have been chosen, so a request refused at the door is covered too, and a new route is
 * masked until it is built this way.
 */
public final class LoggablePath {
  private static final String SEPARATOR = "/";
  private static final String UNKNOWN = "***";
  private static final String VARIABLE_PREFIX = ":";
  private static final Pattern VARIABLE = Pattern.compile("\\{\\*?([^}:]+)(?::.*)?}");
  private static final Pattern DIGITS = Pattern.compile("[0-9]+");
  private static final String RECORD_ID = "id";
  private static final String RECORD_ID_SUFFIX = "Id";

  private final Supplier<Collection<String>> templates;
  private volatile Node root;

  public LoggablePath(final Supplier<Collection<String>> templates) {
    this.templates = templates;
  }

  /** {@code path} as sent, without the query string. */
  public String of(final String path) {
    final String[] segments = path.split(SEPARATOR, -1);
    final StringBuilder shown = new StringBuilder(path.length());
    Node node = root();
    for (int index = 0; index < segments.length; index++) {
      if (index > 0) {
        shown.append(SEPARATOR);
      }
      final String segment = segments[index];
      if (segment.isEmpty()) {
        continue;
      }
      if (node == null) {
        shown.append(UNKNOWN);
        continue;
      }
      final Node fixed = node.fixed.get(segment);
      if (fixed != null) {
        shown.append(segment);
        node = fixed;
      } else if (node.variable != null) {
        shown.append(node.shows(segment) ? segment : VARIABLE_PREFIX + node.variableName);
        node = node.variable;
      } else {
        shown.append(UNKNOWN);
        node = null;
      }
    }
    return shown.toString();
  }

  private Node root() {
    Node built = root;
    if (built == null) {
      built = new Node();
      for (final String template : templates.get()) {
        built.add(template);
      }
      root = built;
    }
    return built;
  }

  /** One segment position of the route table; filled once, then only read. */
  private static final class Node {
    private final Map<String, Node> fixed = new HashMap<>();
    private Node variable;
    private String variableName;
    private boolean recordId = true;

    private void add(final String template) {
      Node node = this;
      for (final String segment : template.split(SEPARATOR)) {
        if (!segment.isEmpty()) {
          node = node.child(segment);
        }
      }
    }

    private Node child(final String segment) {
      if (segment.indexOf('{') < 0 && segment.indexOf('*') < 0) {
        return fixed.computeIfAbsent(segment, ignored -> new Node());
      }
      final Matcher named = VARIABLE.matcher(segment);
      final String name = named.matches() ? named.group(1) : UNKNOWN;
      if (variable == null) {
        variable = new Node();
        variableName = name;
      }
      // Two routes may name one position differently: digits show only if both mean a record id.
      recordId &= name.equals(RECORD_ID) || name.endsWith(RECORD_ID_SUFFIX);
      return variable;
    }

    private boolean shows(final String segment) {
      return recordId && DIGITS.matcher(segment).matches();
    }
  }
}
