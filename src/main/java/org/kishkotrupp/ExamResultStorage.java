package org.kishkotrupp;

import java.util.List;
import java.util.Set;

public interface ExamResultStorage {
    void saveResult(ExamResult result);
    List<ExamResult> getResultsBySubject(String subject);
    List<ExamResult> getUserResults(long userId);
    List<ExamResult> getAllResults();
    Set<Long> getAllUserIds();
}
