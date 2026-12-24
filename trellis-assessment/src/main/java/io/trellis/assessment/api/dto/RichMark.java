package io.trellis.assessment.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

/** Formatting laid over an inline {@link RichNode}. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RichMark(@NotNull String type, Map<String, RichValue> attrs) {}
