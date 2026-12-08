package com.placement.portal.service;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Student;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

// Excel and PDF downloads of the admin lists
@Service
public class ExportService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private record Column<T>(String title, int width, Function<T, Object> value) {
    }

    private static final List<Column<Application>> APPLICATION_COLUMNS = List.of(
            new Column<>("Student", 22, a -> a.getStudent().getName()),
            new Column<>("Roll number", 13, a -> a.getStudent().getRollNumber()),
            new Column<>("Department", 24, a -> a.getStudent().getDepartment()),
            new Column<>("CGPA", 6, a -> a.getStudent().getCgpa()),
            new Column<>("Company", 18, a -> a.getJob().getCompany().getName()),
            new Column<>("Job", 22, a -> a.getJob().getJobTitle()),
            new Column<>("Applied on", 12, Application::getApplicationDate),
            new Column<>("Status", 14, a -> a.getStatus().getLabel()));

    // --- Excel ---

    public byte[] applicationsXlsx(List<Application> applications) {
        return xlsx("Applications", APPLICATION_COLUMNS, applications);
    }

    public byte[] studentsXlsx(List<Student> students, Set<Long> placedIds) {
        List<Column<Student>> columns = List.of(
                new Column<>("Roll number", 13, Student::getRollNumber),
                new Column<>("Name", 22, Student::getName),
                new Column<>("Email", 28, Student::getEmail),
                new Column<>("Phone", 12, Student::getPhone),
                new Column<>("Department", 26, Student::getDepartment),
                new Column<>("Batch", 7, Student::getBatchYear),
                new Column<>("CGPA", 6, Student::getCgpa),
                new Column<>("Active backlogs", 9, Student::getActiveBacklogs),
                new Column<>("Skills", 36, Student::getSkills),
                new Column<>("Resume", 8, s -> s.hasResume() ? "Yes" : "No"),
                new Column<>("Placed", 8, s -> placedIds.contains(s.getId()) ? "Yes" : "No"));
        return xlsx("Students", columns, students);
    }

    private static <T> byte[] xlsx(String sheetName, List<Column<T>> columns, List<T> rows) {
        try (XSSFWorkbook book = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = book.createSheet(sheetName);
            CreationHelper helper = book.getCreationHelper();

            Font bold = book.createFont();
            bold.setBold(true);
            bold.setColor(IndexedColors.WHITE.getIndex());
            CellStyle head = book.createCellStyle();
            head.setFont(bold);
            head.setFillForegroundColor(IndexedColors.ROYAL_BLUE.getIndex());
            head.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            CellStyle date = book.createCellStyle();
            date.setDataFormat(helper.createDataFormat().getFormat("dd mmm yyyy"));

            Row header = sheet.createRow(0);
            for (int c = 0; c < columns.size(); c++) {
                Cell cell = header.createCell(c);
                cell.setCellValue(columns.get(c).title());
                cell.setCellStyle(head);
                sheet.setColumnWidth(c, columns.get(c).width() * 256);
            }
            int r = 1;
            for (T item : rows) {
                Row row = sheet.createRow(r++);
                for (int c = 0; c < columns.size(); c++) {
                    Object v = columns.get(c).value().apply(item);
                    Cell cell = row.createCell(c);
                    if (v instanceof Number n) {
                        cell.setCellValue(n.doubleValue());
                    } else if (v instanceof LocalDate d) {
                        cell.setCellValue(d);
                        cell.setCellStyle(date);
                    } else if (v != null) {
                        // a leading = + - @ would make Excel treat the text as a formula
                        String text = v.toString();
                        cell.setCellValue(text.matches("^[=+\\-@].*") ? "'" + text : text);
                    }
                }
            }
            sheet.createFreezePane(0, 1);
            if (!rows.isEmpty()) {
                sheet.setAutoFilter(new CellRangeAddress(0, rows.size(), 0, columns.size() - 1));
            }
            book.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // --- PDF (landscape A4 table) ---

    public byte[] applicationsPdf(List<Application> applications, String subtitle) {
        PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        PDRectangle size = new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth());
        float margin = 36;
        float rowHeight = 16;
        float fontSize = 8.5f;
        int total = APPLICATION_COLUMNS.stream().mapToInt(Column::width).sum();
        float tableWidth = size.getWidth() - 2 * margin;
        float[] widths = new float[APPLICATION_COLUMNS.size()];
        for (int i = 0; i < widths.length; i++) {
            widths[i] = tableWidth * APPLICATION_COLUMNS.get(i).width() / total;
        }

        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            List<List<Application>> pages = new ArrayList<>();
            int firstPageRows = (int) ((size.getHeight() - 2 * margin - 60) / rowHeight) - 1;
            int otherPageRows = (int) ((size.getHeight() - 2 * margin - 20) / rowHeight) - 1;
            for (int i = 0; i < applications.size() || pages.isEmpty(); ) {
                int take = pages.isEmpty() ? firstPageRows : otherPageRows;
                pages.add(applications.subList(i, Math.min(i + take, applications.size())));
                i += take;
            }
            for (int p = 0; p < pages.size(); p++) {
                PDPage page = new PDPage(size);
                doc.addPage(page);
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    float y = size.getHeight() - margin;
                    if (p == 0) {
                        text(cs, bold, 16, margin, y - 14, "Placement applications");
                        text(cs, regular, 9, margin, y - 30,
                                safe(subtitle + " - " + applications.size() + " application(s), exported "
                                        + LocalDateTime.now().format(STAMP)));
                        y -= 50;
                    }
                    // header row
                    cs.setNonStrokingColor(new Color(37, 99, 235));
                    cs.addRect(margin, y - rowHeight, tableWidth, rowHeight);
                    cs.fill();
                    cs.setNonStrokingColor(Color.WHITE);
                    float x = margin;
                    for (int c = 0; c < widths.length; c++) {
                        text(cs, bold, fontSize, x + 3, y - 11, fit(APPLICATION_COLUMNS.get(c).title(), bold, fontSize, widths[c] - 6));
                        x += widths[c];
                    }
                    y -= rowHeight;
                    int n = 0;
                    for (Application a : pages.get(p)) {
                        if (n++ % 2 == 1) {
                            cs.setNonStrokingColor(new Color(241, 245, 249));
                            cs.addRect(margin, y - rowHeight, tableWidth, rowHeight);
                            cs.fill();
                        }
                        cs.setNonStrokingColor(new Color(15, 23, 42));
                        x = margin;
                        for (int c = 0; c < widths.length; c++) {
                            Object v = APPLICATION_COLUMNS.get(c).value().apply(a);
                            String s = v instanceof LocalDate d ? d.format(DAY) : v == null ? "" : v.toString();
                            text(cs, regular, fontSize, x + 3, y - 11, fit(safe(s), regular, fontSize, widths[c] - 6));
                            x += widths[c];
                        }
                        y -= rowHeight;
                    }
                    if (applications.isEmpty()) {
                        cs.setNonStrokingColor(Color.GRAY);
                        text(cs, regular, 10, margin + 3, y - 14, "No applications match these filters.");
                    }
                    cs.setNonStrokingColor(Color.GRAY);
                    text(cs, regular, 8, size.getWidth() - margin - 60, margin / 2,
                            "Page " + (p + 1) + " of " + pages.size());
                }
            }
            doc.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void text(PDPageContentStream cs, PDType1Font font, float size, float x, float y, String s)
            throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(s);
        cs.endText();
    }

    // Shorten with "..." so the text stays inside its column
    private static String fit(String s, PDType1Font font, float size, float width) throws IOException {
        if (font.getStringWidth(s) / 1000 * size <= width) {
            return s;
        }
        String cut = s;
        while (!cut.isEmpty() && font.getStringWidth(cut + "...") / 1000 * size > width) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut + "...";
    }

    // The standard PDF fonts only cover WinAnsi (cp1252): replace anything else
    static String safe(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length());
        java.nio.charset.CharsetEncoder enc = java.nio.charset.Charset.forName("windows-1252").newEncoder();
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            String ch = new String(Character.toChars(cp));
            if (cp >= 0x20 && enc.canEncode(ch)) {
                sb.append(ch);
            } else if (Character.isWhitespace(cp)) {
                sb.append(' ');
            } else {
                sb.append('?');
            }
            i += Character.charCount(cp);
        }
        return sb.toString();
    }
}
