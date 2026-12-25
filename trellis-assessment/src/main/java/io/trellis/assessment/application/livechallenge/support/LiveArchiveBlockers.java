package io.trellis.assessment.application.livechallenge.support;

import io.trellis.assessment.application.livechallenge.port.LiveChallengeQueries;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.classroom.api.ClassArchiveBlocker;
import io.trellis.classroom.api.ClassArchiveBlockers;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** A class with an unfinished live challenge cannot be archived. */
@Service
@RequiredArgsConstructor
public class LiveArchiveBlockers implements ClassArchiveBlockers {
  static final String KIND = "LIVE_CHALLENGE";

  private final LiveChallengeRepository repository;
  private final LiveChallengeQueries queries;

  @Override
  public List<ClassArchiveBlocker> blockersOf(final Long classId) {
    final List<LiveChallenge> rooms = repository.unfinishedOfClass(classId);
    final Map<Long, String> titles =
        queries.examTitlesOf(rooms.stream().map(LiveChallenge::id).toList());
    return rooms.stream()
        .map(room -> new ClassArchiveBlocker(KIND, titles.get(room.id()), room.id().toString()))
        .toList();
  }
}
