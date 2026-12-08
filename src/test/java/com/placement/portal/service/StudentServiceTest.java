package com.placement.portal.service;

import com.placement.portal.entity.Student;
import com.placement.portal.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository studentRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private StudentService studentService;

    @BeforeEach
    void setUp() {
        studentService = new StudentService(studentRepository, passwordEncoder);
    }

    private Student newStudent() {
        return new Student("21IT001", "Rahul Verma", "rahul@student.com", "student123",
                "9876543212", "Information Technology", 7.5);
    }

    @Test
    void registerStoresOnlyTheBcryptHash() {
        Student student = newStudent();

        assertEquals("success", studentService.register(student));

        assertNotEquals("student123", student.getPassword());
        assertTrue(passwordEncoder.matches("student123", student.getPassword()));
        verify(studentRepository).save(student);
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(studentRepository.existsByEmail("rahul@student.com")).thenReturn(true);

        assertEquals("Email already registered", studentService.register(newStudent()));
        verify(studentRepository, never()).save(any());
    }

    @Test
    void registerRejectsDuplicateRollNumber() {
        when(studentRepository.existsByRollNumber("21IT001")).thenReturn(true);

        assertEquals("Roll number already registered", studentService.register(newStudent()));
    }

    @Test
    void loginChecksTheHashedPassword() {
        Student student = newStudent();
        student.setPassword(passwordEncoder.encode("student123"));
        when(studentRepository.findByEmail("rahul@student.com")).thenReturn(Optional.of(student));

        assertTrue(studentService.login("rahul@student.com", "student123").isPresent());
        assertTrue(studentService.login("rahul@student.com", "wrong").isEmpty());
    }

    @Test
    void profileUpdateNeverChangesCgpa() {
        Student student = newStudent();
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));

        assertEquals("success",
                studentService.updateProfile(1L, " Rahul V ", "9999999999", "Other"));

        assertEquals("Rahul V", student.getName());
        assertEquals(7.5, student.getCgpa());
    }

    @Test
    void profileUpdateRejectsBadPhone() {
        when(studentRepository.findById(1L)).thenReturn(Optional.of(newStudent()));

        assertEquals("Phone number must be exactly 10 digits",
                studentService.updateProfile(1L, "Rahul", "12345", "Other"));
        verify(studentRepository, never()).save(any());
    }

    @Test
    void adminCgpaUpdateIsRangeChecked() {
        assertEquals("CGPA must be between 0.0 and 10.0", studentService.updateCgpa(1L, 11.0));
        assertEquals("CGPA must be between 0.0 and 10.0", studentService.updateCgpa(1L, -1.0));
        verify(studentRepository, never()).updateCgpa(anyLong(), anyDouble());
    }

    @Test
    void adminCgpaUpdateForMissingStudent() {
        when(studentRepository.updateCgpa(5L, 9.0)).thenReturn(0);

        assertEquals("Student not found", studentService.updateCgpa(5L, 9.0));
    }
}
