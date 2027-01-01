package io.trellis.learningcontent.web.rest.dto.translationprovider;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record SettleTranslationCharactersRequest(
    @NotNull String key,
    @NotNull @Positive @Max(ReserveTranslationCharactersRequest.MAX_CHARACTERS) Long characters) {}
