package org.kishkotrupp;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class ExamService {
    private static final DateTimeFormatter INPUT_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private final ExamStorage storage;

    public ExamService(ExamStorage storage) {
        this.storage = storage;
    }

    /*
     Парсит строки вида:
     Матан - 15.06.2026
     Физика - 20.06.2026
     */
    public int addExamsFromText(long userId, String rawText) {
        int addedCount = 0;
        String[] lines = rawText.split("\\R");

        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;

            int separatorIdx = trimmed.lastIndexOf('-');
            if (separatorIdx == -1) continue;

            String subject = trimmed.substring(0, separatorIdx).trim();
            String dateStr = trimmed.substring(separatorIdx + 1).trim();

            if (subject.isEmpty()) continue;

            try {
                LocalDate date = LocalDate.parse(dateStr, INPUT_FORMAT);
                storage.saveExam(new UserExam(userId, subject, date));
                addedCount++;
            } catch (DateTimeParseException ignored) {
                // Пропускаем некорректную строку
            }
        }
        return addedCount;
    }

    public Optional<UserExam> getNearestExam(long userId, LocalDate today) {
        return storage.getUserExams(userId).stream()
                .filter(exam -> exam.isUpcoming(today))
                .min(Comparator.comparing(UserExam::getExamDate));
    }

    public List<UserExam> getAllUpcomingExams(long userId, LocalDate today) {
        return storage.getUserExams(userId).stream()
                .filter(exam -> exam.isUpcoming(today))
                .sorted(Comparator.comparing(UserExam::getExamDate))
                .toList();
    }

    public Set<Long> getAllUsersWithExams() {
        return storage.getAllUserIds();
    }

    public void clearSchedule(long userId) {
        storage.clearUserExams(userId);
    }

    public void deleteExam(long userId, String subject, LocalDate date) {
        storage.deleteExam(userId, subject, date.toString());
    }

    public void updateExamDate(long userId, String subject, java.time.LocalDate oldDate, java.time.LocalDate newDate) {
        storage.updateExamDate(userId, subject, oldDate.toString(), newDate.toString());
    }
}
