package io.trellis.assessment.application.livechallenge.support;

import io.trellis.assessment.application.livechallenge.mapper.LiveChallengeMapper;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeQueries;
import io.trellis.assessment.application.livechallenge.view.LiveChallengeHeadView;
import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.page.CursorPage;
import io.trellis.identity.api.UserDisplayNames;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Rooms with what they show from elsewhere, each looked up once per page. */
@Service
@RequiredArgsConstructor
public class LiveViews {
  private final LiveChallengeQueries queries;
  private final ClassRoster classRoster;
  private final UserDisplayNames names;

  public CursorPage<LiveChallengeHeadView> headsOf(final CursorPage<LiveChallenge> page) {
    final Shown shown = shownWith(page.items());
    return page.map(room -> toHead(room, shown));
  }

  public LiveChallengeHeadView headOf(final LiveChallenge room) {
    return toHead(room, shownWith(List.of(room)));
  }

  private Shown shownWith(final List<LiveChallenge> rooms) {
    final List<Long> ids = rooms.stream().map(LiveChallenge::id).toList();
    return new Shown(
        queries.examTitlesOf(ids),
        classRoster.classes(rooms.stream().map(LiveChallenge::classId).distinct().toList()),
        names.namesOf(rooms.stream().map(LiveChallenge::ownerId).distinct().toList()),
        queries.playerCountsOf(ids));
  }

  private static LiveChallengeHeadView toHead(final LiveChallenge room, final Shown shown) {
    final ClassHead taught = shown.classes().get(room.classId());
    return LiveChallengeMapper.toHeadView(
        room,
        shown.titles().get(room.id()),
        taught == null ? null : taught.name(),
        shown.teachers().getOrDefault(room.ownerId(), ""),
        shown.players().getOrDefault(room.id(), 0));
  }

  private record Shown(
      Map<Long, String> titles,
      Map<Long, ClassHead> classes,
      Map<Long, String> teachers,
      Map<Long, Integer> players) {}
}
