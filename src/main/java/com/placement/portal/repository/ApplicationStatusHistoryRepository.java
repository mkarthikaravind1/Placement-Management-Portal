package com.placement.portal.repository;

import com.placement.portal.entity.ApplicationStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ApplicationStatusHistoryRepository extends JpaRepository<ApplicationStatusHistory, Long> {

    @Query("SELECT h FROM ApplicationStatusHistory h WHERE h.application.id IN :ids ORDER BY h.changedAt, h.id")
    List<ApplicationStatusHistory> findByApplicationIds(@Param("ids") Collection<Long> ids);

    @Query("SELECT h FROM ApplicationStatusHistory h JOIN FETCH h.application a JOIN FETCH a.student "
            + "JOIN FETCH a.job j JOIN FETCH j.company ORDER BY h.changedAt DESC, h.id DESC")
    List<ApplicationStatusHistory> findRecentWithDetails(org.springframework.data.domain.Pageable pageable);

    // All stages each application has ever reached - for the hiring funnel
    @Query("SELECT h.toStatus, COUNT(DISTINCT h.application.id) FROM ApplicationStatusHistory h GROUP BY h.toStatus")
    List<Object[]> countApplicationsReachingEachStatus();

    @Modifying
    @Query("DELETE FROM ApplicationStatusHistory h WHERE h.application.id IN "
            + "(SELECT a.id FROM Application a WHERE a.job.id = :jobId)")
    void deleteByJobId(@Param("jobId") Long jobId);

    @Modifying
    @Query("DELETE FROM ApplicationStatusHistory h WHERE h.application.id IN "
            + "(SELECT a.id FROM Application a WHERE a.job.id IN "
            + "(SELECT j.id FROM Job j WHERE j.company.id = :companyId))")
    void deleteByCompanyId(@Param("companyId") Long companyId);
}
