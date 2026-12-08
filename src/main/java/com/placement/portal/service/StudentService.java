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
    private final SkillService skillService;

    public StudentService(StudentRepository studentRepository, PasswordEncoder passwordEncoder,
            SkillService skillService) {
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
        this.skillService = skillService;
    }

    // Register a new student
    public String register(Student student) {
        if (studentRepository.existsByEmail(student.getEmail())) {
            return "Email already registered";
        }
        if (studentRepository.existsByRollNumber(student.getRollNumber())) {
            return "Roll number already registered";
        }
        student.setSkills(student.getSkills() == null || student.getSkills().isBlank() ? null
                : skillService.normalise(student.getSkills()));
        // Store only the BCrypt hash, never the plain-text password
        student.setPassword(passwordEncoder.encode(student.getPassword()));
        studentRepository.save(student);
        return "success";
    }

    // Get student by ID
    public Optional<Student> findById(Long id) {
        return studentRepository.findById(id);
    }

    // Get all students (for admin view)
    public List<Student> findAll() {
        return studentRepository.findAllByOrderByNameAsc();
    }

    // Admin list filters: free text (name, roll number, email, skills), department, placed or not
    public List<Student> search(String q, String department, Boolean placed, java.util.Set<Long> placedIds) {
        String text = q == null ? "" : q.trim().toLowerCase(java.util.Locale.ROOT);
        return findAll().stream()
                .filter(s -> department == null || department.isBlank() || department.equals(s.getDepartment()))
                .filter(s -> placed == null || placed == placedIds.contains(s.getId()))
                .filter(s -> text.isEmpty() || java.util.stream.Stream.of(s.getName(), s.getRollNumber(), s.getEmail(), s.getSkills())
                        .anyMatch(f -> f != null && f.toLowerCase(java.util.Locale.ROOT).contains(text)))
                .toList();
    }

    // Update student profile.
    // CGPA is deliberately NOT editable by the student - otherwise a student could
    // raise their own CGPA and bypass the job eligibility check.
    public String updateProfile(Long id, String name, String phone, String department, String skills) {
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
        String tidySkills = skillService.normalise(skills);
        if (tidySkills.length() > 1000) {
            return "Skills list is too long";
        }
        Student student = studentOpt.get();
        student.setSkills(tidySkills.isEmpty() ? null : tidySkills);
        student.setName(name.trim());
        student.setPhone(phone.trim());
        student.setDepartment(department.trim());
        studentRepository.save(student);
        return "success";
    }

    // Update a student's academic details - admin only (students cannot change these)
    public String updateAcademics(Long id, Double cgpa, Integer activeBacklogs, Integer batchYear) {
        if (cgpa == null || cgpa < 0.0 || cgpa > 10.0) {
            return "CGPA must be between 0.0 and 10.0";
        }
        if (activeBacklogs == null || activeBacklogs < 0 || activeBacklogs > 50) {
            return "Active backlogs must be between 0 and 50";
        }
        if (batchYear != null && (batchYear < 2000 || batchYear > 2100)) {
            return "Enter a valid batch year";
        }
        if (studentRepository.updateAcademics(id, cgpa, activeBacklogs, batchYear) == 0) {
            return "Student not found";
        }
        return "success";
    }

    // Total count (admin dashboard) - a COUNT query instead of loading every row
    public long count() {
        return studentRepository.count();
    }
}
