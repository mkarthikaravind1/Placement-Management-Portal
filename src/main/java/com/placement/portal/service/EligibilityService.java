package com.placement.portal.service;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Job;
import com.placement.portal.entity.PlacementPolicy;
import com.placement.portal.entity.Student;
import com.placement.portal.repository.ApplicationRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;

// The placement policy engine: decides whether a student may apply to a job,
// and if not, explains every reason in plain words.
@Service
public class EligibilityService {

    private final ApplicationRepository applicationRepository;
    private final PolicyService policyService;

    public EligibilityService(ApplicationRepository applicationRepository, PolicyService policyService) {
        this.applicationRepository = applicationRepository;
        this.policyService = policyService;
    }

    // Empty list = eligible
    public List<String> check(Student student, Job job) {
        return check(student, job, policyService.get(), bestOfferLpa(student));
    }

    // Same check for many jobs at once (one policy + offer lookup for the whole list)
    public EligibilityContext contextFor(Student student) {
        return new EligibilityContext(student, policyService.get(), bestOfferLpa(student));
    }

    public final class EligibilityContext {
        private final Student student;
        private final PlacementPolicy policy;
        private final OptionalDouble bestOffer;

        private EligibilityContext(Student student, PlacementPolicy policy, OptionalDouble bestOffer) {
            this.student = student;
            this.policy = policy;
            this.bestOffer = bestOffer;
        }

        public List<String> check(Job job) {
            return EligibilityService.this.check(student, job, policy, bestOffer);
        }

        public boolean isPlaced() {
            return bestOffer.isPresent();
        }
    }

    List<String> check(Student student, Job job, PlacementPolicy policy, OptionalDouble bestOffer) {
        List<String> reasons = new ArrayList<>();

        if (!job.isOpen()) {
            reasons.add("The application deadline has passed");
        }
        if (student.getCgpa() < job.getMinimumCgpa()) {
            reasons.add("Minimum CGPA is " + job.getMinimumCgpa() + " (yours: " + student.getCgpa() + ")");
        }
        if (!job.getEligibleDepartments().isEmpty()
                && !job.getEligibleDepartments().contains(student.getDepartment())) {
            reasons.add("Open only to: " + String.join(", ", job.getEligibleDepartments()));
        }
        if (job.getEligibleBatchYear() != null && !job.getEligibleBatchYear().equals(student.getBatchYear())) {
            reasons.add("Only for the " + job.getEligibleBatchYear() + " batch"
                    + (student.getBatchYear() == null ? " (your batch year is not set - contact the placement office)"
                            : " (yours: " + student.getBatchYear() + ")"));
        }
        int backlogs = student.getActiveBacklogs() == null ? 0 : student.getActiveBacklogs();
        if (job.getMaxBacklogs() != null && backlogs > job.getMaxBacklogs()) {
            reasons.add("At most " + job.getMaxBacklogs() + " active backlog(s) allowed (yours: " + backlogs + ")");
        }

        // One-offer / dream-company rule
        if (policy.isOneOfferEnabled() && bestOffer.isPresent()) {
            double offer = bestOffer.getAsDouble();
            double dream = policy.getDreamPackageLpa();
            if (job.getPackageLpa() < dream || job.getPackageLpa() <= offer) {
                reasons.add("You are already placed (best offer " + Job.formatLpa(offer)
                        + "). Under the one-offer policy you may only apply to dream jobs of at least "
                        + Job.formatLpa(dream) + " that pay more than your current offer");
            }
        }
        return reasons;
    }

    // Highest package among the student's SELECTED applications; empty if not placed
    public OptionalDouble bestOfferLpa(Student student) {
        return applicationRepository.findByStudentAndStatus(student, Application.Status.SELECTED).stream()
                .mapToDouble(a -> a.getJob().getPackageLpa())
                .max();
    }
}
