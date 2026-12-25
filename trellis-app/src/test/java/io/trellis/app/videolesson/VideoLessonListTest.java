package io.trellis.app.videolesson;

import static io.trellis.app.videolesson.LessonApi.LEARNER_ROLE;
import static io.trellis.app.videolesson.LessonApi.LESSONS;
import static io.trellis.app.videolesson.LessonApi.content;
import static io.trellis.app.videolesson.LessonApi.terms;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.SqlStatementCapture;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonFilter;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonQueries;
import io.trellis.learningcontent.domain.videolesson.value.LessonSort;
import io.trellis.learningcontent.infrastructure.persistence.videolesson.VideoLessonEntity;
import jakarta.persistence.EntityManagerFactory;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;

/** How the teacher's list is ordered, filtered and cut into pages. */
@SecurityTestContext
@RequiredArgsConstructor
class VideoLessonListTest {
  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final VideoLessonQueries queries;
  private final EntityManagerFactory entityManagerFactory;
  private LessonApi api;

  @BeforeEach
  void createDriver() {
    api = new LessonApi(http, identities, port);
    clock.freeze();
  }

  @Test
  void everyOrderWalksEachLessonOnceAcrossTiesAndLessonsWithoutADueDate() throws Exception {
    // Given: equal titles and update times, two equal due dates and two lessons without one.
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    val other = api.createClass(teacher, "Other");
    val due = now().plus(Duration.ofDays(2));
    val tiedFirst = api.savedLesson(teacher, "Tied");
    val tiedSecond = api.savedLesson(teacher, "Tied");
    val soon = api.savedLesson(teacher, "Soon");
    val draft = api.created(teacher, content("Tied")).path("id").asString();
    val idle = api.savedLesson(teacher, "Idle");
    api.json(api.assign(teacher, tiedFirst, terms(now(), due, group)), 201);
    api.json(api.assign(teacher, tiedSecond, terms(now(), due, other)), 201);
    api.json(api.assign(teacher, soon, terms(now(), due.minusSeconds(60), group)), 201);

    // When
    val byUpdate = walk(teacher, "UPDATED");
    val byTitle = walk(teacher, "TITLE");
    val byDue = walk(teacher, "DUE");

    // Then: newest first is the highest id first while the clock stands still
    assertEquals(List.of(idle, draft, soon, tiedSecond, tiedFirst), byUpdate);
    assertEquals(List.of(idle, soon, tiedFirst, tiedSecond, draft), byTitle);
    assertEquals(List.of(soon, tiedSecond, tiedFirst, idle, draft), byDue);
  }

  @Test
  void theStatesAreTellingApartInTheDatabaseAndOverdueNeedsALateStudent() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    api.join(teacher, group, api.person(LEARNER_ROLE));
    val empty = api.createClass(teacher, "Empty");
    val late = api.savedLesson(teacher, "Late");
    val nobody = api.savedLesson(teacher, "Nobody");
    val due = now().plus(Duration.ofDays(1));
    api.json(api.assign(teacher, late, terms(now(), due, group)), 201);
    api.json(api.assign(teacher, nobody, terms(now(), due, empty)), 201);

    // When
    val before = idsOf(read(teacher, "?status=OVERDUE"));
    clock.set(due.plusSeconds(1));

    // Then
    assertEquals(List.of(), before);
    assertEquals(List.of(late), idsOf(read(teacher, "?status=OVERDUE")));
    assertEquals(List.of(nobody, late), idsOf(read(teacher, "?status=ENDED")));
    assertEquals(List.of(), idsOf(read(teacher, "?status=ACTIVE")));
    assertEquals(List.of(late), idsOf(read(teacher, "?q=group")));
  }

  @Test
  void theDatabaseReadsNoMoreThanOneLessonPastThePage() throws Exception {
    // Given
    val teacher = api.teacher();
    for (int index = 0; index < 8; index++) {
      api.created(teacher, content("Lesson " + index));
    }
    val statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
    statistics.setStatisticsEnabled(true);

    for (val sort : LessonSort.values()) {
      statistics.clear();
      val statements = new ArrayList<String>();

      // When
      SqlStatementCapture.start(statements);
      try {
        queries.page(
            teacher.id(),
            new VideoLessonFilter(null, null, null, sort, 2, null),
            List.of(),
            List.of(),
            now());
      } finally {
        SqlStatementCapture.stop();
      }

      // Then
      assertEquals(1, statements.size(), statements.toString());
      assertTrue(statements.getFirst().contains("limit ?"), statements.getFirst());
      assertEquals(
          3,
          statistics.getEntityStatistics(VideoLessonEntity.class.getName()).getLoadCount(),
          sort.name());
    }
    statistics.setStatisticsEnabled(false);
  }

  private Instant now() {
    return clock.instant().truncatedTo(ChronoUnit.MICROS);
  }

  private JsonNode read(final LessonApi.Person teacher, final String query) throws Exception {
    return api.json(api.get(teacher, LESSONS + query), 200);
  }

  private static List<String> idsOf(final JsonNode page) {
    return page.path("items").valueStream().map(row -> row.path("id").asString()).toList();
  }

  /** Every id in the order, read two at a time. */
  private List<String> walk(final LessonApi.Person teacher, final String sort) throws Exception {
    val ids = new ArrayList<String>();
    String after = "";
    while (after != null && ids.size() < 20) {
      val page = read(teacher, "?sort=" + sort + "&first=2" + after);
      ids.addAll(idsOf(page));
      after =
          page.path("hasNext").asBoolean() ? "&after=" + page.path("nextCursor").asString() : null;
    }
    return ids;
  }
}
