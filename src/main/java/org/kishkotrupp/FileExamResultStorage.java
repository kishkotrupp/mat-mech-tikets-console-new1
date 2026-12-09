package org.kishkotrupp;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class FileExamResultStorage implements ExamResultStorage {
    private final Path filePath = Paths.get("exam_results.txt");

    @Override
    public synchronized void saveResult(ExamResult newResult) {
        List<ExamResult> all = readAll();
        List<ExamResult> updated = new ArrayList<>();

        String targetSubject = newResult.getSubject().trim().toLowerCase();

        for (ExamResult existing : all) {
            boolean sameUser = existing.getUserId() == newResult.getUserId();
            boolean sameSubject = existing.getSubject().trim().toLowerCase().equals(targetSubject);
            if (!(sameUser && sameSubject)) {
                updated.add(existing);
            }
        }
        updated.add(newResult);
        writeAll(updated);
    }

    @Override
    public synchronized List<ExamResult> getResultsBySubject(String subject) {
        List<ExamResult> result = new ArrayList<>();
        if (subject == null) return result;

        String target = subject.trim().toLowerCase();
        for (ExamResult item : readAll()) {
            if (item.getSubject().trim().toLowerCase().equals(target)) {
                result.add(item);
            }
        }
        return result;
    }

    @Override
    public synchronized List<ExamResult> getUserResults(long userId) {
        List<ExamResult> result = new ArrayList<>();
        for (ExamResult item : readAll()) {
            if (item.getUserId() == userId) {
                result.add(item);
            }
        }
        return result;
    }

    @Override
    public synchronized List<ExamResult> getAllResults() {
        return readAll();
    }

    private List<ExamResult> readAll() {
        List<ExamResult> list = new ArrayList<>();
        if (!Files.exists(filePath)) {
            return list;
        }
        try {
            LocalDate cutoffDate = LocalDate.now().minusMonths(2);
            boolean needsRewrite = false;

            List<String> lines = Files.readAllLines(filePath, StandardCharsets.UTF_8);
            for (String line : lines) {
                String[] parts = line.split(";", 4);
                if (parts.length == 4) {
                    LocalDate date = LocalDate.parse(parts[2].trim());

                    if (date.isBefore(cutoffDate)) {
                        needsRewrite = true;
                        continue;
                    }

                    long userId = Long.parseLong(parts[0].trim());
                    String subject = parts[1].trim();
                    int grade = Integer.parseInt(parts[3].trim());
                    list.add(new ExamResult(userId, subject, date, grade));
                }
                if (needsRewrite) {
                    writeAll(list);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    private void writeAll(List<ExamResult> results) {
        StringBuilder sb = new StringBuilder();
        for (ExamResult r : results) {
            String safeSubject = r.getSubject().replace(";", ",").trim();
            sb.append(r.getUserId())
                    .append(";")
                    .append(safeSubject)
                    .append(";")
                    .append(r.getExamDate())
                    .append(";")
                    .append(r.getGrade())
                    .append(System.lineSeparator());
        }
        try {
            Files.writeString(filePath, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public synchronized Set<Long> getAllUserIds() {
        Set<Long> ids = new HashSet<>();
        for (ExamResult r : readAll()) {
            ids.add(r.getUserId());
        }
        return ids;
    }
}
