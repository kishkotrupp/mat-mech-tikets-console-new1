package org.kishkotrupp;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

public class ExamResultService {
    private final ExamResultStorage storage;

    public ExamResultService(ExamResultStorage storage) {
        this.storage = storage;
    }

    public void recordResult(long userId, String subject, LocalDate examDate, int grade) {
        ExamResult result = new ExamResult(userId, subject, examDate, grade);
        storage.saveResult(result);
    }

    public double getAverageGrade(String subject) {
        List<ExamResult> results = storage.getResultsBySubject(subject);
        if (results.isEmpty()) {
            return 0.0;
        }
        int sum = 0;
        for (ExamResult r : results) {
            sum += r.getGrade();
        }
        return (double) sum / results.size();
    }

    public int getVotersCount(String subject) {
        return storage.getResultsBySubject(subject).size();
    }

    public String formatSubjectStats(String subject) {
        int count = getVotersCount(subject);
        if (count == 0) {
            return "Пока нет оценок по предмету «" + subject + "»";
        }
        double avg = getAverageGrade(subject);
        return String.format(Locale.US, "📊 Средний балл по предмету «%s»: ★ %.2f (оценили: %d чел.)", subject, avg, count);
    }

    public List<ExamResult> getUserResults(long userId) {
        return storage.getUserResults(userId);
    }
}
