package io.trellis.identity.infrastructure.client;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.stream.Collectors;
import org.springframework.web.util.HtmlUtils;

/** The words of an account mail, as plain text and as the same text in HTML. */
record IdentityMailContent(String subject, String text, String html) {
  private static final String BUNDLE = "identity/mail";

  // Inline, because mail clients drop style sheets; an address has no spaces to wrap at on a phone.
  private static final String BODY_STYLE =
      "margin:0;padding:16px;font-family:-apple-system,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;"
          + "font-size:16px;line-height:1.5;color:#1a1a1a;overflow-wrap:break-word;"
          + "word-wrap:break-word";
  private static final String BUTTON_STYLE =
      "display:inline-block;padding:12px 20px;border-radius:8px;background:#1d4ed8;color:#ffffff;"
          + "font-weight:600;text-decoration:none";
  private static final String ADDRESS_STYLE =
      "font-size:14px;color:#555555;overflow-wrap:anywhere;word-break:break-all";

  static IdentityMailContent verification(
      final Locale locale, final URI link, final Duration lifetime) {
    final ResourceBundle words = words(locale);
    return compose(
        words,
        "verify.subject",
        List.of(
            Paragraph.words(words.getString("greeting.anonymous")),
            Paragraph.words(words.getString("verify.intro")),
            Paragraph.link(words.getString("verify.button"), link),
            validity(words, lifetime),
            Paragraph.words(words.getString("verify.ignore"))));
  }

  static IdentityMailContent newEmail(
      final Locale locale, final URI link, final Duration lifetime) {
    final ResourceBundle words = words(locale);
    return compose(
        words,
        "new-email.subject",
        List.of(
            Paragraph.words(words.getString("greeting.anonymous")),
            Paragraph.words(words.getString("new-email.intro")),
            Paragraph.link(words.getString("verify.button"), link),
            validity(words, "new-email.validity", lifetime),
            Paragraph.words(words.getString("ignore"))));
  }

  static IdentityMailContent passwordReset(
      final Locale locale, final String displayName, final String code, final Duration lifetime) {
    final ResourceBundle words = words(locale);
    return compose(
        words,
        "reset.subject",
        List.of(
            greeting(words, displayName),
            Paragraph.words(words.getString("reset.intro")),
            Paragraph.code(code),
            validity(words, lifetime),
            Paragraph.words(words.getString("ignore"))));
  }

  /**
   * The code goes in the text only: a secret in a link ends up in the logs of whoever serves it.
   */
  static IdentityMailContent finishSignUp(
      final Locale locale, final String code, final URI resetPage, final Duration lifetime) {
    final ResourceBundle words = words(locale);
    return compose(
        words,
        "finish.subject",
        List.of(
            Paragraph.words(words.getString("greeting.anonymous")),
            Paragraph.words(words.getString("finish.intro")),
            Paragraph.code(code),
            Paragraph.words(words.getString("finish.page")),
            Paragraph.link(words.getString("finish.button"), resetPage),
            validity(words, lifetime),
            Paragraph.words(words.getString("ignore"))));
  }

  static IdentityMailContent test(final Locale locale) {
    final ResourceBundle words = words(locale);
    return compose(
        words,
        "test.subject",
        List.of(
            Paragraph.words(words.getString("greeting.anonymous")),
            Paragraph.words(words.getString("test.intro"))));
  }

  static IdentityMailContent accountExists(
      final Locale locale,
      final String displayName,
      final boolean googleOnly,
      final URI signInPage) {
    final ResourceBundle words = words(locale);
    return compose(
        words,
        "exists.subject",
        List.of(
            greeting(words, displayName),
            Paragraph.words(
                words.getString(googleOnly ? "exists.intro.google" : "exists.intro.password")),
            Paragraph.link(words.getString("exists.button"), signInPage),
            Paragraph.words(words.getString("ignore"))));
  }

  static IdentityMailContent passwordSet(
      final Locale locale, final String displayName, final URI signInPage) {
    final ResourceBundle words = words(locale);
    return compose(
        words,
        "password-set.subject",
        List.of(
            greeting(words, displayName),
            Paragraph.words(words.getString("password-set.intro")),
            Paragraph.link(words.getString("password-set.button"), signInPage),
            Paragraph.words(words.getString("password-set.unexpected"))));
  }

  private static ResourceBundle words(final Locale locale) {
    // Without the no-fallback control an unknown language would get the server's own.
    return ResourceBundle.getBundle(
        BUNDLE,
        locale,
        ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
  }

  private static Paragraph greeting(final ResourceBundle words, final String displayName) {
    return Paragraph.words(
        displayName == null
            ? words.getString("greeting.anonymous")
            : MessageFormat.format(words.getString("greeting"), displayName));
  }

  private static Paragraph validity(final ResourceBundle words, final Duration lifetime) {
    return validity(words, "validity", lifetime);
  }

  private static Paragraph validity(
      final ResourceBundle words, final String key, final Duration lifetime) {
    return Paragraph.words(
        MessageFormat.format(words.getString(key), String.valueOf(lifetime.toMinutes())));
  }

  private static IdentityMailContent compose(
      final ResourceBundle words, final String subjectKey, final List<Paragraph> paragraphs) {
    return new IdentityMailContent(
        words.getString(subjectKey),
        paragraphs.stream().map(Paragraph::text).collect(Collectors.joining("\n\n")),
        "<!DOCTYPE html><html lang=\""
            + words.getString("language")
            + "\"><head><meta charset=\"utf-8\">"
            + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"></head>"
            + "<body style=\""
            + BODY_STYLE
            + "\"><p>"
            + paragraphs.stream().map(Paragraph::html).collect(Collectors.joining("</p><p>"))
            + "</p></body></html>");
  }

  /** One paragraph in both forms; the HTML one is escaped here and nowhere else. */
  private record Paragraph(String text, String html) {
    static Paragraph words(final String text) {
      return new Paragraph(text, escape(text));
    }

    static Paragraph code(final String code) {
      return new Paragraph(code, "<strong>" + escape(code) + "</strong>");
    }

    /** A button to tap, then the whole address for a client that shows no button. */
    static Paragraph link(final String label, final URI link) {
      final String address = link.toString();
      final String target = "<a href=\"" + escape(address) + "\" style=\"";
      return new Paragraph(
          address,
          target
              + BUTTON_STYLE
              + "\">"
              + escape(label)
              + "</a></p><p style=\""
              + ADDRESS_STYLE
              + "\">"
              + escape(address));
    }

    private static String escape(final String value) {
      return HtmlUtils.htmlEscape(value, StandardCharsets.UTF_8.name());
    }
  }
}
