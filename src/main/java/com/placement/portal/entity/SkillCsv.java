package com.placement.portal.entity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Skills are stored as one comma-separated text column ("Java, Spring Boot, SQL").
// These helpers split and join that text, dropping blanks and duplicates (case-insensitive).
public final class SkillCsv {

    private SkillCsv() {
    }

    public static List<String> split(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        Map<String, String> unique = new LinkedHashMap<>();
        for (String part : csv.split("[,\n;]")) {
            String skill = part.trim().replaceAll("\s+", " ");
            if (!skill.isEmpty()) {
                unique.putIfAbsent(skill.toLowerCase(), skill);
            }
        }
        return new ArrayList<>(unique.values());
    }

    public static String join(List<String> skills) {
        return String.join(", ", split(String.join(",", skills)));
    }
}
