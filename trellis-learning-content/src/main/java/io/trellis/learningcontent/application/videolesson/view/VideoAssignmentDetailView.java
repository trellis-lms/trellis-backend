package io.trellis.learningcontent.application.videolesson.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * @param content the revision the assignment pins
 * @param sentences every key sentence in video order, over the assigned students
 * @param weakCueIndexes the sentences to teach again, worst first
 * @param reminders oldest first
 * @param rosterCounts the totals of the students, who come a page at a time on their own route
 */
public record VideoAssignmentDetailView(
    @NotNull VideoAssignmentView summary,
    @NotNull LessonContentView content,
    @NotNull RosterCountsView rosterCounts,
    @NotNull List<SentenceFiguresView> sentences,
    @NotNull List<Integer> weakCueIndexes,
    @NotNull List<AssignmentReminderView> reminders) {}
