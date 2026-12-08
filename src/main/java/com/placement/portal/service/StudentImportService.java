package com.placement.portal.service;

import com.placement.portal.entity.Departments;
import com.placement.portal.entity.SkillCsv;
import com.placement.portal.entity.Student;
import com.placement.portal.repository.StudentRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

// Creates student accounts from a CSV file (one row per student).
// The whole file is checked first; if any row has a problem nothing is imported, so the
// admin can fix the file and upload it again without creating half the batch.
@Service
public class StudentImportService {

    public static final List<String> COLUMNS = List.of(
            "rollNumber", "name", "email", "phone", "department", "cgpa", "batchYear", "activeBacklogs", "skills");
    private static final Set<String> REQUIRED = Set.of("rollNumber", "name", "email", "phone", "department", "cgpa");
    public static final int MAX_ROWS = 1000;

    // Short names people type in spreadsheets
    private static final Map<String, String> DEPARTMENT_ALIASES = Map.of(
            "cse", "Computer Science Engineering",
            "cs", "Computer Science Engineering",
            "it", "Information Technology",
            "ece", "Electronics and Communication",
            "eee", "Electrical Engineering",
            "ee", "Electrical Engineering",
            "mech", "Mechanical Engineering",
            "me", "Mechanical Engineering",
            "civil", "Civil Engineering",
            "aids", "Artificial Intelligence and Data Science");

    public record RowError(int line, String message) {
    }

