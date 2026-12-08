package com.placement.portal.repository;

import com.placement.portal.entity.Notification;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    long countByRecipientRoleAndRecipientIdAndReadAtIsNull(String role, Long recipientId);

    @Query("SELECT n FROM Notification n WHERE n.recipientRole = :role AND n.recipientId = :id "
            + "ORDER BY n.createdAt DESC, n.id DESC")
    List<Notification> findLatest(@Param("role") String role, @Param("id") Long id, Pageable pageable);

    @Transactional
    @Modifying
    @Query("UPDATE Notification n SET n.readAt = :now WHERE n.recipientRole = :role AND n.recipientId = :id "
            + "AND n.readAt IS NULL")
    int markAllRead(@Param("role") String role, @Param("id") Long id, @Param("now") LocalDateTime now);

    @Transactional
    @Modifying
    @Query("DELETE FROM Notification n WHERE n.createdAt < :before")
    int deleteOlderThan(@Param("before") LocalDateTime before);
}
