package io.trellis.platform.web.json;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.val;
import org.junit.jupiter.api.Test;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.json.JsonMapper;

/** Every way a request type can hold a string goes through the refusal. */
class NulRefusingModuleTest {
  private static final String NUL = "\\u0000";

  private final JsonMapper json =
      JsonMapper.builder().addModule(NulRefusingModule.create()).build();

  private record Inner(String text) {}

  private record Body(
      String text,
      List<String> list,
      Set<String> set,
      String[] array,
      Map<String, String> map,
      Map<String, Object> untyped,
      Object any,
      List<Inner> nested) {}

  @Test
  void aNulCharacterIsRefusedWhereverAStringIsRead() {
    val documents =
        List.of(
            "{'text':'a#b'}",
            "{'list':['a','#']}",
            "{'set':['#']}",
            "{'array':['#']}",
            "{'map':{'k':'#'}}",
            "{'map':{'#':'v'}}",
            "{'untyped':{'#':1}}",
            "{'untyped':{'k':['#']}}",
            "{'any':'#'}",
            "{'any':{'#':1}}",
            "{'any':{'a':1,'b':2,'#':3}}",
            "{'any':[{'k':'#'}]}",
            "{'nested':[{'text':'#'}]}");

    for (val document : documents) {
      assertThrows(MismatchedInputException.class, () -> read(document), document);
    }
  }

  @Test
  void otherControlCharactersAndAnEscapedBackslashAreKept() {
    val body = read("{'text':'Tiếng Việt\\t\\n\\u0001','list':['\\\\u0000']}");

    assertEquals("Tiếng Việt\t\n\u0001", body.text());
    assertEquals(List.of("\\u0000"), body.list());
  }

  private Body read(final String document) {
    return json.readValue(
        document.replace('\'', '"').replace("#", NUL), new TypeReference<Body>() {});
  }
}
