package io.trellis.assessment.infrastructure.persistence.round;

import io.trellis.assessment.api.dto.RoundSeatEntry;
import io.trellis.assessment.application.round.view.RoundReminderView;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.model.RoundReleaseRules;
import io.trellis.assessment.domain.round.model.RoundSettings;
import io.trellis.assessment.domain.round.model.Taker;
import java.util.List;

final class RoundEntityMapper {
  private RoundEntityMapper() {}

  static ExamRoundEntity toEntity(final ExamRound round) {
    final RoundSettings settings = round.settings();
    final ExamRoundEntity row = new ExamRoundEntity();
    row.setId(round.id());
    row.setOwnerId(round.ownerId());
    row.setQuestionSetId(round.questionSetId());
    row.setQuestionSetRevision(round.revision());
    row.setName(settings.name());
    row.setMode(settings.mode());
    row.setState(round.state());
    row.setAudience(settings.audience());
    row.setOpensAt(settings.opensAt());
    row.setClosesAt(settings.closesAt());
    row.setDueAt(settings.dueAt());
    row.setLatePolicy(settings.latePolicy());
    row.setDurationMinutes(settings.durationMinutes());
    row.setMaxAttempts(settings.maxAttempts());
    row.setShuffleQuestions(settings.shuffleQuestions());
    row.setShuffleOptions(settings.shuffleOptions());
    row.setRequireFullScreen(settings.requireFullScreen());
    row.setLeaveLimit(settings.leaveLimit());
    row.setScoreRelease(settings.release().score());
    row.setResponsesRelease(settings.release().responses());
    row.setAnswersRelease(settings.release().answers());
    row.setExplanationsRelease(settings.release().explanations());
    row.setMarksRelease(settings.release().marks());
    row.setThreshold(settings.threshold());
    row.setHideIncorrectAnswers(settings.hideIncorrectAnswers());
    row.setInstructions(settings.instructions());
    row.setNotice(settings.notice());
    row.setPaperHeader(settings.paperHeader());
    row.setStatementScoring(settings.statementScoring());
    row.setReleaseAtHandIn(settings.releaseAtHandIn());
    row.setPublishedAt(round.publishedAt());
    row.setClosedAt(round.closedAt());
    row.setVersion(round.version());
    row.setCreatedAt(round.createdAt());
    row.setUpdatedAt(round.updatedAt());
    return row;
  }

  static RoundParticipant toParticipant(final ExamRoundParticipantEntity row) {
    return new RoundParticipant(
        new Taker(row.getStudentId(), row.getGuestId()),
        RoundSeatEntry.valueOf(row.getEntry()),
        row.getAlias(),
        row.getRestrictedAt(),
        row.getInvalidatedAt(),
        row.getStartedAt());
  }

  static RoundReminderView toReminderView(final ExamRoundReminderEntity row) {
    return new RoundReminderView(
        row.getId().toString(), row.getText(), row.getSentAt(), row.getRecipientIds().size());
  }

  static ExamRound toRound(
      final ExamRoundEntity row, final List<Long> classIds, final List<Long> studentIds) {
    return new ExamRound(
        row.getId(),
        row.getOwnerId(),
        row.getQuestionSetId(),
        row.getQuestionSetRevision(),
        new RoundSettings(
            row.getName(),
            row.getMode(),
            row.getAudience(),
            classIds,
            studentIds,
            row.getOpensAt(),
            row.getClosesAt(),
            row.getDueAt(),
            row.getLatePolicy(),
            row.getDurationMinutes(),
            row.getMaxAttempts(),
            row.isShuffleQuestions(),
            row.isShuffleOptions(),
            row.isRequireFullScreen(),
            row.getLeaveLimit(),
            new RoundReleaseRules(
                row.getScoreRelease(),
                row.getResponsesRelease(),
                row.getAnswersRelease(),
                row.getExplanationsRelease(),
                row.getMarksRelease()),
            row.getThreshold(),
            row.isHideIncorrectAnswers(),
            row.getInstructions(),
            row.getNotice(),
            row.getPaperHeader(),
            row.getStatementScoring(),
            row.isReleaseAtHandIn()),
        row.getState(),
        row.getPublishedAt(),
        row.getClosedAt(),
        row.getVersion(),
        row.getCreatedAt(),
        row.getUpdatedAt());
  }
}
