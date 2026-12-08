package com.placement.portal.service;

import com.placement.portal.entity.Interview;
import com.placement.portal.entity.Job;

import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

// Builds an iCalendar (.ics, RFC 5545) event for an interview, so the student can add it
// to Google Calendar, Outlook or Apple Calendar with one click. Times are written in UTC.
public final class IcsCalendar {

    private static final DateTimeFormatter UTC = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");

    private IcsCalendar() {
    }

    public static byte[] build(Interview interview, ZoneId zone, String host) {
        Job job = interview.getApplication().getJob();
        String title = interview.getRound().getLabel() + " - " + job.getJobTitle() + " at " + job.getCompany().getName();
        StringBuilder description = new StringBuilder()
                .append(interview.getMode().getLabel()).append(" interview for ")
                .append(job.getJobTitle()).append(" (").append(job.getCompany().getName()).append(").");
        if (interview.getNotes() != null && !interview.getNotes().isBlank()) {
            description.append("\n").append(interview.getNotes());
        }

        StringBuilder ics = new StringBuilder();
        line(ics, "BEGIN:VCALENDAR");
        line(ics, "VERSION:2.0");
        line(ics, "PRODID:-//College Placement Portal//Interviews//EN");
        line(ics, "CALSCALE:GREGORIAN");
        line(ics, "METHOD:" + (interview.isCancelled() ? "CANCEL" : "PUBLISH"));
        line(ics, "BEGIN:VEVENT");
        line(ics, "UID:interview-" + interview.getId() + "@" + host);
        line(ics, "SEQUENCE:" + interview.getSequence());
        line(ics, "DTSTAMP:" + utc(ZonedDateTime.now(zone)));
        line(ics, "DTSTART:" + utc(interview.getStartsAt().atZone(zone)));
        line(ics, "DTEND:" + utc(interview.getEndsAt().atZone(zone)));
        line(ics, "SUMMARY:" + escape(title));
        line(ics, "LOCATION:" + escape(interview.getLocation()));
        line(ics, "DESCRIPTION:" + escape(description.toString()));
        line(ics, "STATUS:" + (interview.isCancelled() ? "CANCELLED" : "CONFIRMED"));
        if (!interview.isCancelled()) {
            line(ics, "BEGIN:VALARM");
            line(ics, "ACTION:DISPLAY");
            line(ics, "DESCRIPTION:" + escape(title));
            line(ics, "TRIGGER:-PT30M");
            line(ics, "END:VALARM");
        }
        line(ics, "END:VEVENT");
        line(ics, "END:VCALENDAR");
        return ics.toString().getBytes(StandardCharsets.UTF_8);
    }

    public static String fileName(Interview interview) {
        return "interview-" + interview.getId() + ".ics";
    }

    private static String utc(ZonedDateTime time) {
        return time.withZoneSameInstant(ZoneOffset.UTC).format(UTC);
    }

    // Text values escape backslash, semicolon, comma and new lines
    static String escape(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,")
                .replace("\r\n", "\\n").replace("\n", "\\n").replace("\r", "");
    }

    // Lines end with CRLF and are folded at 75 bytes (continuation lines start with a space)
    private static void line(StringBuilder out, String content) {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        if (bytes.length <= 75) {
            out.append(content).append("\r\n");
            return;
        }
        StringBuilder current = new StringBuilder();
        int currentBytes = 0;
        int limit = 75;
        for (int i = 0; i < content.length();) {
            int cp = content.codePointAt(i);
            String ch = new String(Character.toChars(cp));
            int len = ch.getBytes(StandardCharsets.UTF_8).length;
            if (currentBytes + len > limit) {
                out.append(current).append("\r\n ");
                current.setLength(0);
                currentBytes = 0;
                limit = 74; // the leading space counts toward the next line's 75
            }
            current.append(ch);
            currentBytes += len;
            i += Character.charCount(cp);
        }
        out.append(current).append("\r\n");
    }
}
