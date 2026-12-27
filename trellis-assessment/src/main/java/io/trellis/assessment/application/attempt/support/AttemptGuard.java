package io.trellis.assessment.application.attempt.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.attempt.port.AttemptBindingRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.domain.attempt.model.AttemptBinding;
import io.trellis.assessment.domain.attempt.model.AttemptWriter;
import io.trellis.assessment.domain.attempt.model.DeviceEvent;
import io.trellis.assessment.domain.attempt.model.DeviceEventKind;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.attempt.policy.BindingPolicy;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.context.RequestContext;
import io.trellis.platform.aspect.audit.AuditEntry;
import io.trellis.platform.aspect.audit.AuditRecorder;
import java.time.Instant;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Keeps a timed exam to one login session and browser, and a browser to one person. The caller
 * holds the attempt's row lock, and its transaction commits despite a refusal, so the conflict is
 * kept.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AttemptGuard {
  static final String REBOUND_ACTION = "exam-attempt.rebound";

  private final AttemptBindingRepository bindingRepository;
  private final DeviceLocks locks;
  private final ExamDevices devices;
  private final AuditRecorder auditRecorder;
  private final RoundClock clock;

  /**
   * Checks a request on a running paper, moving its binding where that is allowed. A barred paper
   * can no longer be written, so it holds no device.
   */
  public void require(
      final RequestContext ctx,
      final ExamAttempt attempt,
      final String deviceToken,
      final boolean barred) {
    bindingRepository
        .findByAttempt(attempt.id())
        .ifPresent(
            binding -> check(ctx, attempt, binding, devices.writerOf(ctx, deviceToken), barred));
  }

  /**
   * The writer of a new paper, with the device held for them. Empty for a paper with no time limit:
   * it may run for days, so it is bound to nothing.
   */
  public Writer reserve(
      final RequestContext ctx,
      final ExamRound round,
      final Taker taker,
      final Instant deadline,
      final String deviceToken) {
    if (round.settings().durationMinutes() == null || deadline == null) {
      return Writer.UNBOUND;
    }
    final AttemptWriter writer = devices.writerOf(ctx, deviceToken);
    if (writer.deviceHash() == null) {
      log.info("Timed exam of round {} started without a device token", round.id());
    } else if (!locks.acquire(writer.deviceHash(), taker, deadline)) {
      record(null, round.id(), taker, DeviceEventKind.DEVICE_IN_USE, writer);
      throw AssessmentErrors.deviceInUse();
    }
    return new Writer(writer);
  }

  /** A new paper's writer; {@code value} is null for a paper that is not bound. */
  public record Writer(AttemptWriter value) {
    static final Writer UNBOUND = new Writer(null);
  }

  public void bind(final ExamAttempt attempt, final Writer writer) {
    if (writer.value() != null) {
      bindingRepository.create(
          new AttemptBinding(
              attempt.id(), writer.value().sessionId(), writer.value().deviceHash(), false),
          clock.now());
    }
  }

  private void check(
      final RequestContext ctx,
      final ExamAttempt attempt,
      final AttemptBinding binding,
      final AttemptWriter writer,
      final boolean barred) {
    final BindingPolicy.Decision decision = BindingPolicy.decide(binding, writer);
    if (decision == BindingPolicy.Decision.REFUSE) {
      record(attempt, DeviceEventKind.MISMATCH, writer);
      throw AssessmentErrors.attemptDeviceMismatch(attempt.id().toString());
    }

    // Taken again even when nothing moves: a restored paper has to hold its device once more.
    if (!barred
        && writer.deviceHash() != null
        && !locks.acquire(writer.deviceHash(), attempt.taker(), attempt.deadlineAt())) {
      record(attempt, DeviceEventKind.DEVICE_IN_USE, writer);
      throw AssessmentErrors.deviceInUse();
    }
    if (decision == BindingPolicy.Decision.KEEP) {
      return;
    }

    bindingRepository.update(binding.boundTo(writer), clock.now());
    if (binding.deviceHash() != null
        && !Objects.equals(binding.deviceHash(), writer.deviceHash())) {
      locks.release(binding.deviceHash(), attempt.taker());
    }
    if (decision == BindingPolicy.Decision.ADOPT) {
      return;
    }
    record(
        attempt,
        decision == BindingPolicy.Decision.RECOVERED
            ? DeviceEventKind.RECOVERED
            : DeviceEventKind.SESSION_REBOUND,
        writer);
    auditRecorder.record(
        new AuditEntry(
            clock.now(), ctx, REBOUND_ACTION, ExamAttempt.AGGREGATE_TYPE, attempt.id().toString()));
  }

  private void record(
      final ExamAttempt attempt, final DeviceEventKind kind, final AttemptWriter writer) {
    record(attempt.id(), attempt.roundId(), attempt.taker(), kind, writer);
  }

  private void record(
      final Long attemptId,
      final Long roundId,
      final Taker taker,
      final DeviceEventKind kind,
      final AttemptWriter writer) {
    bindingRepository.record(
        new DeviceEvent(
            attemptId,
            roundId,
            taker,
            kind,
            writer.sessionId(),
            writer.deviceHash(),
            null,
            null,
            clock.now()));
  }
}
