package com.placement.portal.api.dto;

import com.placement.portal.entity.Company;

// A company as it appears inside other API objects
public record CompanyRef(Long id, String name, String location) {

    public static CompanyRef of(Company c) {
        return c == null ? null : new CompanyRef(c.getId(), c.getName(), c.getLocation());
    }
}
