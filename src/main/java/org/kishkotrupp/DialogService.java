package org.kishkotrupp;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileAlreadyExistsException;
import java.util.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ConcurrentHashMap;

public class DialogService {

    private static final int MAX_NAME_LEN = 20;
    private static final long MAX_UPLOAD_BYTES = 20L * 1024* 1024;
    private static final Set<String> ALLOWED_EXT = Set.of("pdf", "doc", "docx", "txt");

    private static final String WELCOME =
            "Привет! Я бот для подготовки к экзаменам на матмехе!\n" +
                    "Выбери предмет, потом автора — я покажу билеты.\n" +
                    "Напиши /help для справки.";
    private static final String HELP_TEXT =
            "=== СПРАВКА ===\n" +
                    "1) /start — показать список предметов.\n" +
                    "2) Выбери предмет — увидишь авторов.\n" +
                    "3) Выбери автора — получишь файл и сможешь поставить оценку.\n" +
                    "4) «Назад» возвращает к списку предметов.\n" +
                    "5) В Telegram можно добавить файл: отправь его как документ, " +
                    "в подписи напиши название предмета. " +
                    "Макс. 20 МБ, имя до " + MAX_NAME_LEN + " символов, форматы: pdf, doc, docx, txt";

    private final TicketManager ticketManager;
    private final Messenger messenger;
    private final LectureService lectureService;
    private final ExamService examService;
    private static final Set<Long> WAITING_FOR_EXAMS = ConcurrentHashMap.newKeySet();
    private static final Map<Long, String> WAITING_FOR_NEW_DATE = new ConcurrentHashMap<>();
    private final ExamResultService examResultService;
    private static final Set<Long> WAITING_FOR_GRADE = ConcurrentHashMap.newKeySet();


    public DialogService(TicketManager ticketManager, Messenger messenger, LectureService lectureService, ExamService examService, ExamResultService examResultService) {
        this.ticketManager = ticketManager;
        this.messenger = messenger;
        this.lectureService = lectureService;
        this.examService = examService;
        this.examResultService = examResultService;
    }


    public void handle(long userId, String command) {
        command = command.trim();

        if (handleWaitingState(userId, command)) {
            return;
        }

        if (command.startsWith("lect:")) {
            String sourceName = command.substring("lect:".length());
            showLecturesFromSource(sourceName);
            return;
        }
        
        Command cmd = Command.fromString(command);

        if (cmd == null) {
            messenger.sendText("Неизвестная команда: «" + command + "». Напиши /start для выхода в меню или /help для справки.");
            return;
        }

        // Извлекаем "полезную нагрузку" (например, "Иван" из "subj:Иван")
        String payload = command.substring(cmd.getValue().length());

        switch (cmd) {
            case START, LIST -> {
                messenger.sendText(WELCOME);
                showMainMenu();
            }
            case HELP -> messenger.sendText(HELP_TEXT);
            case BACK -> showMainMenu();
            case MENU_TICKETS -> showSubjects();
            case MENU_LECTURES -> showLectureSources();
            case SUBJ -> showAuthors(payload);
            case FILE -> openFile(payload);
            case RATE -> rate(userId, payload);
            case SESSION -> {
                WAITING_FOR_EXAMS.remove(userId);
                showSessionMenu(userId);
            }
            case ADD_EXAM -> handleAddExam(userId, payload);
            case CLEAR_EXAMS -> handleClearExams(userId);
            case EDIT_EXAMS -> showEditExamsMenu(userId);
            case DELETE_EXAM -> handleDeleteExam(userId, payload);
            case EDIT_EXAM_MENU -> showExamActionsMenu(userId, payload);
            case EDIT_EXAM_DATE -> handleEditExamDate(userId, payload);
            case ADD_RESULT -> handleAddResult(userId);
            case STATS -> showOverallStats(userId);
        }
    }

    private void handleAddResult(long userId) {
        WAITING_FOR_GRADE.add(userId);
        messenger.sendText("✍️ Введи предмет и свою оценку через дефис (например: Матан - 5).\nОценка должна быть от 2 до 5.");
    }

    private void showOverallStats(long userId) {
        //LocalDate.MIN, чтобы достать вообще все экзамены из его истории
        List<String> userSubjects = examResultService.getUserResults(userId)
                .stream()
                .map(ExamResult::getSubject)
                .distinct()
                .toList();

        String stats = examResultService.getOverallStats(userSubjects);
        List<ExamResult> userResults = examResultService.getUserResults(userId);
        StringBuilder personalStats = new StringBuilder("⭕ Твои результаты:\n\n");

        if (userResults.isEmpty()) {
            personalStats.append("У тебя пока нет сохраненных оценок.");
        } else {
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd.MM.yyyy");
            for (ExamResult res : userResults) {
                personalStats.append("• ").append(res.getSubject())
                        .append(" (").append(res.getExamDate().format(fmt)).append("): ")
                        .append(res.getGrade()).append("\n");
            }
        }

        messenger.sendText(personalStats.toString() + stats );
    }

