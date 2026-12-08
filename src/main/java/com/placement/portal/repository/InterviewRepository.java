package com.placement.portal.repository;

import com.placement.portal.entity.Interview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface InterviewRepository extends JpaRepository<Interview, Long> {

    @Query("SELECT i FROM Interview i JOIN FETCH i.application a JOIN FETCH a.student JOIN FETCH a.job j "
            + "JOIN FETCH j.company WHERE a.id IN :ids ORDER BY i.startsAt")
    List<Interview> findByApplicationIds(@Param("ids") Collection<Long> ids);

    // Interviews still to come (or under way) for one student
    @Query("SELECT i FROM Interview i JOIN FETCH i.application a JOIN FETCH a.job j JOIN FETCH j.company "
            + "WHERE a.student.id = :studentId AND i.cancelled = false AND i.startsAt >= :from ORDER BY i.startsAt")
    List<Interview> findUpcomingForStudent(@Param("studentId") Long studentId, @Param("from") LocalDateTime from);

    // Every interview in a time window (admin calendar list)
    @Query("SELECT i FROM Interview i JOIN FETCH i.application a JOIN FETCH a.student JOIN FETCH a.job j "
            + "JOIN FETCH j.company WHERE i.startsAt >= :from AND i.startsAt < :to ORDER BY i.startsAt")
    List<Interview> findBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    // Other live interviews of the same student, to catch double-booking
    @Query("SELECT i FROM Interview i WHERE i.application.student.id = :studentId AND i.cancelled = false "
            + "AND i.startsAt < :end AND i.startsAt > :earliestStart")
    List<Interview> findPossiblyOverlapping(@Param("studentId") Long studentId, @Param("earliestStart") LocalDateTime earliestStart,
            @Param("end") LocalDateTime end);
}
