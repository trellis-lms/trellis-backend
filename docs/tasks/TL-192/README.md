# TL-192 — [R1] Security and privacy verification of item-set access, answer keys and teacher visibility

Jira: [TL-192](https://tama-nguyen.atlassian.net/browse/TL-192) (In Progress, 2026-12-28). Backend evidence only;
the web BFF, browser storage and the network-level checks are not covered here.

| Document | Purpose and status | Affected areas | Commits |
| --- | --- | --- | --- |
| This file | Rule-to-evidence table, fixes and one accepted limit | exam access, attempts, results, review, class figures, grants, audit; security event actions | `d5613335`, `ae7fcc6e`, `79eff178` and the test commit that adds this file |

## Rule to evidence

Test classes are in `trellis-app/src/test/java`. "Result" is for the automated tests of this repository.

| Rule | Evidence (`class#method`) | Result | Limits |
| --- | --- | --- | --- |
| A. Owner, share and class each grant alone; revoking one keeps the others; no way in is 404 | `QuestionSetAccessTest#theShareAndTheClassOpenTheExamEachOnTheirOwn`, `#sharingOpensTheQuestionsWithoutAnyAnswerAndRevokingClosesThem`, `#onlyTheOwnerDecidesWhoAnExamIsSharedWith` | Pass | The class way opens the paper through a round, never the exam itself. A person without the teaching permission gets 403, not 404 |
| B. No key, solution or explanation early; paper responses not cached; none in logs | `AttemptApiTest#noResponseToTheStudentHoldsAKeyOrAnExplanation`, `#noResponseWithAPaperIsKeptByACacheAndNoneInPracticeHoldsAKey`, `#theLogsOfAWholePaperHoldNoKeyAndNoExplanation`, `AttemptResultTest#noStudentResponseHoldsAKeyOrAShutScore`, `GuestExamLinkTest#aGuestTakesARoundAndReadsOnlyWhatIsReleased`, `AnswerKeyStorageTest` | Pass | Logs: `io.trellis` at DEBUG, other loggers at their test level; framework DEBUG or TRACE body logging is not covered |
| C. A teacher reads no learner's ratings; only totals over at least 3 | `ClassCardFiguresTest#aTeacherReadsNoReviewRatingOfAStudent`, `#aTeacherReachesNoCardOfAStudent`, `#twoStudentsGiveNoFigureAndThreeDo`, `#twoReviewersGiveNoRetention`, `#removingAStudentBelowTheMinimumHidesEveryFigure`, `#theFiguresHoldNoFieldAboutOneStudent` | Pass | With the accepted limit below. Lesson detail shows a student's own `selfRating` of a shadowing sentence by design (TL-197); it is not a flashcard rating |
| D. No reach into another person's cards, schedule, mistakes, sets, resume position, review ids or papers | `ReviewCardsTest#anotherLearnersCardIsNotFoundOnEveryPathAndSkippedByBulkChanges`, `ReviewStudyTest#anotherLearnersReviewIdNeitherReadsNorChangesTheirAnswer`, `ReviewHistoryTest#anotherLearnerSeesNothingOfIt`, `MistakeNotebookTest#aWithheldPaperIsCountedByExamAndNobodyElseReachesAnEntry`, `PracticeSetApiTest#onlyItsAuthorReachesASetAndItsRuns`, `VideoLibraryTest#anotherLearnerCannotSeeOrChangeTheLibraryOrNotes`, `VideoPracticeHistoryTest#anotherLearnerSeesNoneOfMyAnswers`, `AttemptApiTest#anotherPersonsPaperIsNotFound`, `#nobodyElseSavesHandsInOrReportsForARunningPaper`, `RemovedStudentResultsTest#someoneElsesPaperStaysUnknownToARemovedStudentAndToTheClassmate` | Pass | Browser data per account is a web matter |
| E. One receipt on double hand-in; deadline and grace; attempt limit; replayed review id | `AttemptScoringTest#twentyHandInsAtOnceGiveOnePaperOneGradeAndOneNotice`, `#handInsWithDifferentAnswersGiveOneReceiptAndKeepOneSetOfAnswers`, `AttemptLifecycleTest#aSaveIsTakenInTheGraceAndRefusedAfterItWithThePaperHandedInAtItsDeadline`, `#aHandInAtTheDeadlineOrInTheGraceIsTheClocksAtTheDeadline`, `#aHandInAfterTheGraceTakesNoneOfTheAnswersItCarries`, `AttemptApiTest#noAttemptIsLeftOnceTheAllowedOnesAreUsed`, `ReviewStudyTest#aRetriedAnswerIsStoredOnceAndEveryRetryGetsTheSameAnswer`, `#anAnswerIdReusedForAnotherCardIsRefused` | Pass | No 50-person load run here |
| F. A class grants nothing platform-wide; a scoped grant stays in its scope; removal and cancel end access at once | `ClassApiTest#creatingAndJoiningAClassGrantsNothing`, `CourseAuthorizationTest#scopedManagerCannotActivateAnotherCourse`, `AuditEventSearchTest#scopedGrantsDoNotOpenTheGlobalAuditTrail`, `AttemptApiTest#aRemovedStudentCanNoLongerReadSaveOrHandInTheRunningPaper`, `VideoAssignmentWorkTest#onlyAssignedStudentsReachTheLesson`, `VideoAssignmentChangeTest#aCancelledAssignmentLeavesStudentsAndFiguresAndFreesTheLesson`, `AttemptResultTest#aRestrictedStudentAndACancelledRoundOpenNothing`, `RemovedStudentResultsTest` | Pass | Removal ends access to everything of the round except the papers already handed in there and their results |
| G. Grant targets are validated; identities stay apart; changes apply on the next request; permission reads are bounded | `RoleGrantTargetValidationTest`, `OidcIdentityIsolationTest`, `ExternalPrincipalTest#shouldKeepAnOidcAccountSeparateFromANativeAccountWithTheSameEmail`, `RoleGrantTest#committedRevokeIsVisibleToIndependentResolversWithoutTtl`, `PermissionLookupTest` (at most 2 statements on the grant and role tables for one teacher read, the same on every call) | Pass | The bound is measured on `GET /api/question-sets`, not on every route. Two issuers are compared at the resolver, the test context has one token issuer |
| H. Allowed and refused sensitive requests leave entries without secrets | `RoleGrantManagementTest#administratorCreatesAuditedGrant`, `#revokingLeavesAnEntryWhetherItIsAllowedOrRefused`, `UserLifecycleTest#everyActionWritesAnAuditRowAndAHistoryRowWithItsReason`, `#everyRefusedActionLeavesASecurityEventAndNoAuditRow`, `AuthenticationAuditTest`, `AuditExplorerTest#exportEscapesCsvAndRecordsTheDisclosure`, `GradebookApiTest#anExportHoldsWhatTheFiguresCountAndIsAudited`, `SecurityAuditRefusalTest`, `SecurityAuditInventoryTest` | Pass | 12 routes are exercised; the others are covered by the inventory test only |

## Fixed

- A refused account restore left no security event, unlike suspend and session revocation (`d5613335`).
- A student removed from a class lost the paper and result already handed in there (`ae7fcc6e`). They now keep
  reading both, and the results list and totals keep the line, under the same release rules; later releases reach
  them. A running paper, a new attempt and the round itself stay closed, and a cancelled round stays hidden. The
  line names no class. What becomes of the unfinished paper of a removed student is not decided and is unchanged:
  the clock or the close hands it in.
- Refused administrative and worker calls wrote no security event (`79eff178`). Six `SecurityAction` values were
  added to the security event search: `AUDIT_ACCESS`, `DATA_EXPORT`, `PLATFORM_ADMIN`, `CAPTION_SOURCE_ACCESS`,
  `VIDEO_MODERATION`, `WORKER_ACCESS`. A use case behind a permission that `SecurityAuditInventoryTest` does not
  list as everyday work must carry `@SecurityAudited`.

## Verification notes

`AspectOrderingTest` once saw an extra `lock.release`: scheduled jobs of its context (the media purge takes a lock at startup) journaled into its recording collaborators; the journal now records the test's own thread only.

## Accepted limit

**The class figures can be differenced** (accepted by the owner, 2026-12-28). With 4 or more students who have
lesson cards, a teacher who reads the figures, removes one student and reads again learns that student's due cards
and whether they were active, never their ratings. Observed: `students 4, cardsDue 5, activeStudents 1` then
`students 3, cardsDue 3, activeStudents 0`. Accepted because the teacher has to remove the student to see it, and
what shows is minor. The minimum of 3 covers the size of a group, not two groups compared.
