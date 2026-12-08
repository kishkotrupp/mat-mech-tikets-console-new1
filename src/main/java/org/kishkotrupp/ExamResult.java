package org.kishkotrupp;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class ExamResult extends BaseExam {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private final long userId;
    private final int grade;

    public ExamResult(long userId, String subject, LocalDate examDate, int grade) {
        super(subject, examDate);
        if (grade < 2 || grade > 5) {
            throw new IllegalArgumentException("Оценка за экзамен должна быть от 2 до 5");
        }
        this.userId = userId;
        this.grade = grade;
    }

    public long getUserId() {
        return userId;
    }

    public int getGrade() {
        return grade;
    }

    @Override
    public String formatReminder(LocalDate currentDate) {
        String dateStr = examDate.format(FORMATTER);
        String emoji = switch (grade) {
            case 5 -> "🏆";
            case 4 -> "👍";
            case 3 -> "😐";
            default -> "💀";
        };

        return "• " + subject + " (" + dateStr + "): " + grade + " " + emoji;
    }
}
