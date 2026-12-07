package org.kishkotrupp;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class FileExamStorage implements ExamStorage {
    private final Path filePath;

    public FileExamStorage() {
        this("exams.txt");
    }

    public FileExamStorage(String fileName) {
        this.filePath = Paths.get(fileName);
    }

    @Override
    public synchronized void saveExam(UserExam exam) {
        String safeSubject = exam.getSubject().replace(";", ",").trim();
        String line = exam.getUserId() + ";" + safeSubject + ";" + exam.getExamDate() + System.lineSeparator();
        try {
            Files.writeString(
                    filePath,
                    line,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public synchronized List<UserExam> getUserExams(long userId) {
        List<UserExam> result = new ArrayList<>();
        for (UserExam exam : readAll()) {
            if (exam.getUserId() == userId) {
                result.add(exam);
            }
        }
        return result;
    }

    @Override
    public synchronized Set<Long> getAllUserIds() {
        Set<Long> ids = new HashSet<>();
        for (UserExam exam : readAll()) {
            ids.add(exam.getUserId());
        }
        return ids;
    }

    @Override
    public synchronized void clearUserExams(long userId) {
        List<UserExam> all = readAll();
        StringBuilder sb = new StringBuilder();
        for (UserExam exam : all) {
            if (exam.getUserId() != userId) {
                sb.append(exam.getUserId())
                        .append(";")
                        .append(exam.getSubject())
                        .append(";")
                        .append(exam.getExamDate())
                        .append(System.lineSeparator());
            }
        }
        try {
            Files.writeString(filePath, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private List<UserExam> readAll() {
        List<UserExam> list = new ArrayList<>();
        if (!Files.exists(filePath)) {
            return list;
        }
        try {
            List<String> lines = Files.readAllLines(filePath, StandardCharsets.UTF_8);
            for (String line : lines) {
                String[] parts = line.split(";", 3);
                if (parts.length == 3) {
                    long userId = Long.parseLong(parts[0].trim());
                    String subject = parts[1].trim();
                    LocalDate date = LocalDate.parse(parts[2].trim());
                    list.add(new UserExam(userId, subject, date));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public synchronized void deleteExam(long userId, String subject, String dateStr) {
        List<UserExam> all = readAll();
        StringBuilder sb = new StringBuilder();
        for (UserExam exam : all) {
            boolean isTarget = exam.getUserId() == userId
                    && exam.getSubject().equals(subject)
                    && exam.getExamDate().toString().equals(dateStr);

            if (!isTarget) {
                sb.append(exam.getUserId()).append(";")
                        .append(exam.getSubject()).append(";")
                        .append(exam.getExamDate()).append(System.lineSeparator());
            }
        }
        try {
            Files.writeString(filePath, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    @Override
    public synchronized void updateExamDate(long userId, String subject, String oldDateStr, String newDateStr) {
        List<UserExam> all = readAll();
        StringBuilder sb = new StringBuilder();
        for (UserExam exam : all) {
            boolean isTarget = exam.getUserId() == userId
                    && exam.getSubject().equals(subject)
                    && exam.getExamDate().toString().equals(oldDateStr);

            if (isTarget) {
                // аписываем новую дату
                sb.append(exam.getUserId()).append(";")
                        .append(exam.getSubject()).append(";")
                        .append(newDateStr).append(System.lineSeparator());
            } else {
                // оставляем как есть
                sb.append(exam.getUserId()).append(";")
                        .append(exam.getSubject()).append(";")
                        .append(exam.getExamDate()).append(System.lineSeparator());
            }
        }
        try {
            Files.writeString(filePath, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
