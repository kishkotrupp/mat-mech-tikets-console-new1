package org.kishkotrupp;
import java.util.List;
import java.util.Set;
public interface ExamStorage {
    void saveExam(UserExam exam);
    List<UserExam> getUserExams(long userId);
    Set<Long> getAllUserIds();
    void clearUserExams(long userId);
    void deleteExam(long userId, String subject, String dateStr);
    void updateExamDate(long userId, String subject, String oldDateStr, String newDateStr);
}
