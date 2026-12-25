package io.trellis.assessment.application.livechallenge.port;

import io.trellis.assessment.application.livechallenge.view.MyLiveStandingView;
import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.common.page.CursorPage;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Lists and what they show from elsewhere in the module. */
public interface LiveChallengeQueries {
  /** A teacher's rooms, newest first. */
  CursorPage<LiveChallenge> ownedBy(LiveChallengeFilter filter);

  /**
   * A student's: unfinished rooms of the classes they are in, and finished ones they played, newest
   * first; never one they were removed from.
   */
  CursorPage<LiveChallenge> of(
      Long studentId, Collection<Long> classIds, LiveChallengeFilter filter);

  /** The exam title as each room pinned it, by room id. */
  Map<Long, String> examTitlesOf(Collection<Long> challengeIds);

  /** Seats taken now, by room id; a room nobody joined is absent. */
  Map<Long, Integer> playerCountsOf(Collection<Long> challengeIds);

  /** The student's line of each room they had a seat in, by room id. */
  Map<Long, MyLiveStandingView> standingsOf(Long studentId, Collection<Long> challengeIds);

  /**
   * Whether a student plays a room that shows, by now, one of these question revisions in the given
   * place.
   */
  boolean playerMaySee(
      Long studentId, List<Long> prompts, List<Long> choices, List<Long> explanations);
}