    private void handleEditExamDate(long userId, String payload) {
        int lastColon = payload.lastIndexOf(':');
        if (lastColon != -1) {
            String subject = payload.substring(0, lastColon);
            String oldDateStr = payload.substring(lastColon + 1);

            // Запоминаем, что мы ждем дату именно для этого экзамена
            WAITING_FOR_NEW_DATE.put(userId, subject + ";" + oldDateStr);

            messenger.sendText("✏️ Введи новую дату для экзамена «" + subject + "» в формате ДД.ММ.ГГГГ (например, 20.06.2026):");
        }
    }

    private void handleDeleteExam(long userId, String payload) {
        //"Матан:2026-06-15"
        int lastColon = payload.lastIndexOf(':');
        if (lastColon != -1) {
            String subject = payload.substring(0, lastColon);
            String dateStr = payload.substring(lastColon + 1);

            try {
                LocalDate date = LocalDate.parse(dateStr);
                examService.deleteExam(userId, subject, date);
                messenger.sendText("✅ Экзамен «" + subject + "» удален.");
            } catch (Exception e) {
                messenger.sendText("❌ Ошибка при удалении экзамена.");
            }
        }

        showEditExamsMenu(userId);
    }

    private void handleClearExams(long userId){
        WAITING_FOR_EXAMS.remove(userId);
        examService.clearSchedule(userId);
        messenger.sendText("🗑 Расписание сессии очищено.");
        showSessionMenu(userId);
    }

    private void handleAddExam(long userId, String payload){
        String inlinePayload = payload.trim();
        if (!inlinePayload.isEmpty()) {
            int added = examService.addExamsFromText(userId, inlinePayload);
            messenger.sendText(added > 0
                    ? "✅ Добавлено экзаменов: " + added
                    : "❌ Неверный формат. Пример: /add_exam Матан - 15.06.2026");
            showSessionMenu(userId);
        } else {
            WAITING_FOR_EXAMS.add(userId);
            messenger.sendText("✍️ Отправь список экзаменов (каждый с новой строки) в формате:\n" +
                    "Предмет - ДД.ММ.ГГГГ\n\n" +
                    "Пример:\nМатематический анализ - 12.06.2026\nДискретная математика - 18.06.2026");
        }
    }

    private boolean handleWaitingState(long userId, String command) {
            // --- НОВОЕ: Ожидание ввода новой даты ---
            if (WAITING_FOR_NEW_DATE.containsKey(userId)) {
                String context = WAITING_FOR_NEW_DATE.remove(userId);
                String[] parts = context.split(";");
                String subject = parts[0];
                String oldDateStr = parts[1];

                try {
                    DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd.MM.yyyy");
                    LocalDate newDate = LocalDate.parse(command, fmt);

                    examService.updateExamDate(userId, subject, LocalDate.parse(oldDateStr), newDate);
                    messenger.sendText("✅ Дата экзамена «" + subject + "» изменена на " + command);
                } catch (Exception e) {
                    messenger.sendText("❌ Неверный формат. Введи дату как ДД.ММ.ГГГГ (например, 20.06.2026).");
                }
                showSessionMenu(userId);
                return true;
            }
        if (WAITING_FOR_EXAMS.contains(userId) && !command.startsWith("/")) {
            WAITING_FOR_EXAMS.remove(userId);
            int added = examService.addExamsFromText(userId, command);
            if (added > 0) {
                messenger.sendText("✅ Добавлено экзаменов: " + added);
                showSessionMenu(userId);
            } else {
                messenger.sendText("❌ Не удалось распознать ни одной строки.\n" +
                        "Используй формат: Предмет - ДД.ММ.ГГГГ\n" +
                        "Например:\nМатан - 15.06.2026\nФизика - 20.06.2026");
            }
            return true;
        }

        if (WAITING_FOR_GRADE.contains(userId)) {
            WAITING_FOR_GRADE.remove(userId);
            try {
                // формат Предмет - Оценка
                String[] parts = command.split("-");
                String subject = parts[0].trim();
                int grade = Integer.parseInt(parts[1].trim());

                Optional<UserExam> scheduleExam = examService.getAllUpcomingExams(userId, LocalDate.MIN)
                        .stream()
                        .filter(e -> e.getSubject().equalsIgnoreCase(subject))
                        .findFirst();

                // Если нашли в расписании — берем его дату, иначе ставим сегодня
                LocalDate examDate = scheduleExam.map(BaseExam::getExamDate).orElse(LocalDate.now());
                String actualSubject = scheduleExam.map(BaseExam::getSubject).orElse(subject);

                examResultService.recordResult(userId, actualSubject, examDate, grade);
                messenger.sendText("✅ Оценка " + grade + " по предмету «" + subject + "» сохранена!");
            } catch (Exception e) {
                messenger.sendText("❌ Неверный формат. Напиши: Предмет - Оценка (например: Матан - 5)");
            }
            return true;
        }
        return false;
    }

