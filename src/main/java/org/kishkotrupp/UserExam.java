package org.kishkotrupp;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class UserExam extends AbstrExam {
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
}
