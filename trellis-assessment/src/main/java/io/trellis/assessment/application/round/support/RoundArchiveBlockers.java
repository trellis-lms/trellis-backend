package io.trellis.assessment.application.round.support;

import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.classroom.api.ClassArchiveBlocker;
import io.trellis.classroom.api.ClassArchiveBlockers;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** A class with a scheduled or open round cannot be archived. */
@Service
@RequiredArgsConstructor
public class RoundArchiveBlockers implements ClassArchiveBlockers {
  static final String KIND = "EXAM_ROUND";

  private final RoundRepository roundRepository;
  private final RoundClock clock;

  @Override
  public List<ClassArchiveBlocker> blockersOf(final Long classId) {
    return roundRepository.unfinishedOfClass(classId, clock.now()).stream()
        .map(round -> new ClassArchiveBlocker(KIND, round.name(), round.id().toString()))
        .toList();
  }
}
