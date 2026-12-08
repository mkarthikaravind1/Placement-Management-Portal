package com.placement.portal.repository;

import com.placement.portal.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    // Newest first; q searches the actor, the action and the details (case-insensitive)
    @Query("SELECT a FROM AuditLog a WHERE (:role IS NULL OR a.actorRole = :role) "
            + "AND (:action IS NULL OR a.action = :action) "
            + "AND (:q IS NULL OR LOWER(a.actorEmail) LIKE :q OR LOWER(a.details) LIKE :q OR LOWER(a.action) LIKE :q) "
            + "ORDER BY a.at DESC, a.id DESC")
    Page<AuditLog> search(@Param("role") String role, @Param("action") String action, @Param("q") String q,
            Pageable pageable);

    @Query("SELECT DISTINCT a.action FROM AuditLog a ORDER BY a.action")
    List<String> findActions();
}
