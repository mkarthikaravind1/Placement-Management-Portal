package com.placement.portal.service;

import com.placement.portal.entity.Notification;
import com.placement.portal.repository.AdminRepository;
import com.placement.portal.repository.NotificationRepository;
import com.placement.portal.repository.RecruiterRepository;
import com.placement.portal.security.PortalUser;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

// In-app notifications (the bell in the navbar)
@Service
public class BellService {

    public static final int SHOWN = 8;

    private final NotificationRepository repository;
    private final AdminRepository adminRepository;
    private final RecruiterRepository recruiterRepository;

    public BellService(NotificationRepository repository, AdminRepository adminRepository,
            RecruiterRepository recruiterRepository) {
        this.repository = repository;
        this.adminRepository = adminRepository;
        this.recruiterRepository = recruiterRepository;
    }

    // What the bell shows: the unread count and the latest few
    public record Bell(long unread, List<Notification> latest) {
    }

    public void toStudent(Long studentId, String message, String link) {
        repository.save(new Notification(PortalUser.Role.STUDENT.name(), studentId, message, link));
    }

    public void toAdmins(String message, String link) {
        adminRepository.findAll().forEach(a ->
                repository.save(new Notification(PortalUser.Role.ADMIN.name(), a.getId(), message, link)));
    }

    // Every active recruiter of the company
    public void toRecruiters(Long companyId, String message, String link) {
        recruiterRepository.findByCompanyIdOrderByNameAsc(companyId).stream()
                .filter(r -> r.isActive())
                .forEach(r -> repository.save(
                        new Notification(PortalUser.Role.RECRUITER.name(), r.getId(), message, link)));
    }

    public Bell bellFor(PortalUser user) {
        String role = user.getRole().name();
        return new Bell(repository.countByRecipientRoleAndRecipientIdAndReadAtIsNull(role, user.getId()),
                repository.findLatest(role, user.getId(), PageRequest.of(0, SHOWN)));
    }

    // Marks one notification read and returns where it points, only if it belongs to this user
    public Optional<String> open(Long id, PortalUser user) {
        return repository.findById(id)
                .filter(n -> n.getRecipientRole().equals(user.getRole().name())
                        && n.getRecipientId().equals(user.getId()))
                .map(n -> {
                    if (!n.isRead()) {
                        n.setReadAt(LocalDateTime.now());
                        repository.save(n);
                    }
                    return n.getLink();
                });
    }

    public void markAllRead(PortalUser user) {
        repository.markAllRead(user.getRole().name(), user.getId(), LocalDateTime.now());
    }

    // Housekeeping (daily job): notifications older than 90 days are removed
    public int deleteOld() {
        return repository.deleteOlderThan(LocalDateTime.now().minusDays(90));
    }
}
