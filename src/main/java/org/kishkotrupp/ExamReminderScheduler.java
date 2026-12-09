package org.kishkotrupp;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.LongFunction;

public class ExamReminderScheduler {
    private final ExamService examService;
    private final ExamResultService examResultService;
    private final LongFunction<Messenger> messengerFactory;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    public ExamReminderScheduler(ExamService examService, ExamResultService examResultService, LongFunction<Messenger> messengerFactory) {
        this.examService = examService;
        this.examResultService = examResultService;
        this.messengerFactory = messengerFactory;
    }

    public void startDailyAt(int hour, int minute) {
        long initialDelay = computeInitialDelaySeconds(hour, minute);
        long oneDaySeconds = TimeUnit.DAYS.toSeconds(1);

        scheduler.scheduleAtFixedRate(
                this::sendDailyReminders,
                initialDelay,
                oneDaySeconds,
                TimeUnit.SECONDS
        );
    }

    public void sendDailyReminders() {
        LocalDate today = LocalDate.now();
        for (Long userId : examService.getAllUsersWithExams()) {
            Optional<UserExam> nearest = examService.getNearestExam(userId, today);
            if (nearest.isPresent()) {
                Messenger messenger = messengerFactory.apply(userId);
                messenger.sendText(nearest.get().formatReminder(today));
            }
        }

        if (today.getDayOfMonth() == 1) {
            sendMonthlySummaries();
        }
    }

    private long computeInitialDelaySeconds(int targetHour, int targetMinute) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime nextRun = now.with(LocalTime.of(targetHour, targetMinute, 0));
        if (!nextRun.isAfter(now)) {
            nextRun = nextRun.plusDays(1);
        }
        return Duration.between(now, nextRun).getSeconds();
    }

    private void sendMonthlySummaries() {
        for (Long userId : examResultService.getAllUserIds()) {
            String summary = examResultService.getMonthlySummary(userId);
            if (summary != null) {
                Messenger messenger = messengerFactory.apply(userId);
                messenger.sendText(summary);
            }
        }
    }
}
