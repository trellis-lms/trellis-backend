package io.trellis.platform.web.json;

import io.trellis.platform.web.error.WebMessages;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.KeyDeserializer;
import tools.jackson.databind.deser.jdk.StringDeserializer;
import tools.jackson.databind.module.SimpleModule;

/**
 * Refuses request text holding U+0000, which PostgreSQL cannot store. For request bodies only: the
 * application's shared mapper also reads stored rows and events, which must keep their behaviour.
 */
public final class NulRefusingModule {
  private static final String NAME = "nul-refusing";
  private static final char NUL = '\0';

  private NulRefusingModule() {}

  public static JacksonModule create() {
    final KeyDeserializer keys = new Keys();

    // Object is the key type of maps inside an untyped value.
    return new SimpleModule(NAME)
        .addDeserializer(String.class, new Values())
        .addKeyDeserializer(String.class, keys)
        .addKeyDeserializer(Object.class, keys);
  }

  private static String accept(final String text, final DeserializationContext context) {
    if (text != null && text.indexOf(NUL) >= 0) {
      // The refused text stays out of the message.
      return context.reportInputMismatch(String.class, WebMessages.NUL_CHARACTER_REFUSED);
    }

    return text;
  }

  // Deliberately without @JacksonStdImpl: collections and untyped values would otherwise read
  // their strings themselves and skip this.
  private static final class Values extends StringDeserializer {
    @Override
    public String deserialize(final JsonParser parser, final DeserializationContext context) {
      return accept(super.deserialize(parser, context), context);
    }
  }

  private static final class Keys extends KeyDeserializer {
    @Override
    public Object deserializeKey(final String key, final DeserializationContext context) {
      return accept(key, context);
    }
  }
}
