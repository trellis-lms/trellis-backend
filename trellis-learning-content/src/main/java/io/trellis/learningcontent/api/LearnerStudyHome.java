package io.trellis.learningcontent.api;

import io.trellis.common.context.RequestContext;

/**
 * The study blocks of a student's home, each on its own so that one can fail alone. All are about
 * the signed-in learner, and "today" is the study day in their time zone.
 */
public interface LearnerStudyHome {
  HomeReview reviewOf(RequestContext ctx, int limit);

  HomeStreak streakOf(RequestContext ctx);

  /**
   * @param recentLimit videos listed besides the one to continue
   */
  HomeVideos videosOf(RequestContext ctx, int recentLimit);

  HomeStudyTime studyTimeOf(RequestContext ctx);
}