    private void showSessionMenu(long userId) {
        LocalDate today = LocalDate.now();
        List<UserExam> upcoming = examService.getAllUpcomingExams(userId, today);

        StringBuilder sb = new StringBuilder("📅 Расписание сессии:\n\n");
        if (upcoming.isEmpty()) {
            sb.append("Предстоящих экзаменов пока нет.");
        } else {
            // Фокус на ближайшем экзамене
            sb.append(upcoming.get(0).formatReminder(today)).append("\n\n");
            sb.append("Все предстоящие экзамены:\n");
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd.MM.yyyy");
            for (UserExam exam : upcoming) {
                sb.append("• ").append(exam.getSubject())
                        .append(" — ").append(exam.getExamDate().format(fmt))
                        .append(" (через ").append(exam.daysUntil(today)).append(" дн.)\n");
            }
        }

        messenger.sendMenu(
                sb.toString(),
                List.of("➕ Добавить экзамены", "✏️ Редактировать", "🗑 Очистить", "🔙 В главное меню","📝 Добавить оценку", "📊 Статистика"),
                List.of(
                        "/add_exam",
                        Command.EDIT_EXAMS.getValue(),
                        "/clear_exams",
                        "/start",
                        Command.ADD_RESULT.getValue(),
                        Command.STATS.getValue()),
                2);
    }

    private void showEditExamsMenu(long userId) {
        LocalDate today = LocalDate.now();
        List<UserExam> upcoming = examService.getAllUpcomingExams(userId, today);

        if (upcoming.isEmpty()) {
            messenger.sendText("У тебя нет предстоящих экзаменов для редактирования.");
            showSessionMenu(userId);
            return;
        }

        List<String> labels = new ArrayList<>();
        List<String> commands = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd.MM.yyyy");

        for (UserExam exam : upcoming) {
            labels.add(exam.getSubject() + " (" + exam.getExamDate().format(fmt) + ")");
            commands.add(Command.EDIT_EXAM_MENU.getValue() + exam.getSubject() + ":" + exam.getExamDate());
        }

        labels.add("⬅️ Назад");
        commands.add(Command.SESSION.getValue());

        messenger.sendMenu("Выбери экзамен для редактирования:", labels, commands, 1);
    }

    private void showExamActionsMenu(long userId, String payload) {
        int lastColon = payload.lastIndexOf(':');
        if (lastColon == -1) return;

        String subject = payload.substring(0, lastColon);
        String dateStr = payload.substring(lastColon + 1);

        java.time.LocalDate date = java.time.LocalDate.parse(dateStr);
        java.time.format.DateTimeFormatter fmt = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");

        List<String> labels = List.of("✏️ Изменить дату", "❌ Удалить экзамен");
        List<String> commands = List.of(
                Command.EDIT_EXAM_DATE.getValue() + subject + ":" + dateStr,
                Command.DELETE_EXAM.getValue() + subject + ":" + dateStr
        );

        messenger.sendMenu(
                "Что сделать с экзаменом «" + subject + "» (" + date.format(fmt) + ")?",
                labels,
                commands,
                1
        );
    }


    private void showLectureSources() {
        List<LectureSource> sources = lectureService.getAvailableSources();

        List<String> labels = new ArrayList<>();
        List<String> commands = new ArrayList<>();

        for (LectureSource source : sources) {
            labels.add(source.getSourceName());
            // Используем префикс "lect:" + название сайта для callback-кнопки
            commands.add("lect:" + source.getSourceName());
        }

        labels.add("⬅️ Назад");
        commands.add(Command.BACK.getValue());

        messenger.sendMenu("Выбери источник лекций:", labels, commands, 1);
    }

    private void showLecturesFromSource(String sourceName) {
        messenger.sendText("Загружаю лекции... Пожалуйста, подожди.");

        List<LectureMeta> lectures = lectureService.fetchLecturesForSource(sourceName);

        if (lectures.isEmpty()) {
            messenger.sendText("Не удалось загрузить лекции. Попробуй позже.");
        } else {
            messenger.sendLectures(lectures);
        }
    }

    private void showMainMenu() {
        List<String> labels = List.of("Просмотр билетов", "Просмотр лекций", "Расписание сессии");
        List<String> commands = List.of(Command.MENU_TICKETS.getValue(), Command.MENU_LECTURES.getValue(), Command.SESSION.getValue());
        messenger.sendMenu("Что хочешь посмотреть?", labels, commands, 1);
    }