    public record Report(int created, List<RowError> errors, List<String> warnings) {
        public boolean ok() {
            return errors.isEmpty();
        }
    }

    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;
    private final Validator validator;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public StudentImportService(StudentRepository studentRepository, PasswordEncoder passwordEncoder,
            Validator validator, NotificationService notificationService, AuditService auditService) {
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
        this.validator = validator;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    public static String sampleCsv() {
        return String.join(",", COLUMNS) + "\r\n"
                + "22CSE101,Asha Raman,asha.raman@example.edu,9876500001,CSE,8.4,2026,0,\"Java, Spring Boot, SQL\"\r\n"
                + "22ECE042,Vikram Das,vikram.das@example.edu,9876500002,Electronics and Communication,7.1,2026,1,\"C, Embedded Systems\"\r\n";
    }

    @Transactional
    public Report importCsv(String text) {
        List<CsvParser.Row> rows = CsvParser.parse(text);
        List<RowError> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        if (rows.isEmpty()) {
            return new Report(0, List.of(new RowError(1, "The file is empty")), warnings);
        }

        // Header: column names in any order, case-insensitive
        Map<String, Integer> index = new HashMap<>();
        List<String> header = rows.get(0).cells();
        for (int i = 0; i < header.size(); i++) {
            String name = header.get(i);
            int column = i;
            COLUMNS.stream().filter(c -> c.equalsIgnoreCase(name.replace(" ", ""))).findFirst()
                    .ifPresentOrElse(c -> index.putIfAbsent(c, column), () -> {
                        if (!name.isBlank()) {
                            warnings.add("Column \"" + name + "\" is not used and was ignored");
                        }
                    });
        }
        List<String> missing = REQUIRED.stream().filter(c -> !index.containsKey(c)).sorted().toList();
        if (!missing.isEmpty()) {
            return new Report(0, List.of(new RowError(rows.get(0).line(),
                    "Missing column(s): " + String.join(", ", missing) + ". The first row must be the header: "
                            + String.join(",", COLUMNS))), warnings);
        }
        List<CsvParser.Row> data = rows.subList(1, rows.size());
        if (data.isEmpty()) {
            return new Report(0, List.of(new RowError(1, "The file has a header but no students")), warnings);
        }
        if (data.size() > MAX_ROWS) {
            return new Report(0, List.of(new RowError(1, "At most " + MAX_ROWS + " students per file")), warnings);
        }

        Map<Student, String> passwords = new LinkedHashMap<>();
        Set<String> emails = new HashSet<>();
        Set<String> rolls = new HashSet<>();
        for (CsvParser.Row row : data) {
            List<String> problems = new ArrayList<>();
            Student s = new Student();
            s.setRollNumber(cell(row, index, "rollNumber").toUpperCase(Locale.ROOT));
            s.setName(cell(row, index, "name"));
            s.setEmail(cell(row, index, "email").toLowerCase(Locale.ROOT));
            s.setPhone(cell(row, index, "phone").replaceAll("[\\s-]", ""));
            String dept = department(cell(row, index, "department"));
            if (dept == null) {
                problems.add("unknown department \"" + cell(row, index, "department") + "\"");
            }
            s.setDepartment(dept == null ? "x" : dept);
            s.setCgpa(number(cell(row, index, "cgpa"), "CGPA", problems, Double::valueOf));
            s.setBatchYear(blankToNull(cell(row, index, "batchYear")) == null ? null
                    : number(cell(row, index, "batchYear"), "batch year", problems, Integer::valueOf));
            String backlogs = cell(row, index, "activeBacklogs");
            s.setActiveBacklogs(backlogs.isEmpty() ? 0 : number(backlogs, "active backlogs", problems, Integer::valueOf));
            String skills = cell(row, index, "skills");
            s.setSkills(skills.isEmpty() ? null : SkillCsv.join(SkillCsv.split(skills)));
            String password = RecruiterService.temporaryPassword();
            s.setPassword(password);

            for (ConstraintViolation<Student> v : validator.validate(s)) {
                if (!(dept == null && "department".equals(v.getPropertyPath().toString()))) {
                    problems.add(v.getMessage().toLowerCase(Locale.ROOT));
                }
            }
            if (!s.getEmail().isEmpty()) {
                if (!emails.add(s.getEmail())) {
                    problems.add("email " + s.getEmail() + " appears twice in this file");
                } else if (studentRepository.existsByEmail(s.getEmail())) {
                    problems.add("email " + s.getEmail() + " is already registered");
                }
            }
            if (!s.getRollNumber().isEmpty()) {
                if (!rolls.add(s.getRollNumber())) {
                    problems.add("roll number " + s.getRollNumber() + " appears twice in this file");
                } else if (studentRepository.existsByRollNumber(s.getRollNumber())) {
                    problems.add("roll number " + s.getRollNumber() + " is already registered");
                }
            }
            if (!problems.isEmpty()) {
                errors.add(new RowError(row.line(), String.join("; ", problems.stream().distinct().sorted(
                        Comparator.naturalOrder()).toList())));
            } else {
                passwords.put(s, password);
            }
        }
        if (!errors.isEmpty()) {
            return new Report(0, errors, warnings);
        }

        passwords.forEach((student, password) -> student.setPassword(passwordEncoder.encode(password)));
        studentRepository.saveAll(passwords.keySet());
        passwords.forEach(notificationService::studentAccountCreated);
        auditService.record("STUDENTS_IMPORTED", passwords.size() + " student account(s) created from CSV");
        return new Report(passwords.size(), List.of(), warnings);
    }

    static String department(String value) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty()) {
            return null;
        }
        for (String d : Departments.ALL) {
            if (d.equalsIgnoreCase(v)) {
                return d;
            }
        }
        return DEPARTMENT_ALIASES.get(v.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", ""));
    }

    private static String cell(CsvParser.Row row, Map<String, Integer> index, String column) {
        Integer i = index.get(column);
        return i == null || i >= row.cells().size() ? "" : row.cells().get(i).trim();
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    private static <T> T number(String value, String what, List<String> problems, java.util.function.Function<String, T> parse) {
        if (value.isEmpty()) {
            return null; // the validator reports required fields
        }
        try {
            return parse.apply(value);
        } catch (NumberFormatException e) {
            problems.add(what + " \"" + value + "\" is not a number");
            return null;
        }
    }
}
