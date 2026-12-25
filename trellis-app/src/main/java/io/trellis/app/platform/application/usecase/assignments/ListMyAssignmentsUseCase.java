package io.trellis.app.platform.application.usecase.assignments;

import io.micrometer.observation.annotation.Observed;
import io.trellis.app.platform.application.support.MyUserId;
import io.trellis.assessment.api.AssignmentFeed;
import io.trellis.assessment.api.AssignmentItem;
import io.trellis.assessment.api.AssignmentPlace;
import io.trellis.assessment.api.dto.AssignmentGroup;
import io.trellis.assessment.api.dto.AssignmentKind;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.CommonMessages;
import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.TrellisException;
import io.trellis.common.id.EntityIds;
import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Merges the work every module gave the caller, a page at a time. The date a student plans around
 * comes first: the due date, else the closing time, else the opening time; work with none goes
 * last. Each feed is asked for one page of places, and only the lines of the merged page are built.
 */
@Service
@RequiredArgsConstructor
public class ListMyAssignmentsUseCase {
  public static final int DEFAULT_FIRST = 20;
  private static final int MAX_FIRST = 100;
  private static final int CURSOR_KEYS = 3;

  private final List<AssignmentFeed> feeds;
  private final CursorCodec cursors;

  private record Line(AssignmentKind kind, String id) {}

  @RequiresPermission(anyOf = AssessmentPermissions.ASSIGNMENT_READ)
  @Transactional(readOnly = true)
  @Observed(name = "assignment.list")
  public CursorPage<AssignmentItem> execute(
      final RequestContext ctx, final AssignmentGroup group, final int first, final String after) {
    final Long studentId = MyUserId.of(ctx);
    final int limit = Math.clamp(first, 1, MAX_FIRST);
    final AssignmentPlace position = after == null ? null : placeOf(cursors.decode(after));

    final List<AssignmentPlace> merged =
        feeds.stream()
            .flatMap(feed -> feed.placesOf(studentId, group, position, limit).stream())
            .sorted(AssignmentPlace.ORDER)
            .limit(limit + 1L)
            .toList();
    final CursorPage<AssignmentPlace> page =
        CursorPage.fromLookahead(merged, limit, ListMyAssignmentsUseCase::cursorOf, cursors);
    final Map<Line, AssignmentItem> lines = linesOf(studentId, page.items());

    return new CursorPage<>(
        page.items().stream()
            .map(place -> lines.get(new Line(place.kind(), String.valueOf(place.id()))))
            .filter(Objects::nonNull)
            .toList(),
        page.nextCursor(),
        page.hasNext());
  }

  private Map<Line, AssignmentItem> linesOf(
      final Long studentId, final List<AssignmentPlace> places) {
    return feeds.stream()
        .flatMap(
            feed -> {
              final List<Long> ids =
                  places.stream()
                      .filter(place -> place.kind() == feed.kind())
                      .map(AssignmentPlace::id)
                      .toList();
              return ids.isEmpty()
                  ? Stream.<AssignmentItem>empty()
                  : feed.itemsOf(studentId, ids).stream();
            })
        .collect(Collectors.toMap(item -> new Line(item.kind(), item.id()), Function.identity()));
  }

  private static Cursor cursorOf(final AssignmentPlace place) {
    return Cursor.of(place.plannedAt().toString(), place.kind().name(), String.valueOf(place.id()));
  }

  private static AssignmentPlace placeOf(final Cursor cursor) {
    if (cursor.keys().size() != CURSOR_KEYS) {
      throw invalidCursor();
    }
    try {
      return new AssignmentPlace(
          Instant.parse(cursor.key(0)),
          AssignmentKind.valueOf(cursor.key(1)),
          EntityIds.parse(cursor.key(2)));
    } catch (DateTimeParseException | IllegalArgumentException malformed) {
      throw invalidCursor();
    }
  }

  private static TrellisException invalidCursor() {
    return new TrellisException(
        PlatformErrorCode.INVALID_CURSOR, CommonMessages.CURSOR_INVALID_OR_EXPIRED);
  }
}
