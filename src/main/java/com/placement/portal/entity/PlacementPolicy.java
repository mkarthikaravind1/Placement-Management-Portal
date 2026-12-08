package com.placement.portal.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

// College-wide placement rules, editable by the admin. There is exactly one row.
@Entity
@Table(name = "placement_policy")
public class PlacementPolicy {

    @Id
    private Long id = 1L;

    // One-offer rule: once a student is SELECTED somewhere, they may only apply
    // to "dream" jobs (package >= dreamPackageLpa) that also pay more than their best offer.
    @Column(name = "one_offer_enabled", nullable = false)
    private boolean oneOfferEnabled = true;

    @NotNull(message = "Dream package is required")
    @DecimalMin(value = "0.0", message = "Dream package cannot be negative")
    @Column(name = "dream_package_lpa", nullable = false)
    private Double dreamPackageLpa = 8.0;

    public Long getId() {
        return id;
    }

    public boolean isOneOfferEnabled() {
        return oneOfferEnabled;
    }

    public void setOneOfferEnabled(boolean oneOfferEnabled) {
        this.oneOfferEnabled = oneOfferEnabled;
    }

    public Double getDreamPackageLpa() {
        return dreamPackageLpa;
    }

    public void setDreamPackageLpa(Double dreamPackageLpa) {
        this.dreamPackageLpa = dreamPackageLpa;
    }
}
