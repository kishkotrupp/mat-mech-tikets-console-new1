package org.kishkotrupp;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class UserExam extends BaseExam {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private final long userId;

    public UserExam(long userId, String subject, LocalDate examDate) {
        super(subject, examDate);
        this.userId = userId;
    }

    public long getUserId() {
        return userId;
    }
    @Override
    public String formatReminder(LocalDate currentDate) {
        long days = daysUntil(currentDate);
        String dateStr = examDate.format(FORMATTER);

        if (days == 0) {
            return "🔥 Сегодня экзамен по предмету «" + subject + "» (" + dateStr + ")! Ни пуха ни пера!";
        } else if (days == 1) {
            return "⏰ Напоминание: уже завтра (" + dateStr + ") экзамен по предмету «" + subject + "»!";
        } else {
            return "📅 Ближайший экзамен: «" + subject + "» (" + dateStr + "). Осталось дней: " + days + ".";
        }
    }


    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UserExam userExam = (UserExam) o;
        return userId == userExam.userId &&
                Objects.equals(subject, userExam.subject) &&
                Objects.equals(examDate, userExam.examDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, subject, examDate);
    }
}
