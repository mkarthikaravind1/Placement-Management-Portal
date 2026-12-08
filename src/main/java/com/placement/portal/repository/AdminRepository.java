package com.placement.portal.repository;

import com.placement.portal.entity.Admin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
public interface AdminRepository extends JpaRepository<Admin, Long> {

    Optional<Admin> findByEmail(String email);

    @Transactional
    @Modifying
    @Query("UPDATE Admin a SET a.password = :password WHERE a.id = :id")
    void updatePassword(@Param("id") Long id, @Param("password") String password);
}
