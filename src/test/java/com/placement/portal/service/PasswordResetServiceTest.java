package com.placement.portal.service;

import com.placement.portal.entity.PasswordResetCode;
import com.placement.portal.entity.PasswordResetCode.AccountType;
import com.placement.portal.entity.Student;
import com.placement.portal.repository.PasswordResetCodeRepository;
import com.placement.portal.repository.RecruiterRepository;
import com.placement.portal.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    @Mock
    private PasswordResetCodeRepository codeRepository;
    @Mock
    private StudentRepository studentRepository;
    @Mock
    private RecruiterRepository recruiterRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AuditService auditService;

    // Low BCrypt strength keeps the tests fast
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private PasswordResetService service;
    private Student student;

    @BeforeEach
    void setUp() {
        service = new PasswordResetService(codeRepository, studentRepository, recruiterRepository, encoder,
                notificationService, auditService);
        student = new Student("21IT001", "Rahul", "rahul@student.com", "x", "9876543212", "IT", 7.5);
        student.setId(3L);
    }

    private PasswordResetCode savedCode(String code, LocalDateTime createdAt) {
        return new PasswordResetCode("rahul@student.com", AccountType.STUDENT, encoder.encode(code), createdAt,
                createdAt.plusMinutes(PasswordResetService.CODE_MINUTES));
    }

    @Test
    void unknownEmailGetsNoCodeAndNoHint() {
        when(studentRepository.findByEmail("nobody@x.com")).thenReturn(Optional.empty());

        service.requestCode(AccountType.STUDENT, " Nobody@X.com ");

        verify(codeRepository, never()).save(any());
        verify(notificationService, never()).passwordResetCode(anyString(), anyString(), anyString(), anyInt());
    }

    @Test
    void codeIsEmailedAndOnlyItsHashIsStored() {
        when(studentRepository.findByEmail("rahul@student.com")).thenReturn(Optional.of(student));
        when(codeRepository.findTopByEmailAndAccountTypeOrderByCreatedAtDesc("rahul@student.com", AccountType.STUDENT))
                .thenReturn(Optional.empty());

        service.requestCode(AccountType.STUDENT, "rahul@student.com");

        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        verify(notificationService).passwordResetCode(eq("rahul@student.com"), eq("Rahul"), code.capture(), anyInt());
        assertTrue(code.getValue().matches("\\d{6}"));
        ArgumentCaptor<PasswordResetCode> stored = ArgumentCaptor.forClass(PasswordResetCode.class);
        verify(codeRepository).save(stored.capture());
        assertTrue(encoder.matches(code.getValue(), stored.getValue().getCodeHash()));
    }

    @Test
    void noSecondCodeWithinAMinute() {
        when(studentRepository.findByEmail("rahul@student.com")).thenReturn(Optional.of(student));
        when(codeRepository.findTopByEmailAndAccountTypeOrderByCreatedAtDesc("rahul@student.com", AccountType.STUDENT))
                .thenReturn(Optional.of(savedCode("123456", LocalDateTime.now().minusSeconds(10))));

        service.requestCode(AccountType.STUDENT, "rahul@student.com");

        verify(notificationService, never()).passwordResetCode(anyString(), anyString(), anyString(), anyInt());
    }

    @Test
    void correctCodeChangesThePasswordOnce() {
        when(studentRepository.findByEmail("rahul@student.com")).thenReturn(Optional.of(student));
        when(codeRepository.findTopByEmailAndAccountTypeOrderByCreatedAtDesc("rahul@student.com", AccountType.STUDENT))
                .thenReturn(Optional.of(savedCode("123456", LocalDateTime.now())));

        assertEquals("success", service.resetPassword(AccountType.STUDENT, "rahul@student.com", "123456",
                "newpass1", "newpass1"));

        ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
        verify(studentRepository).updatePassword(eq(3L), hash.capture());
        assertTrue(encoder.matches("newpass1", hash.getValue()));
        verify(codeRepository).deleteAllFor("rahul@student.com", AccountType.STUDENT);
    }

    @Test
    void wrongCodeCountsAnAttempt() {
        PasswordResetCode saved = savedCode("123456", LocalDateTime.now());
        when(studentRepository.findByEmail("rahul@student.com")).thenReturn(Optional.of(student));
        when(codeRepository.findTopByEmailAndAccountTypeOrderByCreatedAtDesc("rahul@student.com", AccountType.STUDENT))
                .thenReturn(Optional.of(saved));

        String result = service.resetPassword(AccountType.STUDENT, "rahul@student.com", "654321", "newpass1", "newpass1");

        assertEquals("That code is not correct. 4 attempt(s) left", result);
        assertEquals(1, saved.getAttempts());
        verify(studentRepository, never()).updatePassword(anyLong(), anyString());
    }

    @Test
    void expiredOrExhaustedCodeIsRejected() {
        PasswordResetCode expired = savedCode("123456", LocalDateTime.now().minusMinutes(30));
        when(studentRepository.findByEmail("rahul@student.com")).thenReturn(Optional.of(student));
        when(codeRepository.findTopByEmailAndAccountTypeOrderByCreatedAtDesc("rahul@student.com", AccountType.STUDENT))
                .thenReturn(Optional.of(expired));
        assertTrue(service.resetPassword(AccountType.STUDENT, "rahul@student.com", "123456", "newpass1", "newpass1")
                .startsWith("The code is wrong or has expired"));

        PasswordResetCode exhausted = savedCode("123456", LocalDateTime.now());
        exhausted.setAttempts(PasswordResetService.MAX_ATTEMPTS);
        when(codeRepository.findTopByEmailAndAccountTypeOrderByCreatedAtDesc("rahul@student.com", AccountType.STUDENT))
                .thenReturn(Optional.of(exhausted));
        assertTrue(service.resetPassword(AccountType.STUDENT, "rahul@student.com", "123456", "newpass1", "newpass1")
                .startsWith("The code is wrong or has expired"));
        verify(studentRepository, never()).updatePassword(anyLong(), anyString());
    }

    @Test
    void newPasswordIsChecked() {
        assertEquals("The new password must be at least 6 characters",
                service.resetPassword(AccountType.STUDENT, "rahul@student.com", "123456", "abc", "abc"));
        assertEquals("The two passwords do not match",
                service.resetPassword(AccountType.STUDENT, "rahul@student.com", "123456", "newpass1", "newpass2"));
    }
}
