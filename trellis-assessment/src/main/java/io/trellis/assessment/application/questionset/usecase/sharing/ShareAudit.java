package io.trellis.assessment.application.questionset.usecase.sharing;

/** The audit subject of a share: which exam, and which account it was given to or taken from. */
final class ShareAudit {
  static final String AGGREGATE_TYPE = "QuestionSetShare";

  private ShareAudit() {}

  static String idOf(final Long questionSetId, final Long userId) {
    return questionSetId + ":" + userId;
  }
}
