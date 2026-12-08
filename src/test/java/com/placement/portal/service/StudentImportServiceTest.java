package com.placement.portal.service;

import com.placement.portal.entity.Student;
import com.placement.portal.repository.StudentRepository;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentImportServiceTest {

    @Mock
    private StudentRepository studentRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AuditService auditService;

    private StudentImportService service;

    @BeforeEach
    void setUp() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        service = new StudentImportService(studentRepository, new BCryptPasswordEncoder(4), validator,
                notificationService, auditService);
    }

    @Test
    void matchesDepartmentsByNameOrShortForm() {
        assertEquals("Computer Science Engineering", StudentImportService.department("cse"));
        assertEquals("Information Technology", StudentImportService.department("information technology"));
        assertEquals("Electronics and Communication", StudentImportService.department("E.C.E"));
        assertEquals(null, StudentImportService.department("Astrology"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void sampleFileImportsWithHashedPasswordsAndEmails() {
        when(studentRepository.existsByEmail(anyString())).thenReturn(false);
        when(studentRepository.existsByRollNumber(anyString())).thenReturn(false);

        StudentImportService.Report report = service.importCsv(StudentImportService.sampleCsv());

        assertTrue(report.ok(), () -> report.errors().toString());
        assertEquals(2, report.created());
        ArgumentCaptor<Iterable<Student>> saved = ArgumentCaptor.forClass(Iterable.class);
        verify(studentRepository).saveAll(saved.capture());
        List<Student> students = new ArrayList<>();
        saved.getValue().forEach(students::add);
        assertEquals("Computer Science Engineering", students.get(0).getDepartment());
        assertEquals("Java, Spring Boot, SQL", students.get(0).getSkills());
        assertTrue(students.get(0).getPassword().startsWith("$2"), "password is stored hashed");
        ArgumentCaptor<String> password = ArgumentCaptor.forClass(String.class);
        verify(notificationService, times(2)).studentAccountCreated(any(), password.capture());
        assertNotEquals(students.get(0).getPassword(), password.getAllValues().get(0), "email has the plain one");
    }

    @Test
    void anyBadRowMeansNothingIsImported() {
        when(studentRepository.existsByEmail(anyString())).thenReturn(false);
        when(studentRepository.existsByRollNumber("21IT009")).thenReturn(true);
        when(studentRepository.existsByRollNumber("22CSE101")).thenReturn(false);
        String csv = "name,email,rollNumber,phone,department,cgpa\n"
                + "Asha,asha@example.edu,22CSE101,9876500001,CSE,8.4\n"
                + "Ravi,asha@example.edu,21IT009,12345,Astrology,eleven\n";

        StudentImportService.Report report = service.importCsv(csv);

        assertEquals(0, report.created());
        assertEquals(1, report.errors().size());
        StudentImportService.RowError error = report.errors().get(0);
        assertEquals(3, error.line());
        assertTrue(error.message().contains("appears twice"), error.message());
        assertTrue(error.message().contains("already registered"), error.message());
        assertTrue(error.message().contains("unknown department"), error.message());
        assertTrue(error.message().contains("not a number"), error.message());
        assertTrue(error.message().contains("10 digits"), error.message());
        verify(studentRepository, never()).saveAll(any());
        verify(notificationService, never()).studentAccountCreated(any(), anyString());
    }

    @Test
    void missingColumnsAreReported() {
        StudentImportService.Report report = service.importCsv("name,email\nAsha,asha@example.edu\n");
        assertEquals(1, report.errors().size());
        assertTrue(report.errors().get(0).message().contains("cgpa"));
    }
}
