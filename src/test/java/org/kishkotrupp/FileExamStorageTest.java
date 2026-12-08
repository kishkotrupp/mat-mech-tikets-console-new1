package org.kishkotrupp;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

public class FileExamStorageTest {

    @TempDir
    Path tempDir;
    FileExamStorage storage;

    @BeforeEach
    void setUp() {
        storage = new FileExamStorage(tempDir.resolve("test_exams.txt").toString());
    }

    @Test
    void saveAndReadExams() {
        storage.saveExam(new UserExam(1L, "Матан", LocalDate.of(2026, 6, 15)));

        List<UserExam> exams = storage.getUserExams(1L);
        assertEquals(1, exams.size());
        assertEquals("Матан", exams.get(0).getSubject());
    }

    @Test
    void deleteExam_RemovesOnlyTarget() {
        storage.saveExam(new UserExam(1L, "Матан", LocalDate.of(2026, 6, 15)));
        storage.saveExam(new UserExam(1L, "Физика", LocalDate.of(2026, 6, 20)));

        storage.deleteExam(1L, "Матан", "2026-06-15");

        List<UserExam> exams = storage.getUserExams(1L);
        assertEquals(1, exams.size());
        assertEquals("Физика", exams.get(0).getSubject());
    }
}