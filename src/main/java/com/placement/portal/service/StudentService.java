package com.placement.portal.service;

import com.placement.portal.entity.Student;
import com.placement.portal.repository.StudentRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;

    public StudentService(StudentRepository studentRepository, PasswordEncoder passwordEncoder) {
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Register a new student
    public String register(Student student) {
        if (studentRepository.existsByEmail(student.getEmail())) {
            return "Email already registered";
        }
        if (studentRepository.existsByRollNumber(student.getRollNumber())) {
            return "Roll number already registered";
        }
        // Store only the BCrypt hash, never the plain-text password
        student.setPassword(passwordEncoder.encode(student.getPassword()));
        studentRepository.save(student);
        return "success";
    }

    // Login - returns the student if credentials match, empty otherwise
    public Optional<Student> login(String email, String password) {
        return studentRepository.findByEmail(email)
                .filter(student -> passwordEncoder.matches(password, student.getPassword()));
    }

    // Get student by ID
    public Optional<Student> findById(Long id) {
        return studentRepository.findById(id);
    }

    // Get all students (for admin view)
    public List<Student> findAll() {
        return studentRepository.findAll();
    }

    // Update student profile.
    // CGPA is deliberately NOT editable by the student - otherwise a student could
    // raise their own CGPA and bypass the job eligibility check.
    public String updateProfile(Long id, String name, String phone, String department) {
        Optional<Student> studentOpt = studentRepository.findById(id);
        if (studentOpt.isEmpty()) {
            return "Student not found";
        }
        if (name == null || name.isBlank()) {
            return "Name is required";
        }
        if (phone == null || !phone.matches("\\d{10}")) {
            return "Phone number must be exactly 10 digits";
        }
        if (department == null || department.isBlank()) {
            return "Department is required";
        }
        Student student = studentOpt.get();
        student.setName(name.trim());
        student.setPhone(phone.trim());
        student.setDepartment(department.trim());
        studentRepository.save(student);
        return "success";
    }

    // Update a student's CGPA - admin only (students cannot change their own CGPA)
    public String updateCgpa(Long id, Double cgpa) {
        if (cgpa == null || cgpa < 0.0 || cgpa > 10.0) {
            return "CGPA must be between 0.0 and 10.0";
        }
        if (studentRepository.updateCgpa(id, cgpa) == 0) {
            return "Student not found";
        }
        return "success";
    }

    // Total count (admin dashboard) - a COUNT query instead of loading every row
    public long count() {
        return studentRepository.count();
    }
}
