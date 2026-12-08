package org.kishkotrupp;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class ExamServiceTest {
    ExamStorage mockStorage;
    ExamService examService;

    @BeforeEach
    void setUp() {
        mockStorage = mock(ExamStorage.class);
        examService = new ExamService(mockStorage);
    }

    @Test
    void addExamsFromText_ParsesValidLines() {
        String text = "Матан - 15.06.2026\nФизика - 20.06.2026\nОшибка";
        int added = examService.addExamsFromText(1L, text);

        assertEquals(2, added);
        verify(mockStorage).saveExam(new UserExam(1L, "Матан", LocalDate.of(2026, 6, 15)));
    }

    @Test
    void getNearestExam_ReturnsEarliestDate() {
        LocalDate today = LocalDate.of(2026, 1, 1);
        when(mockStorage.getUserExams(1L)).thenReturn(List.of(
                new UserExam(1L, "Дальний", LocalDate.of(2026, 6, 20)),
                new UserExam(1L, "Ближний", LocalDate.of(2026, 6, 15))
        ));

        Optional<UserExam> nearest = examService.getNearestExam(1L, today);
        assertTrue(nearest.isPresent());
        assertEquals("Ближний", nearest.get().getSubject());
    }


}