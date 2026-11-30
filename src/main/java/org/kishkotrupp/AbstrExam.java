package org.kishkotrupp;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public abstract class AbstrExam {
    protected final String subject;
    protected final LocalDate examDate;

    protected AbstrExam(String subject, LocalDate examDate) {
        this.subject = subject;
        this.examDate = examDate;
    }

    public String getSubject() {
        return subject;
    }

    public LocalDate getExamDate() {
        return examDate;
    }

    public boolean isUpcoming(LocalDate currentDate) {
        return !examDate.isBefore(currentDate);
    }

    public long daysUntil(LocalDate currentDate) {
        return ChronoUnit.DAYS.between(currentDate, examDate);
    }

    public abstract String formatReminder(LocalDate currentDate);
}
