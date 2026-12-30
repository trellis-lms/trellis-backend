package io.trellis.learningcontent.web.rest.mapper;

import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.application.video.view.TranslationProviderChangeSetView;
import io.trellis.learningcontent.web.rest.dto.translationprovider.TranslationProviderChangePage;

public final class TranslationProviderResponseMapper {
  private TranslationProviderResponseMapper() {}

  public static TranslationProviderChangePage toTranslationProviderChangePage(
      final CursorPage<TranslationProviderChangeSetView> page) {
    return new TranslationProviderChangePage(page.items(), page.nextCursor(), page.hasNext());
  }
}