    private void showSubjects() {
        List<String> subjects = ticketManager.listSubjects();

        if (subjects.isEmpty()) {
            messenger.sendText("Папка subjects/ пуста — предметов нет.");
            return;
        }

        List<String> labels = new ArrayList<>();
        List<String> commands = new ArrayList<>();
        for (String subject : subjects) {
            labels.add(subject);
            commands.add(Command.SUBJ.getValue() + subject);
        }
        messenger.sendMenu("Выбери предмет:", labels, commands, 1);
    }

    private void showAuthors(String subject){
        List<String> authors = ticketManager.listAuthors(subject);
        if (authors.isEmpty()) {
            messenger.sendText("В предмете " + subject + " нет файлов.");
            return;
        }

        List<String> labels = new ArrayList<>();
        List<String> commands = new ArrayList<>();

        for (String author : authors) {
            if (messenger.supportsFile(author)) {
                double middleRating = ticketManager.getMiddleRating(subject, author);
                int countPeople = ticketManager.getRatingCountPeople(subject, author);
                String ratingStr = (countPeople > 0) ? String.format(Locale.US," ★%.1f (%d)", middleRating, countPeople) : "  ";

                String label = author + ratingStr;
                labels.add(label);
                commands.add(Command.FILE.getValue() + subject + ":" + author);
            }
        }

        labels.add("⬅️ Назад");
        commands.add(Command.BACK.getValue());


        messenger.sendMenu("Авторы по предмету ", labels, commands, 1);
    }

    private void showRatingMenu(String subject, String author) {
        List<String> labels = new ArrayList<>();
        List<String> commands = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            labels.add(String.valueOf(i));
            commands.add(Command.RATE.getValue() + subject + ":" + author + ":" + i);
        }
        labels.add("Пропустить");
        commands.add(Command.BACK.getValue());

        messenger.sendMenu("Оцени автора " + author + " от 1 до 10:", labels, commands, 5);
    }

    private void rate(long userId, String payload) {
        // payload = "предмет:автор:оценка"
        int first = payload.indexOf(':');
        int last = payload.lastIndexOf(':');

        String subject = payload.substring(0, first);
        String author = payload.substring(first + 1, last);

        int score;
        try {
            score = Integer.parseInt(payload.substring(last + 1));
        } catch (NumberFormatException e) {
            messenger.sendText("Оценка должна быть числом от 1 до 10!");
            return;
        }
        if (score < 1 || score > 10) {
            messenger.sendText("Оценка должна быть от 1 до 10!");
            return;
        }

        ticketManager.saveRating(subject, author, userId, score);
        messenger.sendText("Оценка сохранена!");
        showSubjects();
    }

    private void openFile(String payload){
        int sep = payload.indexOf(':');
        String subject = payload.substring(0, sep);
        String author = payload.substring(sep + 1);

        File file = ticketManager.getFile(subject, author);
        if (file == null) {
            messenger.sendText("Файл не найден: " + author);
            return;
        }
        messenger.sendFile(subject + " / " + author, file);
        showRatingMenu(subject, author);
    }

    public boolean checkUpload(String subject, String fileName, long size) {
        if (subject == null || subject.isBlank()) {
            messenger.sendText("Напиши название предмета в подписи файла");
            return false;
        }
        subject = subject.trim();

        if (!ticketManager.listSubjects().contains(subject)) {
            messenger.sendText("Предмета «" + subject + "» нет. Доступные: "
                    + String.join(", ", ticketManager.listSubjects()));
            return false;
        }
        if (fileName == null || fileName.length() > MAX_NAME_LEN) {
            messenger.sendText("Имя файла должно быть не длиннее " + MAX_NAME_LEN + " символов.");
            return false;
        }
        int dot = fileName.lastIndexOf('.');
        String ext = dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase();
        if (!ALLOWED_EXT.contains(ext)) {
            messenger.sendText("Формат не подходит. Разрешены: " + String.join(", ", ALLOWED_EXT));
            return false;
        }
        if (size > MAX_UPLOAD_BYTES) {
            messenger.sendText("Файл больше 20 МБ.");
            return false;
        }
        return true;
    }

    public void saveUpload(String subject, String fileName, InputStream data) {
        subject = subject.trim();
        try {
            ticketManager.saveFile(subject, fileName, data);
        } catch (FileAlreadyExistsException e) {
            messenger.sendText("Файл с таким именем уже есть. Переименуй и отправь снова.");
            return;
        } catch (IOException e) {
            e.printStackTrace();
            messenger.sendText("Не получилось сохранить файл.");
            return;
        }
        messenger.sendText("Готово! Файл «" + fileName + "» добавлен в «" + subject + "».");
        showSubjects();
    }
}
