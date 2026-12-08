package com.placement.portal.service;

import com.placement.portal.entity.Company;
import com.placement.portal.entity.Job;
import com.placement.portal.entity.PlacementPolicy;
import com.placement.portal.entity.Student;
import com.placement.portal.repository.ApplicationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.OptionalDouble;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// The placement policy engine: each rule on its own, then the one-offer rule
@ExtendWith(MockitoExtension.class)
class EligibilityServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private PolicyService policyService;

    private EligibilityService service;
    private PlacementPolicy policy;
    private Student student;
    private Job job;

    @BeforeEach
    void setUp() {
        service = new EligibilityService(applicationRepository, policyService);
        policy = new PlacementPolicy(); // one-offer on, dream package 8 LPA
        student = new Student("21CSE002", "Priya Sharma", "priya@student.com", "secret1",
                "9876543211", "Computer Science Engineering", 8.0);
        student.setBatchYear(2027);
        student.setActiveBacklogs(0);
        job = new Job("Developer", "Build products", "Chennai", 6.0,
                7.5, LocalDate.now().plusDays(10), new Company("Zoho", "hr@zoho.com", "Chennai", "x"));
    }

    private List<String> check(OptionalDouble bestOffer) {
        return service.check(student, job, policy, bestOffer);
    }

    @Test
    void eligibleStudentHasNoReasons() {
        assertTrue(check(OptionalDouble.empty()).isEmpty());
    }

    @Test
    void cgpaExactlyAtMinimumIsAccepted() {
        student.setCgpa(7.5);
        assertTrue(check(OptionalDouble.empty()).isEmpty());
    }

    @Test
    void cgpaBelowMinimumIsRejected() {
        student.setCgpa(7.4);
        assertTrue(check(OptionalDouble.empty()).get(0).startsWith("Minimum CGPA"));
    }

    @Test
    void canApplyOnDeadlineDayButNotAfter() {
        job.setDeadline(LocalDate.now());
        assertTrue(check(OptionalDouble.empty()).isEmpty());
        job.setDeadline(LocalDate.now().minusDays(1));
        assertEquals(List.of("The application deadline has passed"), check(OptionalDouble.empty()));
    }

    @Test
    void departmentRestriction() {
        job.setEligibleDepartments(Set.of("Information Technology"));
        assertTrue(check(OptionalDouble.empty()).get(0).startsWith("Open only to"));
        job.setEligibleDepartments(Set.of("Information Technology", "Computer Science Engineering"));
        assertTrue(check(OptionalDouble.empty()).isEmpty());
    }

    @Test
    void batchAndBacklogRules() {
        job.setEligibleBatchYear(2028);
        job.setMaxBacklogs(0);
        student.setActiveBacklogs(1);
        assertEquals(2, check(OptionalDouble.empty()).size());
    }

    @Test
    void everyFailedRuleIsReported() {
        student.setCgpa(5.0);
        job.setDeadline(LocalDate.now().minusDays(1));
        job.setEligibleDepartments(Set.of("Information Technology"));
        assertEquals(3, check(OptionalDouble.empty()).size());
    }

    @Test
    void placedStudentCannotApplyBelowDreamPackage() {
        assertTrue(check(OptionalDouble.of(5.0)).get(0).startsWith("You are already placed"));
    }

    @Test
    void placedStudentMayApplyToHigherDreamJob() {
        job.setPackageLpa(12.0);
        assertTrue(check(OptionalDouble.of(9.0)).isEmpty());
        assertEquals(1, check(OptionalDouble.of(12.0)).size()); // must pay MORE than the current offer
    }

    @Test
    void oneOfferRuleCanBeSwitchedOff() {
        policy.setOneOfferEnabled(false);
        assertTrue(check(OptionalDouble.of(20.0)).isEmpty());
    }
}
