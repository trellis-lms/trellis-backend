package io.trellis.learningcontent.application.videolesson.usecase.scheduling;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.DistributedLock;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentRepository;
import io.trellis.learningcontent.application.videolesson.support.VideoAssignmentNotices;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Announces the assignments whose opening time has come, one bounded batch per transaction. */
@Service
@RequiredArgsConstructor
public class OpenDueVideoAssignmentsUseCase {
  static final String LOCK_KEY = "'video-assignment-schedule'";

  private final VideoAssignmentRepository assignmentRepository;
  private final VideoAssignmentNotices notices;
  private final Clock clock;

  @Value("${trellis.video.assignments.batch-size:50}")
  private int batchSize;

  /** True when the batch was full, so more may be due. */
  @DistributedLock(key = LOCK_KEY, leaseFor = "PT5M")
  @Transactional
  @Observed(name = "video-assignment.open-due")
  public boolean execute(final RequestContext ctx) {
    final Instant now = DatabaseInstants.now(clock);
    final List<VideoAssignment> due = assignmentRepository.lockUnopened(now, batchSize);
    due.forEach(assignment -> notices.open(ctx, assignment, now));
    return due.size() == batchSize;
  }
}
