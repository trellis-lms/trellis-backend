package io.trellis.app.platform.domain.seo;

import io.trellis.app.error.AppMessages;
import io.trellis.common.error.ValidationException;
import io.trellis.common.validation.Violation;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class SeoSettingValidation {
  private static final String CODE_INVALID_FORMAT = "INVALID_FORMAT";
  private static final String CODE_REQUIRED = "REQUIRED";
  private static final String CODE_RESERVED = "RESERVED";
  private static final String CODE_TOO_LONG = "TOO_LONG";
  private static final String CODE_TOO_MANY = "TOO_MANY";

  private static final int MAX_VERIFICATION = 200;
  private static final int MAX_EXTRA_TAGS = 20;
  private static final int MAX_CONTENT = 500;
  private static final int MAX_TITLE = 70;
  private static final int MAX_DESCRIPTION = 170;
  private static final int MAX_URL = 500;

  private static final String GOOGLE_TAG = "google-site-verification";
  private static final String BING_TAG = "msvalidate.01";

  private static final Pattern VERIFICATION = Pattern.compile("[A-Za-z0-9_=.-]*");
  private static final Pattern KEY = Pattern.compile("[A-Za-z0-9:._-]{1,100}");
  private static final Pattern PASTED_META =
      Pattern.compile("<meta\\s[^<>]*>", Pattern.CASE_INSENSITIVE);
  private static final Pattern TAG_ATTRIBUTE =
      Pattern.compile("([A-Za-z-]+)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')");

  /** Tags the web writes itself; a second copy would contradict them. */
  private static final Set<String> RESERVED_KEYS =
      Set.of(
          "description",
          "robots",
          "googlebot",
          "viewport",
          "charset",
          "content-type",
          "og:title",
          "og:description",
          "og:url",
          "og:image",
          GOOGLE_TAG,
          BING_TAG);

  private final List<Violation> violations = new ArrayList<>();

  SeoSetting validate(final SeoSetting draft) {
    final String google =
        verification(
            AppMessages.Fields.GOOGLE_SITE_VERIFICATION,
            GOOGLE_TAG,
            draft.googleSiteVerification());
    final String bing =
        verification(
            AppMessages.Fields.BING_SITE_VERIFICATION, BING_TAG, draft.bingSiteVerification());
    final List<ExtraMetaTag> extraMetaTags = extraMetaTags(draft.extraMetaTags());
    final SeoLocales locales =
        new SeoLocales(
            localeText("vi", draft.locales().vi()),
            localeText("en", draft.locales().en()),
            localeText("zh", draft.locales().zh()));
    final String shareImage = shareImageUrl(draft.defaultShareImageUrl());

    if (!violations.isEmpty()) {
      throw new ValidationException(violations);
    }
    return new SeoSetting(
        google, bing, extraMetaTags, draft.indexingAllowed(), locales, shareImage);
  }

  private String verification(final String field, final String tagName, final String raw) {
    final String trimmed = raw.trim();
    final String value =
        trimmed.startsWith("<") ? contentOfPastedTag(tagName, trimmed).orElse(null) : trimmed;
    if (value == null || !VERIFICATION.matcher(value).matches()) {
      reject(field, CODE_INVALID_FORMAT, AppMessages.SEO_VERIFICATION_INVALID);
      return "";
    }
    limit(field, value, MAX_VERIFICATION);
    return value;
  }

  private static Optional<String> contentOfPastedTag(final String tagName, final String pasted) {
    if (!PASTED_META.matcher(pasted).matches()) {
      return Optional.empty();
    }
    final Map<String, String> attributes = new HashMap<>();
    final Matcher matcher = TAG_ATTRIBUTE.matcher(pasted);
    while (matcher.find()) {
      final String value = matcher.group(2) != null ? matcher.group(2) : matcher.group(3);
      attributes.put(matcher.group(1).toLowerCase(Locale.ROOT), value);
    }

    if (!tagName.equalsIgnoreCase(attributes.get("name"))) {
      return Optional.empty();
    }
    return Optional.ofNullable(attributes.get("content")).map(String::trim);
  }

  private List<ExtraMetaTag> extraMetaTags(final List<ExtraMetaTag> drafts) {
    if (drafts.size() > MAX_EXTRA_TAGS) {
      reject(
          AppMessages.Fields.EXTRA_META_TAGS,
          CODE_TOO_MANY,
          AppMessages.SEO_TOO_MANY_TAGS.formatted(
              AppMessages.Fields.EXTRA_META_TAGS, MAX_EXTRA_TAGS));
      return List.of();
    }
    final List<ExtraMetaTag> tags = new ArrayList<>();
    for (int index = 0; index < drafts.size(); index++) {
      tags.add(extraMetaTag(index, drafts.get(index)));
    }
    return List.copyOf(tags);
  }

  private ExtraMetaTag extraMetaTag(final int index, final ExtraMetaTag draft) {
    final String keyField = AppMessages.Fields.EXTRA_META_TAG_KEY.formatted(index);
    final String contentField = AppMessages.Fields.EXTRA_META_TAG_CONTENT.formatted(index);
    final String key = draft.key().trim();
    final String content = draft.content().trim();

    if (!KEY.matcher(key).matches()) {
      reject(keyField, CODE_INVALID_FORMAT, AppMessages.SEO_KEY_INVALID);
    } else if (RESERVED_KEYS.contains(key.toLowerCase(Locale.ROOT))) {
      reject(keyField, CODE_RESERVED, AppMessages.SEO_KEY_RESERVED);
    }

    if (content.isEmpty()) {
      reject(contentField, CODE_REQUIRED, AppMessages.SEO_CONTENT_REQUIRED);
    } else if (content.indexOf('<') >= 0 || content.indexOf('>') >= 0) {
      reject(contentField, CODE_INVALID_FORMAT, AppMessages.SEO_CONTENT_INVALID);
    }
    limit(contentField, content, MAX_CONTENT);

    return new ExtraMetaTag(draft.attribute(), key, content);
  }

  private SeoLocaleText localeText(final String locale, final SeoLocaleText draft) {
    final String title = draft.title().trim();
    final String description = draft.description().trim();

    limit(AppMessages.Fields.LOCALE_TITLE.formatted(locale), title, MAX_TITLE);
    limit(AppMessages.Fields.LOCALE_DESCRIPTION.formatted(locale), description, MAX_DESCRIPTION);
    return new SeoLocaleText(title, description);
  }

  private String shareImageUrl(final String raw) {
    final String url = raw.trim();
    if (!url.isEmpty() && !isHttpsUrl(url)) {
      reject(
          AppMessages.Fields.DEFAULT_SHARE_IMAGE_URL,
          CODE_INVALID_FORMAT,
          AppMessages.SEO_SHARE_IMAGE_INVALID);
    }
    limit(AppMessages.Fields.DEFAULT_SHARE_IMAGE_URL, url, MAX_URL);
    return url;
  }

  private static boolean isHttpsUrl(final String url) {
    try {
      final URI uri = new URI(url);
      return "https".equalsIgnoreCase(uri.getScheme())
          && uri.getHost() != null
          && uri.getUserInfo() == null;
    } catch (URISyntaxException malformed) {
      return false;
    }
  }

  private void limit(final String field, final String value, final int max) {
    // Code points, as PostgreSQL counts a VARCHAR.
    if (value.codePointCount(0, value.length()) > max) {
      reject(field, CODE_TOO_LONG, AppMessages.SEO_TOO_LONG.formatted(field, max));
    }
  }

  private void reject(final String field, final String code, final String message) {
    violations.add(new Violation(field, code, message));
  }
}
