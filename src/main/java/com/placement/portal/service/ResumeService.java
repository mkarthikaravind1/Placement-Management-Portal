package com.placement.portal.service;

import com.placement.portal.entity.SkillCsv;
import com.placement.portal.entity.Student;
import com.placement.portal.repository.StudentRepository;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// Stores resume PDFs on disk (outside the web root, so they are only reachable through
// the controllers that check who is asking) and reads skills out of them.
@Service
public class ResumeService {

    private static final Logger log = LoggerFactory.getLogger(ResumeService.class);
    public static final long MAX_BYTES = 2 * 1024 * 1024; // 2 MB

    private final StudentRepository studentRepository;
    private final SkillService skillService;
    private final Path folder;

    public ResumeService(StudentRepository studentRepository, SkillService skillService,
            @Value("${portal.upload-dir:uploads}") String uploadDir) {
        this.studentRepository = studentRepository;
        this.skillService = skillService;
        this.folder = Path.of(uploadDir, "resumes").toAbsolutePath().normalize();
    }

    // Result of an upload: an error message, or the skills found in the PDF
    public record UploadResult(String error, List<String> detectedSkills, List<String> newSkills) {
        static UploadResult failed(String error) {
            return new UploadResult(error, List.of(), List.of());
        }

        public boolean ok() {
            return error == null;
        }
    }

    public UploadResult upload(Long studentId, MultipartFile file) {
        Optional<Student> studentOpt = studentRepository.findById(studentId);
        if (studentOpt.isEmpty()) {
            return UploadResult.failed("Student not found");
        }
        if (file == null || file.isEmpty()) {
            return UploadResult.failed("Please choose a PDF file to upload");
        }
        if (file.getSize() > MAX_BYTES) {
            return UploadResult.failed("The resume must be 2 MB or smaller");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            return UploadResult.failed("Could not read the uploaded file");
        }
        // Check the content, not just the name: every PDF starts with "%PDF-"
        if (bytes.length < 5 || !new String(bytes, 0, 5, java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-")) {
            return UploadResult.failed("Only PDF resumes are accepted");
        }

        String text;
        try (PDDocument pdf = Loader.loadPDF(bytes)) {
            text = new PDFTextStripper().getText(pdf);
        } catch (IOException e) {
            return UploadResult.failed("This PDF could not be read. Please export your resume to PDF again");
        }

        Student student = studentOpt.get();
        String storedName = "student-" + student.getId() + "-" + UUID.randomUUID() + ".pdf";
        try {
            Files.createDirectories(folder);
            Files.write(folder.resolve(storedName), bytes);
        } catch (IOException e) {
            log.error("Could not save resume for student {}", student.getId(), e);
            return UploadResult.failed("Could not save the resume. Please try again");
        }
        deleteFile(student.getResumeFile());

        // Add the skills found in the resume to the ones the student already listed
        List<String> detected = skillService.extractSkills(text);
        List<String> existing = student.getSkillList();
        List<String> added = new ArrayList<>();
        for (String skill : detected) {
            if (existing.stream().noneMatch(s -> s.equalsIgnoreCase(skill))) {
                added.add(skill);
            }
        }
        List<String> merged = new ArrayList<>(existing);
        merged.addAll(added);
        String skills = SkillCsv.join(merged);
        if (skills.length() > 1000) {
            skills = student.getSkills(); // keep what they had rather than cut a skill in half
            added = List.of();
        }

        student.setSkills(skills);
        student.setResumeFile(storedName);
        student.setResumeOriginalName(safeName(file.getOriginalFilename()));
        student.setResumeUploadedAt(LocalDateTime.now());
        studentRepository.save(student);
        return new UploadResult(null, detected, added);
    }

    // The student's resume file, if they uploaded one and it is still on disk
    public Optional<Resource> load(Student student) {
        if (student.getResumeFile() == null) {
            return Optional.empty();
        }
        Path path = folder.resolve(student.getResumeFile()).normalize();
        if (!path.startsWith(folder) || !Files.isRegularFile(path)) {
            return Optional.empty();
        }
        return Optional.of(new FileSystemResource(path));
    }

    // Name to show in the browser's download: "Priya_Sharma_Resume.pdf"
    public String downloadName(Student student) {
        return student.getName().replaceAll("[^A-Za-z0-9]+", "_") + "_Resume.pdf";
    }

    private void deleteFile(String storedName) {
        if (storedName == null) {
            return;
        }
        try {
            Path path = folder.resolve(storedName).normalize();
            if (path.startsWith(folder)) {
                Files.deleteIfExists(path);
            }
        } catch (IOException e) {
            log.warn("Could not delete old resume {}", storedName, e);
        }
    }

    private static String safeName(String original) {
        if (original == null || original.isBlank()) {
            return "resume.pdf";
        }
        String name = original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[^A-Za-z0-9._ -]", "_");
        return name.length() > 150 ? name.substring(name.length() - 150) : name;
    }
}
