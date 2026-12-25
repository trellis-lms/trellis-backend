package io.trellis.app.platform.dto.home;

import io.trellis.learningcontent.api.HomeReview;
import io.trellis.learningcontent.api.HomeStreak;
import io.trellis.learningcontent.api.HomeStudyTime;
import io.trellis.learningcontent.api.HomeVideos;
import jakarta.validation.constraints.NotNull;

/** The student's home; each block answers on its own. */
public record LearnerHomeView(
    @NotNull HomeBlock<LearnerAssignmentsBlock> assignments,
    @NotNull HomeBlock<LearnerResultsBlock> results,
    @NotNull HomeBlock<LearnerClassesBlock> classes,
    @NotNull HomeBlock<HomeReview> review,
    @NotNull HomeBlock<HomeStreak> streak,
    @NotNull HomeBlock<HomeVideos> videos,
    @NotNull HomeBlock<HomeStudyTime> studyTime) {}
