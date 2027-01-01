package io.trellis.learningcontent.web.rest.dto.translationprovider;

import jakarta.validation.constraints.NotNull;

public record ReleaseTranslationCharactersRequest(@NotNull String key) {}
