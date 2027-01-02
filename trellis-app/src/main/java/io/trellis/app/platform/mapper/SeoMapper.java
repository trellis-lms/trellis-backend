package io.trellis.app.platform.mapper;

import io.trellis.app.platform.application.usecase.seo.UpdateSeoSettingsCommand;
import io.trellis.app.platform.application.view.SeoAdminSettings;
import io.trellis.app.platform.application.view.StoredSeoSetting;
import io.trellis.app.platform.domain.seo.ExtraMetaTag;
import io.trellis.app.platform.domain.seo.SeoLocaleText;
import io.trellis.app.platform.domain.seo.SeoLocales;
import io.trellis.app.platform.domain.seo.SeoSetting;
import io.trellis.app.platform.dto.seo.SeoLocaleTextBody;
import io.trellis.app.platform.dto.seo.SeoLocalesBody;
import io.trellis.app.platform.dto.seo.SeoMetaTag;
import io.trellis.app.platform.dto.seo.SeoSettingsView;
import io.trellis.app.platform.dto.seo.SeoView;
import io.trellis.app.platform.dto.seo.UpdateSeoSettingsRequest;
import java.util.List;

public final class SeoMapper {
  private SeoMapper() {}

  public static SeoView toSeoView(final StoredSeoSetting stored) {
    final SeoSetting setting = stored.setting();
    return new SeoView(
        setting.googleSiteVerification(),
        setting.bingSiteVerification(),
        toSeoMetaTags(setting.extraMetaTags()),
        setting.indexingAllowed(),
        toSeoLocalesBody(setting.locales()),
        setting.defaultShareImageUrl());
  }

  public static SeoSettingsView toSeoSettingsView(final SeoAdminSettings settings) {
    final SeoSetting setting = settings.setting();
    return new SeoSettingsView(
        setting.googleSiteVerification(),
        setting.bingSiteVerification(),
        toSeoMetaTags(setting.extraMetaTags()),
        setting.indexingAllowed(),
        toSeoLocalesBody(setting.locales()),
        setting.defaultShareImageUrl(),
        settings.version(),
        settings.updatedAt(),
        settings.updatedByName());
  }

  public static UpdateSeoSettingsCommand toCommand(final UpdateSeoSettingsRequest request) {
    final SeoSetting draft =
        new SeoSetting(
            request.googleSiteVerification(),
            request.bingSiteVerification(),
            request.extraMetaTags().stream().map(SeoMapper::toExtraMetaTag).toList(),
            request.indexingAllowed(),
            toSeoLocales(request.locales()),
            request.defaultShareImageUrl());
    return new UpdateSeoSettingsCommand(draft, request.expectedVersion());
  }

  private static List<SeoMetaTag> toSeoMetaTags(final List<ExtraMetaTag> tags) {
    return tags.stream()
        .map(tag -> new SeoMetaTag(tag.attribute(), tag.key(), tag.content()))
        .toList();
  }

  private static ExtraMetaTag toExtraMetaTag(final SeoMetaTag tag) {
    return new ExtraMetaTag(tag.attribute(), tag.key(), tag.content());
  }

  private static SeoLocalesBody toSeoLocalesBody(final SeoLocales locales) {
    return new SeoLocalesBody(
        toSeoLocaleTextBody(locales.vi()),
        toSeoLocaleTextBody(locales.en()),
        toSeoLocaleTextBody(locales.zh()));
  }

  private static SeoLocaleTextBody toSeoLocaleTextBody(final SeoLocaleText text) {
    return new SeoLocaleTextBody(text.title(), text.description());
  }

  private static SeoLocales toSeoLocales(final SeoLocalesBody body) {
    return new SeoLocales(
        toSeoLocaleText(body.vi()), toSeoLocaleText(body.en()), toSeoLocaleText(body.zh()));
  }

  private static SeoLocaleText toSeoLocaleText(final SeoLocaleTextBody body) {
    return new SeoLocaleText(body.title(), body.description());
  }
}
