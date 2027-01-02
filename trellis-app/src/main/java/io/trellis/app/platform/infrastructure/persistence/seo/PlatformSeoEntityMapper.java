package io.trellis.app.platform.infrastructure.persistence.seo;

import io.trellis.app.platform.application.view.StoredSeoSetting;
import io.trellis.app.platform.domain.seo.ExtraMetaTag;
import io.trellis.app.platform.domain.seo.SeoLocaleText;
import io.trellis.app.platform.domain.seo.SeoLocales;
import io.trellis.app.platform.domain.seo.SeoSetting;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
class PlatformSeoEntityMapper {
  private static final TypeReference<List<ExtraMetaTag>> TAGS = new TypeReference<>() {};

  private final JsonMapper json;

  StoredSeoSetting toStoredSeoSetting(final PlatformSeoEntity entity) {
    final SeoSetting setting =
        new SeoSetting(
            entity.getGoogleSiteVerification(),
            entity.getBingSiteVerification(),
            json.readValue(entity.getExtraMetaTags(), TAGS),
            entity.isIndexingAllowed(),
            new SeoLocales(
                new SeoLocaleText(entity.getTitleVi(), entity.getDescriptionVi()),
                new SeoLocaleText(entity.getTitleEn(), entity.getDescriptionEn()),
                new SeoLocaleText(entity.getTitleZh(), entity.getDescriptionZh())),
            entity.getDefaultShareImageUrl());
    return new StoredSeoSetting(
        setting, entity.getVersion(), entity.getUpdatedAt(), entity.getUpdatedBy());
  }

  String write(final List<ExtraMetaTag> tags) {
    return json.writeValueAsString(tags);
  }
}
