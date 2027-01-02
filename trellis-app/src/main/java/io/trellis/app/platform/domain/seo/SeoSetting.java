package io.trellis.app.platform.domain.seo;

import java.util.List;

/** The site-wide SEO values an administrator edits; blank text means not set. */
public record SeoSetting(
    String googleSiteVerification,
    String bingSiteVerification,
    List<ExtraMetaTag> extraMetaTags,
    boolean indexingAllowed,
    SeoLocales locales,
    String defaultShareImageUrl) {
  public static SeoSetting defaults() {
    final SeoLocaleText blank = new SeoLocaleText("", "");
    return new SeoSetting("", "", List.of(), true, new SeoLocales(blank, blank, blank), "");
  }

  /** The trimmed setting, or every broken rule at once. */
  public SeoSetting validated() {
    return new SeoSettingValidation().validate(this);
  }
}
