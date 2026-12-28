package io.trellis.identity.infrastructure.client;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.time.Duration;
import java.util.Locale;
import java.util.ResourceBundle;
import org.springframework.web.util.HtmlUtils;

/** The words of an account mail, as plain text and as the same text in HTML. */
record IdentityMailContent(String subject, String text, String html) {
  private static final String BUNDLE = "identity/mail";

  static IdentityMailContent verification(
      final Locale locale, final URI link, final Duration lifetime) {
    return of(locale, "verify", null, link.toString(), lifetime, true);
  }

  static IdentityMailContent passwordReset(
      final Locale locale, final String displayName, final String code, final Duration lifetime) {
    return of(locale, "reset", displayName, code, lifetime, false);
  }

  private static IdentityMailContent of(
      final Locale locale,
      final String kind,
      final String displayName,
      final String action,
      final Duration lifetime,
      final boolean link) {
    // Without the no-fallback control an unknown language would get the server's own.
    final ResourceBundle words =
        ResourceBundle.getBundle(
            BUNDLE,
            locale,
            ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
    final String greeting =
        displayName == null
            ? words.getString("greeting.anonymous")
            : MessageFormat.format(words.getString("greeting"), displayName);
    final String intro = words.getString(kind + ".intro");
    final String validity =
        MessageFormat.format(words.getString("validity"), String.valueOf(lifetime.toMinutes()));
    final String ignore = words.getString("ignore");

    final String shown =
        link
            ? "<a href=\"" + escape(action) + "\">" + escape(action) + "</a>"
            : "<strong>" + escape(action) + "</strong>";

    return new IdentityMailContent(
        words.getString(kind + ".subject"),
        String.join("\n\n", greeting, intro, action, validity, ignore),
        "<!DOCTYPE html><html lang=\""
            + words.getString("language")
            + "\"><body><p>"
            + String.join("</p><p>", escape(greeting), escape(intro), shown)
            + "</p><p>"
            + String.join("</p><p>", escape(validity), escape(ignore))
            + "</p></body></html>");
  }

  private static String escape(final String value) {
    return HtmlUtils.htmlEscape(value, StandardCharsets.UTF_8.name());
  }
}
