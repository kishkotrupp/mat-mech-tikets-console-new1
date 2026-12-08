package org.kishkotrupp;

import java.util.List;

public interface ExamResultStorage {
    void saveResult(ExamResult result);
    List<ExamResult> getResultsBySubject(String subject);
    List<ExamResult> getUserResults(long userId);
    List<ExamResult> getAllResults();
}
