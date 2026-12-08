package com.placement.portal.service;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Interview;
import com.placement.portal.entity.Job;
import com.placement.portal.entity.Recruiter;
import com.placement.portal.entity.Student;
import com.placement.portal.repository.StudentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

// Decides WHAT each email (and in-app bell notification) says and who gets it;
// MailService does the sending, BellService stores the bell notifications.
// The text is built here (on the request thread, while the data is loaded) and only
// the finished HTML goes to the background sender.
@Service
public class NotificationService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private final MailService mailService;
    private final ITemplateEngine templateEngine;
    private final StudentRepository studentRepository;
    private final EligibilityService eligibilityService;
    private final BellService bell;
    private final String baseUrl;

    public NotificationService(MailService mailService, ITemplateEngine templateEngine,
            StudentRepository studentRepository, EligibilityService eligibilityService, BellService bell,
            @Value("${portal.base-url:http://localhost:8080}") String baseUrl) {
        this.bell = bell;
        this.mailService = mailService;
        this.templateEngine = templateEngine;
        this.studentRepository = studentRepository;
        this.eligibilityService = eligibilityService;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    // --- Students ---

    public void applicationSubmitted(Application application) {
        Job job = application.getJob();
        Student student = application.getStudent();
        Email email = new Email("Application received", student.getName())
                .line("Your application for " + job.getJobTitle() + " at " + job.getCompany().getName()
                        + " has been received.")
                .line("We will email you each time it moves to the next round.")
                .button("Track my applications", baseUrl + "/student/applications");
        send(student.getEmail(), "Application received: " + job.getJobTitle() + " at " + job.getCompany().getName(),
                email);
        bell.toRecruiters(job.getCompany().getId(),
                student.getName() + " applied for " + job.getJobTitle(), "/recruiter/jobs/" + job.getId());
    }

    public void statusChanged(Application application, Application.Status from, Application.Status to, String note) {
        Job job = application.getJob();
        Student student = application.getStudent();
        String role = job.getJobTitle() + " at " + job.getCompany().getName();
        Email email;
        String subject;
        switch (to) {
            case SELECTED -> {
                subject = "Congratulations! You have been selected for " + role;
                email = new Email("You're selected! 🎉", student.getName())
                        .line("Congratulations! " + job.getCompany().getName() + " has selected you for the role of "
                                + job.getJobTitle() + " (" + job.getSalary() + ").")
                        .line("The placement cell will contact you about the offer letter and next steps.");
            }
            case REJECTED -> {
                subject = "Update on your application for " + role;
                email = new Email("Application update", student.getName())
                        .line("Thank you for your interest in " + role + ". After the " + from.getLabel()
                                + " stage, the company has decided not to move forward with your application.")
                        .line("Please keep applying - new openings are posted regularly on the portal.");
            }
            case SHORTLISTED -> {
                subject = "You have been shortlisted for " + role;
                email = new Email("You're shortlisted", student.getName())
                        .line("Good news! You have been shortlisted for " + role + ".")
                        .line("Watch your inbox for details of the next round.");
            }
            default -> {
                subject = "Next round: " + to.getLabel() + " for " + role;
                email = new Email("You've moved to the " + to.getLabel(), student.getName())
                        .line("You have cleared the " + from.getLabel() + " and moved to the " + to.getLabel()
                                + " for " + role + ".")
                        .line("All the best!");
            }
        }
        if (note != null && !note.isBlank()) {
            email.line("Message from the placement team: \"" + note.trim() + "\"");
        }
        email.button("View my applications", baseUrl + "/student/applications");
        send(student.getEmail(), subject, email);
        bell.toStudent(student.getId(), switch (to) {
            case SELECTED -> "🎉 You are selected for " + role + "!";
            case REJECTED -> "Your application for " + role + " was not taken forward";
            default -> "You moved to " + to.getLabel() + " for " + role;
        }, "/student/applications");
    }

    public void applicationWithdrawn(Application application, String reason) {
        Job job = application.getJob();
        String text = application.getStudent().getName() + " withdrew from " + job.getJobTitle() + " at "
                + job.getCompany().getName() + (reason == null || reason.isBlank() ? "" : " (" + reason.trim() + ")");
        bell.toAdmins(text, "/admin/applications?jobId=" + job.getId());
        bell.toRecruiters(job.getCompany().getId(), text, "/recruiter/jobs/" + job.getId());
    }

    // Tells every student who can apply that a new job has been posted. Returns how many were told.
    public int newJobPosted(Job job) {
        int count = 0;
        for (Student student : studentRepository.findAll()) {
            if (eligibilityService.check(student, job).isEmpty()) {
                Email email = new Email("New job you can apply for", student.getName())
                        .line(job.getCompany().getName() + " is hiring for " + job.getJobTitle() + " in "
                                + job.getLocation() + " (" + job.getSalary() + ").")
                        .line("You meet all the eligibility criteria. Apply before "
                                + job.getDeadline().format(DATE) + ".")
                        .button("View the job", baseUrl + "/student/jobs/" + job.getId());
                send(student.getEmail(), "New opening: " + job.getJobTitle() + " at " + job.getCompany().getName(),
                        email);
                bell.toStudent(student.getId(), "New job you can apply for: " + job.getJobTitle() + " at "
                        + job.getCompany().getName(), "/student/jobs/" + job.getId());
                count++;
            }
        }
        return count;
    }

    public void deadlineReminder(Student student, Job job, long daysLeft) {
        String when = daysLeft == 0 ? "today" : daysLeft == 1 ? "tomorrow" : "in " + daysLeft + " days";
        Email email = new Email("Applications close " + when, student.getName())
                .line("Applications for " + job.getJobTitle() + " at " + job.getCompany().getName() + " ("
                        + job.getSalary() + ") close " + when + ", on " + job.getDeadline().format(DATE) + ".")
                .line("You are eligible and have not applied yet.")
                .button("Apply now", baseUrl + "/student/jobs/" + job.getId());
        send(student.getEmail(), "Closing " + when + ": " + job.getJobTitle() + " at " + job.getCompany().getName(),
                email);
        bell.toStudent(student.getId(), "⏰ Applications for " + job.getJobTitle() + " at " + job.getCompany().getName()
                + " close " + when, "/student/jobs/" + job.getId());
    }

    // --- Interviews ---

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy 'at' hh:mm a");

    public void interviewScheduled(Interview interview, byte[] ics) {
        Application application = interview.getApplication();
        Job job = application.getJob();
        Student student = application.getStudent();
        String role = job.getJobTitle() + " at " + job.getCompany().getName();
        Email email = new Email(interview.getRound().getLabel() + " scheduled", student.getName())
                .line("Your " + interview.getRound().getLabel() + " for " + role + " has been scheduled.")
                .highlight("When", interview.getStartsAt().format(WHEN))
                .line("Duration: " + interview.getDurationMinutes() + " minutes · "
                        + interview.getMode().getLabel() + " · "
                        + (interview.getMode() == Interview.Mode.ONLINE ? "Link: " : "Venue: ") + interview.getLocation());
        if (interview.getNotes() != null) {
            email.line("Notes: " + interview.getNotes());
        }
        email.footnote("The attached calendar invite (" + IcsCalendar.fileName(interview)
                + ") adds this interview to Google Calendar, Outlook or Apple Calendar.")
                .button("View my applications", baseUrl + "/student/applications");
        send(student.getEmail(), "Interview scheduled: " + interview.getRound().getLabel() + " for " + role, email,
                new MailService.Attachment(IcsCalendar.fileName(interview), "text/calendar; charset=UTF-8; method=PUBLISH", ics));
        bell.toStudent(student.getId(), "📅 " + interview.getRound().getLabel() + " for " + role + " on "
                + interview.getStartsAt().format(DateTimeFormatter.ofPattern("dd MMM, hh:mm a")), "/student/applications");
    }

    public void interviewCancelled(Interview interview, byte[] ics) {
        Application application = interview.getApplication();
        Job job = application.getJob();
        Student student = application.getStudent();
        String role = job.getJobTitle() + " at " + job.getCompany().getName();
        Email email = new Email("Interview cancelled", student.getName())
                .line("Your " + interview.getRound().getLabel() + " for " + role + " on "
                        + interview.getStartsAt().format(WHEN) + " has been cancelled.")
                .line("If it is rescheduled you will get a new invite.")
                .footnote("Open the attached calendar file to remove the interview from your calendar.");
        send(student.getEmail(), "Interview cancelled: " + interview.getRound().getLabel() + " for " + role, email,
                new MailService.Attachment(IcsCalendar.fileName(interview), "text/calendar; charset=UTF-8; method=CANCEL", ics));
        bell.toStudent(student.getId(), "Interview cancelled: " + interview.getRound().getLabel() + " for " + role,
                "/student/applications");
    }

    public void studentAccountCreated(Student student, String temporaryPassword) {
        Email email = new Email("Your placement portal account", student.getName())
                .line("The college placement cell has created your Placement Portal account (roll number "
                        + student.getRollNumber() + ").")
                .line("Sign in with your email address and this temporary password, then set your own password "
                        + "with \"Forgot password\" on the sign-in page:")
                .highlight("Temporary password", temporaryPassword)
                .button("Sign in", baseUrl + "/student/login");
        send(student.getEmail(), "Your Placement Portal account", email);
    }

    // --- Accounts ---

    public void passwordResetCode(String to, String name, String code, int minutes) {
        Email email = new Email("Your password reset code", name)
                .line("Use this code to reset your Placement Portal password.")
                .highlight("One-time code", code)
                .footnote("The code expires in " + minutes + " minutes. If you did not ask to reset your "
                        + "password, you can ignore this email - your password has not changed.");
        send(to, "Your password reset code: " + code, email);
    }

    public void recruiterInvite(Recruiter recruiter, String temporaryPassword) {
        Email email = new Email("Your recruiter account is ready", recruiter.getName())
                .line("The college placement cell has created a recruiter account for you at "
                        + recruiter.getCompany().getName() + ".")
                .line("You can see the students who applied to your company's jobs, open their resumes and "
                        + "move them through your interview rounds.")
                .line("Sign in with your email address and this temporary password, then change it with "
                        + "\"Forgot password\" on the sign-in page:")
                .highlight("Temporary password", temporaryPassword)
                .button("Sign in", baseUrl + "/recruiter/login");
        send(recruiter.getEmail(), "Your Placement Portal recruiter account", email);
    }

    // --- Rendering ---

    private void send(String to, String subject, Email email) {
        send(to, subject, email, null);
    }

    private void send(String to, String subject, Email email, MailService.Attachment attachment) {
        Context context = new Context();
        context.setVariable("heading", email.heading);
        context.setVariable("name", email.name);
        context.setVariable("lines", email.lines);
        context.setVariable("highlightLabel", email.highlightLabel);
        context.setVariable("highlight", email.highlight);
        context.setVariable("buttonText", email.buttonText);
        context.setVariable("buttonUrl", email.buttonUrl);
        context.setVariable("footnote", email.footnote);
        String html = templateEngine.process("email/message", context);
        if (attachment == null) {
            mailService.send(to, subject, html);
        } else {
            mailService.send(to, subject, html, attachment);
        }
    }

    // The parts of one email, filled in with a small builder
    private static final class Email {
        private final String heading;
        private final String name;
        private final List<String> lines = new ArrayList<>();
        private String highlightLabel;
        private String highlight;
        private String buttonText;
        private String buttonUrl;
        private String footnote;

        Email(String heading, String name) {
            this.heading = heading;
            this.name = name;
        }

        Email line(String text) {
            lines.add(text);
            return this;
        }

        Email highlight(String label, String text) {
            this.highlightLabel = label;
            this.highlight = text;
            return this;
        }

        Email button(String text, String url) {
            this.buttonText = text;
            this.buttonUrl = url;
            return this;
        }

        Email footnote(String text) {
            this.footnote = text;
            return this;
        }
    }
}
