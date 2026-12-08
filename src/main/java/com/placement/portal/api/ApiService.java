package com.placement.portal.api;

import com.placement.portal.api.dto.ApplicationDto;
import com.placement.portal.api.dto.InterviewDto;
import com.placement.portal.api.dto.JobDto;
import com.placement.portal.api.dto.PageResponse;
import com.placement.portal.api.dto.StudentDto;
import com.placement.portal.entity.Application;
import com.placement.portal.entity.Job;
import com.placement.portal.entity.Student;
import com.placement.portal.repository.InterviewRepository;
import com.placement.portal.repository.JobRepository;
import com.placement.portal.service.ApplicationService;
import com.placement.portal.service.InterviewService;
import com.placement.portal.service.JobService;
import com.placement.portal.service.StudentService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

// Everything the REST API reads or changes. Entities are turned into DTO records here,
// inside a transaction (open-in-view is off), so controllers never touch entities.
@Service
@Transactional(readOnly = true)
public class ApiService {

    private final JobService jobService;
    private final JobRepository jobRepository;
    private final StudentService studentService;
    private final ApplicationService applicationService;
    private final InterviewService interviewService;
    private final InterviewRepository interviewRepository;

    public ApiService(JobService jobService, JobRepository jobRepository, StudentService studentService,
            ApplicationService applicationService, InterviewService interviewService,
            InterviewRepository interviewRepository) {
        this.jobService = jobService;
        this.jobRepository = jobRepository;
        this.studentService = studentService;
        this.applicationService = applicationService;
        this.interviewService = interviewService;
        this.interviewRepository = interviewRepository;
    }

    // --- Public ---

    public List<JobDto> openJobs() {
        return jobService.findActiveJobs().stream().map(JobDto::of).toList();
    }

    public JobDto job(Long id) {
        return jobService.findById(id).map(JobDto::of).orElseThrow(() -> ApiException.notFound("Job"));
    }

    // --- Student (their own data only) ---

    public StudentDto student(Long studentId) {
        return StudentDto.of(loadStudent(studentId));
    }

    public List<ApplicationDto> applicationsOf(Long studentId) {
        return applicationService.findByStudentWithDetails(loadStudent(studentId)).stream()
                .map(ApplicationDto::of).toList();
    }

    public List<InterviewDto> upcomingInterviewsOf(Long studentId) {
        return interviewService.upcomingForStudent(studentId).stream().map(InterviewDto::of).toList();
    }

    // --- Admin ---

    public PageResponse<StudentDto> students(String q, String department, Boolean placed, int page, int size) {
        List<Student> found = studentService.search(q, department, placed, applicationService.placedStudentIds());
        return PageResponse.of(found, page, size, StudentDto::of);
    }

    public PageResponse<ApplicationDto> applications(String q, Application.Status status, Long jobId, String sort,
            int page, int size) {
        String order = sort != null && ApplicationService.Filter.SORTS.contains(sort) ? sort : "newest";
        List<Application> found = applicationService.search(new ApplicationService.Filter(
                q == null || q.isBlank() ? null : q.trim(), status, jobId, order));
        return PageResponse.of(found, page, size, ApplicationDto::of);
    }

    public List<InterviewDto> interviews(LocalDateTime from, LocalDateTime to) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = from != null ? from : now.minusDays(7);
        LocalDateTime end = to != null ? to : now.plusMonths(2);
        if (!end.isAfter(start)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "'to' must be after 'from'");
        }
        return interviewRepository.findBetween(start, end).stream().map(InterviewDto::of).toList();
    }

    // --- Recruiter (their own company only) ---

    public List<JobDto> companyJobs(Long companyId) {
        return jobRepository.findByCompanyId(companyId).stream()
                .sorted(Comparator.comparing(Job::getDeadline, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(JobDto::of).toList();
    }

    public List<ApplicationDto> companyJobApplications(Long companyId, Long jobId) {
        jobRepository.findById(jobId)
                .filter(j -> j.getCompany().getId().equals(companyId))
                .orElseThrow(() -> ApiException.notFound("Job")); // another company's job looks the same as none
        return applicationService.findByJobId(jobId).stream().map(ApplicationDto::of).toList();
    }

    // --- Status change (admin: any application; recruiter: companyId set, own company only) ---

    @Transactional
    public ApplicationDto changeStatus(Long applicationId, Application.Status target, String note,
            String changedBy, Long onlyCompanyId) {
        Application application = applicationService.findById(applicationId)
                .filter(a -> onlyCompanyId == null || a.getJob().getCompany().getId().equals(onlyCompanyId))
                .orElseThrow(() -> ApiException.notFound("Application"));
        String result = applicationService.changeStatus(application.getId(), target, changedBy, note);
        if (!result.equals("success")) {
            throw new ApiException(result.equals("Application not found") ? HttpStatus.NOT_FOUND : HttpStatus.CONFLICT,
                    result);
        }
        return ApplicationDto.of(application);
    }

    private Student loadStudent(Long id) {
        return studentService.findById(id).orElseThrow(() -> ApiException.notFound("Student"));
    }
}
