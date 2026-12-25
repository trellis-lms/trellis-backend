package io.trellis.assessment.api;

import java.util.List;
import java.util.Map;

/**
 * @param toGrade papers waiting for marking over all the teacher's rounds
 * @param live rounds that are scheduled or open
 * @param attentionTotal rounds with something to mark or release, or still running
 * @param attention the first of those: to mark, then running, then ready to release
 * @param toGradeByClass papers waiting for marking by the class of the student; a class without any
 *     is absent
 */
public record TeacherExamSummary(
    long toGrade,
    long live,
    long attentionTotal,
    List<HomeRound> attention,
    Map<Long, Long> toGradeByClass) {}
