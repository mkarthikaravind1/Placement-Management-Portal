package com.placement.portal.service;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.ApplicationStatusHistory;
import com.placement.portal.entity.Departments;
import com.placement.portal.entity.Student;
import com.placement.portal.repository.ApplicationRepository;
import com.placement.portal.repository.ApplicationStatusHistoryRepository;
import com.placement.portal.repository.StudentRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

// Placement statistics for the admin analytics dashboard.
@Service
public class AnalyticsService {

    private final StudentRepository studentRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;

    public AnalyticsService(StudentRepository studentRepository,
            ApplicationRepository applicationRepository,
            ApplicationStatusHistoryRepository historyRepository) {
        this.studentRepository = studentRepository;
        this.applicationRepository = applicationRepository;
        this.historyRepository = historyRepository;
    }

    public record LabelValue(String label, double value) {
    }

    public record DepartmentRow(String department, long students, long placed, double percent) {
    }

    public record Report(
            long totalStudents,
            long placedStudents,
            double placementPercent,
            long totalOffers,
            Double highestPackage,
            Double medianPackage,
            Double averagePackage,
            List<DepartmentRow> departments,
            List<LabelValue> offersByCompany,
            List<LabelValue> funnel) {
    }

    public Report build() {
        List<Student> students = studentRepository.findAll();
        List<Application> applications = applicationRepository.findAllWithDetails();

        List<Application> offers = applications.stream()
                .filter(a -> a.getStatus() == Application.Status.SELECTED)
                .toList();
        Set<Long> placedIds = offers.stream().map(a -> a.getStudent().getId()).collect(Collectors.toSet());

        // --- Package statistics (one value per offer) ---
        List<Double> packages = offers.stream().map(a -> a.getJob().getPackageLpa()).sorted().toList();
        Double highest = packages.isEmpty() ? null : packages.get(packages.size() - 1);
        Double average = packages.isEmpty() ? null
                : round(packages.stream().mapToDouble(Double::doubleValue).average().orElse(0));
        Double median = packages.isEmpty() ? null : round(median(packages));

        // --- Department-wise placement % (departments with no students are left out) ---
        Map<String, List<Student>> byDept = students.stream()
                .collect(Collectors.groupingBy(Student::getDepartment, LinkedHashMap::new, Collectors.toList()));
        List<DepartmentRow> departments = new ArrayList<>();
        for (String dept : orderedDepartments(byDept.keySet())) {
            List<Student> list = byDept.get(dept);
            long placed = list.stream().filter(s -> placedIds.contains(s.getId())).count();
            departments.add(new DepartmentRow(dept, list.size(), placed, percent(placed, list.size())));
        }
        departments.sort(Comparator.comparingDouble(DepartmentRow::percent).reversed()
                .thenComparing(DepartmentRow::department));

        // --- Offers per company, most first ---
        List<LabelValue> offersByCompany = offers.stream()
                .collect(Collectors.groupingBy(a -> a.getJob().getCompany().getName(), Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .map(e -> new LabelValue(e.getKey(), e.getValue()))
                .toList();

        return new Report(students.size(), placedIds.size(), percent(placedIds.size(), students.size()),
                offers.size(), highest, median, average, departments, offersByCompany, funnel(applications));
    }

    // How many applications ever reached each stage of the pipeline.
    // An application counts for every stage up to the furthest one it reached,
    // so a rejected-after-technical application still counts for Applied..Technical.
    private List<LabelValue> funnel(List<Application> applications) {
        Map<Long, Integer> furthestStep = new HashMap<>();
        for (Application a : applications) {
            furthestStep.put(a.getId(), a.getStatus().getStep());
        }
        if (!applications.isEmpty()) {
            List<Long> ids = applications.stream().map(Application::getId).toList();
            for (ApplicationStatusHistory h : historyRepository.findByApplicationIds(ids)) {
                Long id = h.getApplication().getId();
                int step = Math.max(h.getToStatus().getStep(),
                        h.getFromStatus() == null ? 0 : h.getFromStatus().getStep());
                furthestStep.merge(id, step, Math::max);
            }
        }
        List<LabelValue> funnel = new ArrayList<>();
        for (Application.Status stage : Application.Status.pipeline()) {
            if (stage.getStep() == 0) {
                continue; // REJECTED is not a forward stage
            }
            // every application was at least "Applied"
            long count = stage == Application.Status.APPLIED ? applications.size()
                    : furthestStep.values().stream().filter(s -> s >= stage.getStep()).count();
            funnel.add(new LabelValue(stage.getLabel(), count));
        }
        return funnel;
    }

    // Known departments in their usual order, then any others alphabetically
    private static List<String> orderedDepartments(Set<String> present) {
        List<String> ordered = new ArrayList<>(Departments.ALL.stream().filter(present::contains).toList());
        present.stream().filter(d -> !Departments.ALL.contains(d)).sorted().forEach(ordered::add);
        return ordered;
    }

    private static double median(List<Double> sorted) {
        int n = sorted.size();
        return n % 2 == 1 ? sorted.get(n / 2) : (sorted.get(n / 2 - 1) + sorted.get(n / 2)) / 2;
    }

    private static double percent(long part, long whole) {
        return whole == 0 ? 0 : round(part * 100.0 / whole);
    }

    private static double round(double v) {
        return Math.round(v * 100) / 100.0;
    }
}
