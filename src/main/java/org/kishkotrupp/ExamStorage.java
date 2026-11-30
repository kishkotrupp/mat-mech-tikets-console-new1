package org.kishkotrupp;
import java.util.List;
import java.util.Set;
public interface ExamStorage {
    void saveExam(UserExam exam);
    List<UserExam> getUserExams(long userId);
    Set<Long> getAllUserIds();
    void clearUserExams(long userId);
}
