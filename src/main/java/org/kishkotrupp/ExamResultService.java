package org.kishkotrupp;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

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

    public String getOverallStats(List<String> userSubjects) {
        List<ExamResult> all = storage.getAllResults();
        if (all.isEmpty() || userSubjects == null || userSubjects.isEmpty()) {
            return "📊 Пока никто не добавил ни одной оценки.";
        }

        // Приводим предметы к нижнему регистру
        Set<String> allowed = userSubjects.stream()
                .map(s -> s.trim().toLowerCase())
                .collect(Collectors.toSet());

        // Группируем по предмету (используем TreeMap, чтобы предметы шли по алфавиту)
        Map<String, List<ExamResult>> bySubject = new TreeMap<>();
        for (ExamResult r : all) {
            if (allowed.contains(r.getSubject().trim().toLowerCase())) {
                String subject = r.getSubject().trim();
                bySubject.computeIfAbsent(subject, k -> new ArrayList<>()).add(r);
            }
        }

        if (bySubject.isEmpty()) {
            return "📊 По твоим предметам пока нет оценок от других студентов.";
        }

        StringBuilder sb = new StringBuilder("\n⭕ Общая статистика по предметам:\n\n");

        for (Map.Entry<String, List<ExamResult>> entry : bySubject.entrySet()) {
            String subject = entry.getKey();
            List<ExamResult> results = entry.getValue();

            double sum = 0;
            for (ExamResult r : results) {
                sum += r.getGrade();
            }
            double avg = sum / results.size();

            sb.append("• ").append(subject).append(": ★ ")
                    .append(String.format(Locale.US, "%.2f", avg))
                    .append(" (").append(results.size()).append(" чел.)\n");
        }
        return sb.toString();
    }

    public String getMonthlySummary(long userId) {
        LocalDate now = LocalDate.now();
        List<ExamResult> userResults = storage.getUserResults(userId);

        // Оставляем только оценки за текущий месяц и год
        List<ExamResult> monthlyResults = userResults.stream()
                .filter(r -> r.getExamDate().getMonth() == now.getMonth() &&
                        r.getExamDate().getYear() == now.getYear())
                .toList();

        if (monthlyResults.isEmpty()) {
            return null; // Нет экзаменов в этом месяце — нечего показывать
        }

        StringBuilder sb = new StringBuilder("🎓 *Твои успехи за этот месяц:*\n\n");
        int sum = 0;

        for (ExamResult r : monthlyResults) {
            // используем наконец то метод
            sb.append(r.formatReminder(now)).append("\n");
            sum += r.getGrade();
        }

        double avg = (double) sum / monthlyResults.size();
        sb.append("\nСредний балл: *").append(String.format(Locale.US, "%.2f", avg)).append("*.\n");
        sb.append("Так держать! 🚀");

        return sb.toString();
    }

    public Set<Long> getAllUserIds() {
        return storage.getAllUserIds();
    }
}
