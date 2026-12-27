package io.trellis.assessment.web.rest.dto.reviewgame;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

/** A score is a JSON integer: a fraction or a text is refused instead of being turned into one. */
class WholeNumberDeserializer extends ValueDeserializer<Integer> {
  @Override
  public Integer deserialize(final JsonParser parser, final DeserializationContext context) {
    if (!parser.hasToken(JsonToken.VALUE_NUMBER_INT)) {
      return (Integer) context.handleUnexpectedToken(context.constructType(Integer.class), parser);
    }
    return parser.getIntValue();
  }
}
