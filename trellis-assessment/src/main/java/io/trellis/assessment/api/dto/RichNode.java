package io.trellis.assessment.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/** One block or inline piece of a {@link RichDocument}. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RichNode(
    @NotNull String type,
    String text,
    Map<String, RichValue> attrs,
    List<RichMark> marks,
    List<RichNode> content) {}
