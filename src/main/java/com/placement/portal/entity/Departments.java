package com.placement.portal.entity;

import java.util.List;

// The single list of departments used by registration, profiles and job eligibility.
public final class Departments {

    public static final List<String> ALL = List.of(
            "Computer Science Engineering",
            "Information Technology",
            "Electronics and Communication",
            "Electrical Engineering",
            "Mechanical Engineering",
            "Civil Engineering",
            "Artificial Intelligence and Data Science",
            "Other");

    private Departments() {
    }
}
