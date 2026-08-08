package com.placement.portal.service;

import com.placement.portal.entity.Student;
import com.placement.portal.repository.StudentRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class StudentService {

    private final StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    // Register a new student
    public String register(Student student) {
        if (studentRepository.existsByEmail(student.getEmail())) {
            return "Email already registered";
        }
        if (studentRepository.existsByRollNumber(student.getRollNumber())) {
            return "Roll number already registered";
        }
        studentRepository.save(student);
        return "success";
    }

    // Login - returns the student if credentials match, empty otherwise
    public Optional<Student> login(String email, String password) {
        Optional<Student> studentOpt = studentRepository.findByEmail(email);
        if (studentOpt.isPresent()) {
            Student student = studentOpt.get();
            if (student.getPassword().equals(password)) {
                return Optional.of(student);
            }
        }
        return Optional.empty();
    }

    // Get student by ID
    public Optional<Student> findById(Long id) {
        return studentRepository.findById(id);
    }

    // Get all students (for admin view)
    public List<Student> findAll() {
        return studentRepository.findAll();
    }

    // Update student profile
    public String updateProfile(Long id, String name, String phone,
            String department, Double cgpa) {
        Optional<Student> studentOpt = studentRepository.findById(id);
        if (studentOpt.isEmpty()) {
            return "Student not found";
        }
        Student student = studentOpt.get();
        student.setName(name);
        student.setPhone(phone);
        student.setDepartment(department);
        student.setCgpa(cgpa);
        studentRepository.save(student);
        return "success";
    }
}   