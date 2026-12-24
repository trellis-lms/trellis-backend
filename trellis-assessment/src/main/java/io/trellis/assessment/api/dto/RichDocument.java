package io.trellis.assessment.api.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Text written in the web's editor, kept as its document tree; the server only bounds it. */
public record RichDocument(@NotNull String type, @NotNull List<RichNode> content) {
  public static final String DOCUMENT_TYPE = "doc";

  public RichDocument {
    content = content == null ? List.of() : content;
  }

  public static RichDocument empty() {
    return new RichDocument(DOCUMENT_TYPE, List.of());
  }
}
