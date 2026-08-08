package utilities;

import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Writes the results of comparing the source spreadsheet against the
 * site into a shareable workbook.
 *
 * Four sheets, because three different kinds of problem get mixed up
 * otherwise. A practice that is not on the site at all is a content
 * question. A field that differs is a data question. A field summary
 * shows whether one column is wrong everywhere, which is a very
 * different conversation from a handful of scattered edits.
 */
public class BpVerificationReporter {

    /**
     * One field that did not match.
     */
    public static class Mismatch {

        public final String practice;
        public final String id;
        public final String field;
        public final String expected;
        public final String actual;

        public Mismatch(String practice, String id, String field,
                        String expected, String actual) {

            this.practice = practice;
            this.id = id;
            this.field = field;
            this.expected = expected;
            this.actual = actual;
        }
    }

    /**
     * A practice that could not be opened for checking.
     */
    public static class NotVerified {

        public final String practice;
        public final String reason;
        public final String detail;

        public NotVerified(String practice, String reason, String detail) {

            this.practice = practice;
            this.reason = reason;
            this.detail = detail;
        }
    }

    public static String write(List<Mismatch> mismatches,
                               List<NotVerified> notVerified,
                               String[][] summary) {

        return write(mismatches, notVerified, summary, "bp");
    }

    /**
     * The prefix names the workbook, so a policy run and a best practice
     * run do not produce files that look alike in the same folder.
     */
    public static String write(List<Mismatch> mismatches,
                               List<NotVerified> notVerified,
                               String[][] summary,
                               String prefix) {

        String stamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));

        File dir = new File("test-output/reports");

        if (!dir.exists()) {

            dir.mkdirs();
        }

        File file = new File(dir,
                prefix + "_verification_" + stamp + ".xlsx");

        try (Workbook workbook = new XSSFWorkbook();
             FileOutputStream out = new FileOutputStream(file)) {

            CellStyle header = headerStyle(workbook);
            CellStyle wrap = wrapStyle(workbook);
            CellStyle label = labelStyle(workbook);

            writeSummary(workbook, summary, label, header);

            writeMismatches(workbook, mismatches, header, wrap);

            writeFieldSummary(workbook, mismatches, header);

            writeNotVerified(workbook, notVerified, header, wrap);

            workbook.write(out);

            return file.getAbsolutePath();

        } catch (Exception e) {

            System.out.println("Could not write the verification report : "
                    + e.getMessage());

            return null;
        }
    }

    private static void writeSummary(Workbook workbook,
                                     String[][] lines,
                                     CellStyle label,
                                     CellStyle header) {

        Sheet sheet = workbook.createSheet("Summary");

        Row title = sheet.createRow(0);

        Cell cell = title.createCell(0);

        cell.setCellValue("Best Practice Data Verification");

        cell.setCellStyle(header);

        int rowNum = 2;

        for (String[] line : lines) {

            Row row = sheet.createRow(rowNum++);

            Cell name = row.createCell(0);

            name.setCellValue(line[0]);

            name.setCellStyle(label);

            row.createCell(1).setCellValue(line[1]);
        }

        sheet.setColumnWidth(0, 10000);
        sheet.setColumnWidth(1, 14000);
    }

    private static void writeMismatches(Workbook workbook,
                                        List<Mismatch> rows,
                                        CellStyle header,
                                        CellStyle wrap) {

        Sheet sheet = workbook.createSheet("Field Mismatches");

        String[] columns = { "S.No", "Practice", "ID", "Field",
                "Expected (sheet)", "Actual (site)" };

        Row head = sheet.createRow(0);

        for (int i = 0; i < columns.length; i++) {

            Cell cell = head.createCell(i);

            cell.setCellValue(columns[i]);

            cell.setCellStyle(header);
        }

        int rowNum = 1;

        for (Mismatch item : rows) {

            Row row = sheet.createRow(rowNum);

            row.createCell(0).setCellValue(rowNum);

            Cell practice = row.createCell(1);
            practice.setCellValue(item.practice);
            practice.setCellStyle(wrap);

            row.createCell(2).setCellValue(item.id);
            row.createCell(3).setCellValue(item.field);

            Cell expected = row.createCell(4);
            expected.setCellValue(trim(item.expected));
            expected.setCellStyle(wrap);

            Cell actual = row.createCell(5);
            actual.setCellValue(trim(item.actual));
            actual.setCellStyle(wrap);

            rowNum++;
        }

        sheet.setColumnWidth(0, 2000);
        sheet.setColumnWidth(1, 16000);
        sheet.setColumnWidth(2, 3000);
        sheet.setColumnWidth(3, 5000);
        sheet.setColumnWidth(4, 18000);
        sheet.setColumnWidth(5, 18000);

        if (rowNum > 1) {

            sheet.createFreezePane(0, 1);
        }
    }

    /**
     * How many mismatches each field produced.
     *
     * A field failing on nearly every practice usually means the
     * comparison itself is wrong, or that column is not maintained. A
     * field failing on three practices means three practices need
     * editing. Separating those saves a lot of wasted investigation.
     */
    private static void writeFieldSummary(Workbook workbook,
                                          List<Mismatch> rows,
                                          CellStyle header) {

        Sheet sheet = workbook.createSheet("By Field");

        Map<String, Integer> counts = new LinkedHashMap<>();

        for (Mismatch item : rows) {

            counts.put(item.field,
                    counts.getOrDefault(item.field, 0) + 1);
        }

        Row head = sheet.createRow(0);

        String[] columns = { "Field", "Mismatches" };

        for (int i = 0; i < columns.length; i++) {

            Cell cell = head.createCell(i);

            cell.setCellValue(columns[i]);

            cell.setCellStyle(header);
        }

        int rowNum = 1;

        for (Map.Entry<String, Integer> entry : counts.entrySet()) {

            Row row = sheet.createRow(rowNum++);

            row.createCell(0).setCellValue(entry.getKey());

            row.createCell(1).setCellValue(entry.getValue());
        }

        sheet.setColumnWidth(0, 8000);
        sheet.setColumnWidth(1, 4000);
    }

    private static void writeNotVerified(Workbook workbook,
                                         List<NotVerified> rows,
                                         CellStyle header,
                                         CellStyle wrap) {

        Sheet sheet = workbook.createSheet("Not Verified");

        String[] columns = { "S.No", "Practice", "Reason", "Detail" };

        Row head = sheet.createRow(0);

        for (int i = 0; i < columns.length; i++) {

            Cell cell = head.createCell(i);

            cell.setCellValue(columns[i]);

            cell.setCellStyle(header);
        }

        int rowNum = 1;

        for (NotVerified item : rows) {

            Row row = sheet.createRow(rowNum);

            row.createCell(0).setCellValue(rowNum);

            Cell practice = row.createCell(1);
            practice.setCellValue(item.practice);
            practice.setCellStyle(wrap);

            row.createCell(2).setCellValue(item.reason);

            Cell detail = row.createCell(3);
            detail.setCellValue(trim(item.detail));
            detail.setCellStyle(wrap);

            rowNum++;
        }

        sheet.setColumnWidth(0, 2000);
        sheet.setColumnWidth(1, 16000);
        sheet.setColumnWidth(2, 8000);
        sheet.setColumnWidth(3, 18000);
    }

    /**
     * Excel refuses a cell over 32,767 characters, and some descriptions
     * run long enough to matter.
     */
    private static String trim(String value) {

        if (value == null) {

            return "";
        }

        return value.length() > 32000
                ? value.substring(0, 32000) + " ... [truncated]"
                : value;
    }

    private static CellStyle headerStyle(Workbook workbook) {

        CellStyle style = workbook.createCellStyle();

        Font font = workbook.createFont();

        font.setBold(true);

        font.setColor(IndexedColors.WHITE.getIndex());

        style.setFont(font);

        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());

        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        style.setBorderBottom(BorderStyle.THIN);

        return style;
    }

    private static CellStyle wrapStyle(Workbook workbook) {

        CellStyle style = workbook.createCellStyle();

        style.setWrapText(true);

        style.setVerticalAlignment(VerticalAlignment.TOP);

        return style;
    }

    private static CellStyle labelStyle(Workbook workbook) {

        CellStyle style = workbook.createCellStyle();

        Font font = workbook.createFont();

        font.setBold(true);

        style.setFont(font);

        return style;
    }
}