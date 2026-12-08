package com.placement.portal.repository;

import com.placement.portal.entity.PlacementPolicy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PlacementPolicyRepository extends JpaRepository<PlacementPolicy, Long> {
}
