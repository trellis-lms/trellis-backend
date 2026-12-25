package io.trellis.app.classroom;

import static io.trellis.app.classroom.ClassroomApi.MY_CLASSES;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import jakarta.persistence.EntityManagerFactory;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** The pages of a student's classmates. */
@SecurityTestContext
@RequiredArgsConstructor
class MyClassmateListTest {
  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final JdbcClient jdbc;
  private final EntityManagerFactory entityManagers;
  private ClassroomApi api;
  private ClassroomApi.Person teacher;
  private JsonNode created;

  @BeforeEach
  void aClass() throws Exception {
    api = new ClassroomApi(http, identities, port);
    teacher = api.teacher();
    created = api.createClass(teacher, "Tin 10");
  }

  @Test
  void namesComeInOrderAPageAtATimeAndAreSearchedWithoutMarks() throws Exception {
    // Given
    val me = join("Đỗ An");
    for (val name : List.of("do an", "Binh", "Chi", "Do An")) {
      join(name);
    }
    val path = classmates();

    // When
    final List<String> walked = new ArrayList<>();
    JsonNode page = read(me, path + "?first=2");
    while (true) {
      walked.addAll(names(page));
      if (!page.path("hasNext").asBoolean()) {
        break;
      }
      page = read(me, path + "?first=2&after=" + page.path("nextCursor").asString());
    }

    // Then
    assertEquals(List.of("Binh", "Chi", "Đỗ An", "do an", "Do An"), walked);
    assertEquals(List.of("Đỗ An", "do an", "Do An"), names(read(me, path + "?q=ĐỖ")));
    assertEquals(List.of(), names(read(me, path + "?q=nobody")));
    assertEquals(
        5, read(me, MY_CLASSES + "/" + created.path("id").asString()).path("studentCount").asInt());
    val second = read(me, path + "?q=do&first=2");
    assertEquals(
        List.of("Do An"),
        names(read(me, path + "?q=do&first=2&after=" + second.path("nextCursor").asString())));
  }

  @Test
  void onlyAMemberReadsThemAndABadCursorIsRefused() throws Exception {
    // Given
    val me = join("Me");
    val path = classmates();

    // When & Then
    assertEquals(404, api.get(api.student(), path).statusCode());
    assertEquals(403, api.get(teacher, path).statusCode());
    assertEquals(401, http.request(port, "GET", path, null, null).statusCode());
    val bad = api.json(api.get(me, path + "?after=nonsense"), 400);
    assertEquals("INVALID_CURSOR", bad.path("code").asString());
  }

  @Test
  void aPageTakesAsManyStatementsForAFewClassmatesAsForMany() throws Exception {
    // Given
    val me = join("Me");
    val few = statementsFor(me, classmates());

    // When
    for (int i = 0; i < 8; i++) {
      join("Other " + i);
    }

    // Then
    assertEquals(few, statementsFor(me, classmates()));
  }

  private String classmates() {
    return MY_CLASSES + "/" + created.path("id").asString() + "/classmates";
  }

  private ClassroomApi.Person join(final String name) throws Exception {
    val student = api.student();
    api.json(api.accept(student, api.inviteCode(teacher, created)), 200);
    jdbc.sql("UPDATE users SET display_name = :name WHERE id = :id")
        .param("name", name)
        .param("id", student.id())
        .update();
    return student;
  }

  private JsonNode read(final ClassroomApi.Person person, final String path) throws Exception {
    return api.json(api.get(person, path), 200);
  }

  private static List<String> names(final JsonNode page) {
    final List<String> names = new ArrayList<>();
    page.path("items").forEach(item -> names.add(item.asString()));
    return names;
  }

  private long statementsFor(final ClassroomApi.Person person, final String path) throws Exception {
    val statistics = entityManagers.unwrap(SessionFactory.class).getStatistics();
    statistics.setStatisticsEnabled(true);
    try {
      // Background jobs share the factory, so the quietest of a few readings is the request's own.
      long quietest = Long.MAX_VALUE;
      for (int reading = 0; reading < 5; reading++) {
        statistics.clear();
        read(person, path);
        quietest = Math.min(quietest, statistics.getPrepareStatementCount());
      }
      return quietest;
    } finally {
      statistics.setStatisticsEnabled(false);
    }
  }
}
