package io.trellis.assessment.application.livechallenge.runtime;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.live.LiveOwnResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** Writes message data. What everybody gets is written once; each person's part is appended. */
@Component
@RequiredArgsConstructor
public class LiveCodec {
  private static final String YOU = "you";

  private final JsonMapper json;

  String write(final Object message) {
    try {
      return json.writeValueAsString(message);
    } catch (final JacksonException unwritable) {
      throw new IllegalStateException(AssessmentMessages.DOCUMENT_UNWRITABLE, unwritable);
    }
  }

  /** The message without its personal part. */
  String shared(final Object message) {
    final ObjectNode node = json.valueToTree(message);
    node.remove(YOU);
    return write(node);
  }

  String with(final String shared, final LiveOwnResult you) {
    return shared.substring(0, shared.length() - 1) + ",\"" + YOU + "\":" + write(you) + "}";
  }
}
