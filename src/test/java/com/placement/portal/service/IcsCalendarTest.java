package com.placement.portal.service;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Company;
import com.placement.portal.entity.Interview;
import com.placement.portal.entity.Job;
import com.placement.portal.entity.Student;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IcsCalendarTest {

    private Interview interview(String location, String notes) {
        Student student = new Student("21CSE002", "Priya", "priya@student.com", "x", "9876543211",
                "Computer Science Engineering", 8.0);
        Company company = new Company("Zoho, Inc", "hr@zoho.com", "Chennai", "Product company");
        Job job = new Job("Software Developer", "Build products", "Chennai", 8.0, 7.5,
                LocalDate.now().plusDays(10), company);
        Application app = new Application(student, job, LocalDate.now(), Application.Status.SHORTLISTED);
        return new Interview(app, Application.Status.TECHNICAL, LocalDateTime.of(2027, 1, 15, 10, 0), 45,
                Interview.Mode.IN_PERSON, location, notes, "admin@college.edu");
    }

    private static String text(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8);
    }

    @Test
    void escapesSpecialCharacters() {
        assertEquals("a\\, b\\; c\\\\d\\ne", IcsCalendar.escape("a, b; c\\d\ne"));
        assertEquals("", IcsCalendar.escape(null));
    }

    @Test
    void buildsAnEventInUtcWithAReminder() {
        String ics = text(IcsCalendar.build(interview("Block A, Room 204", null), ZoneId.of("Asia/Kolkata"), "example.edu"));
        assertTrue(ics.startsWith("BEGIN:VCALENDAR\r\n"));
        assertTrue(ics.contains("METHOD:PUBLISH\r\n"));
        assertTrue(ics.contains("DTSTART:20270115T043000Z\r\n"), "10:00 IST is 04:30 UTC");
        assertTrue(ics.contains("DTEND:20270115T051500Z\r\n"));
        assertTrue(ics.contains("LOCATION:Block A\\, Room 204\r\n"));
        assertTrue(ics.contains("@example.edu\r\n"));
        assertTrue(ics.contains("BEGIN:VALARM"));
        assertTrue(ics.endsWith("END:VCALENDAR\r\n"));
    }

    @Test
    void cancellationBumpsTheSequenceAndDropsTheReminder() {
        Interview i = interview("Room 1", null);
        i.cancel();
        String ics = text(IcsCalendar.build(i, ZoneId.of("UTC"), "example.edu"));
        assertTrue(ics.contains("METHOD:CANCEL\r\n"));
        assertTrue(ics.contains("STATUS:CANCELLED\r\n"));
        assertTrue(ics.contains("SEQUENCE:1\r\n"));
        assertFalse(ics.contains("VALARM"));
    }

    @Test
    void foldsLongLinesAt75Bytes() {
        String ics = text(IcsCalendar.build(interview("Room 1", "Bring your ID card. ".repeat(20) + "ü".repeat(40)),
                ZoneId.of("UTC"), "example.edu"));
        for (String line : ics.split("\r\n")) {
            assertTrue(line.getBytes(StandardCharsets.UTF_8).length <= 75, "too long: " + line);
        }
        // unfolding (remove CRLF + space) gives the original text back
        String unfolded = ics.replace("\r\n ", "");
        assertTrue(unfolded.contains("Bring your ID card. Bring your ID card."));
        assertTrue(unfolded.contains("ü".repeat(40)));
    }
}
