package com.placement.portal.controller;

import com.placement.portal.entity.Application;
import com.placement.portal.security.PortalUser;
import com.placement.portal.service.ApplicationService;
import com.placement.portal.service.AuditService;
import com.placement.portal.service.ExportService;
import com.placement.portal.service.StudentImportService;
import com.placement.portal.service.StudentService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

// Admin bulk work: CSV student import, bulk status changes, Excel / PDF downloads
@Controller
@RequestMapping("/admin")
public class AdminDataController {

    private static final long MAX_CSV_BYTES = 1024 * 1024;
    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final StudentImportService importService;
    private final ApplicationService applicationService;
    private final StudentService studentService;
    private final ExportService exportService;
    private final AuditService auditService;

    public AdminDataController(StudentImportService importService, ApplicationService applicationService,
            StudentService studentService, ExportService exportService, AuditService auditService) {
        this.importService = importService;
        this.applicationService = applicationService;
        this.studentService = studentService;
        this.exportService = exportService;
        this.auditService = auditService;
    }

    // --- CSV import ---

    @GetMapping("/students/import")
    public String importPage(Model model) {
        model.addAttribute("columns", StudentImportService.COLUMNS);
        return "admin/student-import";
    }

    @GetMapping("/students/import/sample.csv")
    public ResponseEntity<byte[]> sample() {
        return download(StudentImportService.sampleCsv().getBytes(StandardCharsets.UTF_8),
                MediaType.parseMediaType("text/csv; charset=UTF-8"), "students-sample.csv");
    }

    @PostMapping("/students/import")
    public String importCsv(@RequestParam("file") MultipartFile file, Model model) throws IOException {
        model.addAttribute("columns", StudentImportService.COLUMNS);
        String error = null;
        String text = null;
        if (file == null || file.isEmpty()) {
            error = "Choose a CSV file to upload";
        } else if (file.getSize() > MAX_CSV_BYTES) {
            error = "The file is larger than 1 MB";
        } else if (file.getOriginalFilename() != null && !file.getOriginalFilename().toLowerCase().endsWith(".csv")) {
            error = "Upload a .csv file (in Excel: File > Save As > CSV UTF-8)";
        } else {
            text = decode(file.getBytes());
        }
        if (error != null) {
            model.addAttribute("error", error);
            return "admin/student-import";
        }
        StudentImportService.Report report = importService.importCsv(text);
        model.addAttribute("report", report);
        model.addAttribute("fileName", file.getOriginalFilename());
        return "admin/student-import";
    }

    // UTF-8, or Windows-1252 for files saved as plain "CSV" by older Excel versions
    private static String decode(byte[] bytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            return new String(bytes, java.nio.charset.Charset.forName("windows-1252"));
        }
    }

    // --- Bulk status ---

    @PostMapping("/applications/bulk-status")
    public String bulkStatus(@RequestParam(name = "ids", required = false) List<Long> ids,
            @RequestParam String status,
            @RequestParam(required = false) String note,
            @RequestParam(required = false, defaultValue = "/admin/applications") String returnTo,
            @AuthenticationPrincipal PortalUser admin,
            RedirectAttributes redirectAttributes) {
        String back = returnTo.startsWith("/admin/") ? returnTo : "/admin/applications";
        if (ids == null || ids.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Tick at least one application first");
            return "redirect:" + back;
        }
        Application.Status target;
        try {
            target = Application.Status.valueOf(status);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", "Choose a stage to move them to");
            return "redirect:" + back;
        }
        ApplicationService.BulkResult result = applicationService.bulkChangeStatus(ids, target, admin.getEmail(), note);
        if (result.moved() > 0) {
            redirectAttributes.addFlashAttribute("success",
                    result.moved() + " application(s) moved to " + target.getLabel());
        }
        if (!result.problems().isEmpty()) {
            redirectAttributes.addFlashAttribute("error", result.problems().size() + " could not be moved: "
                    + String.join(" | ", result.problems().stream().limit(5).toList())
                    + (result.problems().size() > 5 ? " | ..." : ""));
        }
        return "redirect:" + back;
    }

    // --- Exports (same filters as the on-screen lists) ---

    @GetMapping("/applications/export.xlsx")
    public ResponseEntity<byte[]> applicationsXlsx(@RequestParam(required = false) String q,
            @RequestParam(required = false) String status, @RequestParam(required = false) Long jobId,
            @RequestParam(required = false) String sort) {
        List<Application> rows = applicationService.search(AdminController.applicationFilter(q, status, jobId, sort));
        auditService.record("EXPORT", "Applications to Excel (" + rows.size() + " rows)");
        return download(exportService.applicationsXlsx(rows), XLSX, "applications-" + LocalDate.now() + ".xlsx");
    }

    @GetMapping("/applications/export.pdf")
    public ResponseEntity<byte[]> applicationsPdf(@RequestParam(required = false) String q,
            @RequestParam(required = false) String status, @RequestParam(required = false) Long jobId,
            @RequestParam(required = false) String sort) {
        ApplicationService.Filter filter = AdminController.applicationFilter(q, status, jobId, sort);
        List<Application> rows = applicationService.search(filter);
        StringBuilder subtitle = new StringBuilder();
        subtitle.append(filter.status() == null ? "All stages" : filter.status().getLabel());
        if (filter.jobId() != null && !rows.isEmpty()) {
            subtitle.append(", ").append(rows.get(0).getJob().getJobTitle()).append(" at ")
                    .append(rows.get(0).getJob().getCompany().getName());
        }
        if (filter.q() != null) {
            subtitle.append(", matching \"").append(filter.q()).append('"');
        }
        auditService.record("EXPORT", "Applications to PDF (" + rows.size() + " rows)");
        return download(exportService.applicationsPdf(rows, subtitle.toString()), MediaType.APPLICATION_PDF,
                "applications-" + LocalDate.now() + ".pdf");
    }

    @GetMapping("/students/export.xlsx")
    public ResponseEntity<byte[]> studentsXlsx(@RequestParam(required = false) String q,
            @RequestParam(required = false) String department, @RequestParam(required = false) Boolean placed) {
        Set<Long> placedIds = applicationService.placedStudentIds();
        var rows = studentService.search(q, department, placed, placedIds);
        auditService.record("EXPORT", "Students to Excel (" + rows.size() + " rows)");
        return download(exportService.studentsXlsx(rows, placedIds), XLSX, "students-" + LocalDate.now() + ".xlsx");
    }

    private static ResponseEntity<byte[]> download(byte[] body, MediaType type, String fileName) {
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fileName).build().toString())
                .body(body);
    }
}
