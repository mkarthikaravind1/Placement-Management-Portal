package com.placement.portal.service;

import com.placement.portal.entity.PlacementPolicy;
import com.placement.portal.repository.PlacementPolicyRepository;
import org.springframework.stereotype.Service;

@Service
public class PolicyService {

    private final PlacementPolicyRepository policyRepository;

    public PolicyService(PlacementPolicyRepository policyRepository) {
        this.policyRepository = policyRepository;
    }

    // The single policy row; created with defaults the first time it is needed
    public PlacementPolicy get() {
        return policyRepository.findById(1L).orElseGet(() -> policyRepository.save(new PlacementPolicy()));
    }

    public String update(boolean oneOfferEnabled, Double dreamPackageLpa) {
        if (dreamPackageLpa == null || dreamPackageLpa < 0) {
            return "Dream package must be 0 or more";
        }
        PlacementPolicy policy = get();
        policy.setOneOfferEnabled(oneOfferEnabled);
        policy.setDreamPackageLpa(dreamPackageLpa);
        policyRepository.save(policy);
        return "success";
    }
}
