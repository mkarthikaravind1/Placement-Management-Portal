package com.placement.portal.service;

import com.placement.portal.entity.Company;
import com.placement.portal.entity.Job;
import com.placement.portal.entity.Student;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkillServiceTest {

    private final SkillService skills = new SkillService();

    @Test
    void findsSkillsInResumeText() {
        List<String> found = skills.extractSkills("""
                Built a REST API with Spring Boot and MySQL.
                Frontend in ReactJS; deployed with Docker on AWS. Strong in DSA.
                """);
        assertTrue(found.containsAll(List.of("Spring Boot", "MySQL", "React", "Docker", "AWS", "REST API",
                "Data Structures")));
    }

    @Test
    void wholeWordsOnly() {
        List<String> found = skills.extractSkills("JavaScript developer, MySQL, excellent HTML");
        assertTrue(found.contains("JavaScript"));
        assertFalse(found.contains("Java"), "java inside javascript");
        assertFalse(found.contains("SQL"), "sql inside mysql");
        assertFalse(found.contains("Excel"), "excel inside excellent");
        assertFalse(found.contains("Machine Learning"), "ml inside html");
    }

    @Test
    void symbolsInSkillNames() {
        List<String> found = skills.extractSkills("Languages: C++, C#, Node.js");
        assertTrue(found.containsAll(List.of("C++", "C#", "Node.js")));
    }

    @Test
    void normaliseUsesCanonicalNamesAndDropsDuplicates() {
        assertEquals("React, Java, Spring Boot, Rust", skills.normalise("reactjs, JAVA, springboot, java , Rust,,"));
    }

    @Test
    void matchScore() {
        Student student = new Student("21CSE002", "Priya", "p@x.com", "secret1", "9876543211", "CSE", 8.0);
        student.setSkills("java, mysql, reactjs");
        Job job = new Job("Dev", "d", "Chennai", 8.0, 7.0, LocalDate.now().plusDays(5),
                new Company("Zoho", "hr@zoho.com", "Chennai", "x"));
        job.setRequiredSkills("Java, Spring Boot, MySQL, React");

        SkillService.Match match = skills.match(student, job);

        assertEquals(75, match.percent());
        assertEquals(List.of("Java", "MySQL", "React"), match.matched());
        assertEquals(List.of("Spring Boot"), match.missing());
    }

    @Test
    void noScoreWhenJobListsNoSkills() {
        Student student = new Student();
        Job job = new Job();
        assertNull(skills.match(student, job));
    }
}
