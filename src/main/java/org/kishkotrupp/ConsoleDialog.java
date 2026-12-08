package org.kishkotrupp;
import java.time.LocalDate;
public class ConsoleDialog {
    private final TicketManager ticketManager;
    private final LectureService lectureService;
    private final IO io;
    private final ExamService examService;
    private static final long CONSOLE_USER_ID = 1L;
    private final ExamResultService examResultService;

    public ConsoleDialog(TicketManager ticketManager, IO io, LectureService lectureService, ExamService examService, ExamResultService examResultService){
        this.ticketManager = ticketManager;
        this.io = io;
        this.lectureService = lectureService;
        this.examService = examService;
        this.examResultService = examResultService;
    }

    public void run() {
        ConsoleMessenger messenger = new ConsoleMessenger(io);
        //LectureService lectureService = new LectureService();
        DialogService dialog = new DialogService(ticketManager, messenger, lectureService, examService, examResultService);

        LocalDate today = LocalDate.now();
        examService.getNearestExam(CONSOLE_USER_ID, today)
                .ifPresent(exam -> io.println(exam.formatReminder(today)));


        ExamReminderScheduler scheduler = new ExamReminderScheduler(
                examService,
                examResultService,
                userId -> messenger // Возвращаем консольный мессенджер
        );
        scheduler.startDailyAt(10, 0);

        io.println("Привет! Я бот. Введи /start для начала или /help для справки.");

        while (true) {
            String input = io.readLine();
            if (input == null) return; // Конец ввода

            input = input.trim();
            if (input.isEmpty()) continue;

            String commandToSend = messenger.getCallbackData(input);

            dialog.handle(CONSOLE_USER_ID, commandToSend);
        }
    }
}