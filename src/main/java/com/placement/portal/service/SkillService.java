package com.placement.portal.service;

import com.placement.portal.entity.Job;
import com.placement.portal.entity.SkillCsv;
import com.placement.portal.entity.Student;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

// Built-in skill matching (no external AI service):
//  - a catalogue of common skills, each with the spellings people use for it
//  - finds those skills in resume text
//  - compares a student's skills with a job's required skills and gives a match score
@Service
public class SkillService {

    // Canonical skill name -> the spellings that mean it (lower case)
    private static final Map<String, List<String>> CATALOGUE = new LinkedHashMap<>();

    static {
        add("Java", "java", "core java", "java se", "j2ee", "java ee");
        add("Spring Boot", "spring boot", "springboot", "spring-boot");
        add("Spring", "spring framework", "spring mvc", "spring security", "spring data");
        add("Hibernate", "hibernate", "jpa");
        add("SQL", "sql", "plsql", "pl/sql");
        add("MySQL", "mysql");
        add("PostgreSQL", "postgresql", "postgres");
        add("MongoDB", "mongodb", "mongo db");
        add("Oracle", "oracle db", "oracle database");
        add("Python", "python");
        add("JavaScript", "javascript", "es6");
        add("TypeScript", "typescript");
        add("React", "react", "react.js", "reactjs");
        add("Angular", "angular", "angularjs");
        add("Node.js", "node.js", "nodejs", "node js");
        add("Express", "express.js", "expressjs");
        add("HTML", "html", "html5");
        add("CSS", "css", "css3");
        add("Bootstrap", "bootstrap");
        add("Tailwind CSS", "tailwind", "tailwindcss");
        add("Thymeleaf", "thymeleaf");
        add("C", "c programming", "c language", "programming in c");
        add("C++", "c++", "cpp");
        add("C#", "c#", ".net", "asp.net", "dotnet");
        add("Go", "golang");
        add("Kotlin", "kotlin");
        add("Android", "android");
        add("Flutter", "flutter");
        add("Git", "git");
        add("GitHub", "github");
        add("Docker", "docker");
        add("Kubernetes", "kubernetes", "k8s");
        add("AWS", "aws", "amazon web services");
        add("Azure", "azure", "microsoft azure");
        add("Google Cloud", "gcp", "google cloud");
        add("Linux", "linux", "unix");
        add("REST API", "rest api", "rest apis", "restful", "rest services");
        add("Microservices", "microservices", "micro services");
        add("Maven", "maven");
        add("JUnit", "junit");
        add("Selenium", "selenium");
        add("Software Testing", "software testing", "manual testing", "automation testing");
        add("Data Structures", "data structures", "dsa");
        add("Algorithms", "algorithms");
        add("OOP", "oop", "oops", "object oriented", "object-oriented");
        add("DBMS", "dbms", "database management");
        add("Operating Systems", "operating systems", "operating system");
        add("Computer Networks", "computer networks", "computer networking", "networking");
        add("Machine Learning", "machine learning", "ml");
        add("Deep Learning", "deep learning");
        add("Artificial Intelligence", "artificial intelligence");
        add("NLP", "nlp", "natural language processing");
        add("Data Analysis", "data analysis", "data analytics");
        add("TensorFlow", "tensorflow");
        add("PyTorch", "pytorch");
        add("Pandas", "pandas");
        add("NumPy", "numpy");
        add("Power BI", "power bi", "powerbi");
        add("Tableau", "tableau");
        add("Excel", "excel", "ms excel");
        add("MATLAB", "matlab");
        add("Embedded Systems", "embedded systems", "embedded c");
        add("IoT", "iot", "internet of things");
        add("VLSI", "vlsi");
        add("Verilog", "verilog");
        add("Arduino", "arduino");
        add("AutoCAD", "autocad");
        add("Figma", "figma");
    }

    private static void add(String name, String... spellings) {
        CATALOGUE.put(name, List.of(spellings));
    }

    // One compiled pattern per spelling. A spelling only counts as a whole word:
    // "java" does not match inside "javascript", "sql" does not match inside "mysql".
    private static final Map<Pattern, String> PATTERNS = new LinkedHashMap<>();
    // Any spelling (or the canonical name itself) -> canonical name
    private static final Map<String, String> CANONICAL = new LinkedHashMap<>();

    static {
        for (Map.Entry<String, List<String>> e : CATALOGUE.entrySet()) {
            CANONICAL.put(e.getKey().toLowerCase(Locale.ROOT), e.getKey());
            for (String spelling : e.getValue()) {
                CANONICAL.putIfAbsent(spelling, e.getKey());
                PATTERNS.put(Pattern.compile("(?<![a-z0-9+#.])" + Pattern.quote(spelling) + "(?![a-z0-9+#])"),
                        e.getKey());
            }
        }
    }

    public record Match(int percent, List<String> matched, List<String> missing) {
    }

    // Skills from the catalogue that appear in the given text (e.g. a resume)
    public List<String> extractSkills(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        String lower = text.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        Set<String> found = new LinkedHashSet<>();
        for (Map.Entry<Pattern, String> e : PATTERNS.entrySet()) {
            if (!found.contains(e.getValue()) && e.getKey().matcher(lower).find()) {
                found.add(e.getValue());
            }
        }
        return new ArrayList<>(found);
    }

    // "reactjs" -> "React"; anything not in the catalogue is kept as typed
    public String canonical(String skill) {
        String key = skill.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        return CANONICAL.getOrDefault(key, skill.trim());
    }

    // Tidies a typed skills list: canonical names, no blanks or duplicates
    public String normalise(String csv) {
        return SkillCsv.join(SkillCsv.split(csv).stream().map(this::canonical).toList());
    }

    // null when the job lists no required skills (nothing to score against)
    public Match match(Student student, Job job) {
        List<String> required = job.getRequiredSkillList().stream().map(this::canonical).toList();
        if (required.isEmpty()) {
            return null;
        }
        Set<String> have = new LinkedHashSet<>();
        for (String s : student.getSkillList()) {
            have.add(canonical(s).toLowerCase(Locale.ROOT));
        }
        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (String skill : required) {
            (have.contains(skill.toLowerCase(Locale.ROOT)) ? matched : missing).add(skill);
        }
        int percent = (int) Math.round(matched.size() * 100.0 / required.size());
        return new Match(percent, matched, missing);
    }

    // Catalogue names, for the "suggested skills" hint on forms
    public List<String> catalogue() {
        return List.copyOf(CATALOGUE.keySet());
    }
}
