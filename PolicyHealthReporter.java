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

import pom.PolicyHealthPage.PolicyRecord;

/**
 * Writes the policy health sweep to a workbook.
 *
 * Problems are split by kind rather than listed together, because a
 * missing thumbnail and a missing document
 * are three different jobs for three different people.
 */
public class PolicyHealthReporter {

    /**
     * Outcomes that mean nothing is wrong. Reachable appears for
     * addresses on other sites, where a browser will not reveal the
     * response status.
     */
    public static boolean isHealthy(String status) {

        return "ok".equals(status) || "reachable".equals(status);
    }

    /**
     * Outcomes that mean the check did not happen, rather than that
     * something is wrong.
     *
     * These are kept apart from problems on purpose. An address the
     * sweep never got to is not a broken document, and counting it as
     * one sends somebody to look at a file that is perfectly fine. It is
     * also the one category worth re-running, so it needs to be visible
     * rather than buried in a total.
     */
    public static boolean isUnknown(String status) {

        return "could not be checked".equals(status)
                || "not checked".equals(status);
    }

    /**
     * Slow is reported separately from unreachable for the same reason.
     * A host that answered late still answers.
     */
    public static boolean isSlow(String status) {

        return "timed out".equals(status);
    }

    public static String write(List<PolicyRecord> records,
                               String[][] summary) {

        String stamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));

        File dir = new File("test-output/reports");

        if (!dir.exists()) {

            dir.mkdirs();
        }

        File file = new File(dir, "policy_health_" + stamp + ".xlsx");

        try (Workbook workbook = new XSSFWorkbook();
             FileOutputStream out = new FileOutputStream(file)) {

            CellStyle header = headerStyle(workbook);
            CellStyle wrap = wrapStyle(workbook);
            CellStyle label = labelStyle(workbook);

            writeSummary(workbook, summary, label, header);

            writeProblems(workbook, "Thumbnail Problems", records,
                    "thumbnail", header, wrap);

            writeProblems(workbook, "Document Problems", records,
                    "pdf", header, wrap);

            writeUnchecked(workbook, records, header, wrap);

            writeAll(workbook, records, header, wrap);

            workbook.write(out);

            return file.getAbsolutePath();

        } catch (Exception e) {

            System.out.println("Could not write the health report : "
                    + e.getMessage());

            return null;
        }
    }

    private static void writeSummary(Workbook workbook, String[][] lines,
                                     CellStyle label, CellStyle header) {

        Sheet sheet = workbook.createSheet("Summary");

        Row title = sheet.createRow(0);

        Cell cell = title.createCell(0);

        cell.setCellValue("Policy Repository Health Check");

        cell.setCellStyle(header);

        int rowNum = 2;

        for (String[] line : lines) {

            Row row = sheet.createRow(rowNum++);

            Cell name = row.createCell(0);

            name.setCellValue(line[0]);

            name.setCellStyle(label);

            Cell value = row.createCell(1);

            value.setCellValue(line[1]);

            value.setCellStyle(wrapStyle(workbook));
        }

        sheet.setColumnWidth(0, 9000);
        sheet.setColumnWidth(1, 22000);
    }

    private static void writeProblems(Workbook workbook, String title,
                                      List<PolicyRecord> records,
                                      String kind,
                                      CellStyle header, CellStyle wrap) {

        Sheet sheet = workbook.createSheet(title);

        String[] columns = { "S.No", "Policy ID", "Policy Name",
                "Listing Page", "Problem", "Address", "Open the policy" };

        Row head = sheet.createRow(0);

        for (int i = 0; i < columns.length; i++) {

            Cell cell = head.createCell(i);

            cell.setCellValue(columns[i]);

            cell.setCellStyle(header);
        }

        int rowNum = 1;

        for (PolicyRecord record : records) {

            String status = statusFor(record, kind);

            String address = addressFor(record, kind);

            // Unchecked addresses are deliberately left out. They have
            // their own sheet, and mixing them in here would make this
            // sheet disagree with the count on the summary, which is the
            // number somebody will quote in a mail.
            if (isHealthy(status) || isUnknown(status)) {

                continue;
            }

            Row row = sheet.createRow(rowNum);

            row.createCell(0).setCellValue(rowNum);
            row.createCell(1).setCellValue(record.id);

            Cell name = row.createCell(2);
            name.setCellValue(record.name);
            name.setCellStyle(wrap);

            row.createCell(3).setCellValue(record.page);
            row.createCell(4).setCellValue(status);

            Cell link = row.createCell(5);
            link.setCellValue(address == null ? "" : address);
            link.setCellStyle(wrap);

            Cell viewer = row.createCell(6);
            viewer.setCellValue("/policy-viewer?id=" + record.id);
            viewer.setCellStyle(wrap);

            rowNum++;
        }

        sheet.setColumnWidth(0, 2000);
        sheet.setColumnWidth(1, 4500);
        sheet.setColumnWidth(2, 15000);
        sheet.setColumnWidth(3, 3000);
        sheet.setColumnWidth(4, 7500);
        sheet.setColumnWidth(5, 18000);
        sheet.setColumnWidth(6, 8000);

        if (rowNum > 1) {

            sheet.createFreezePane(0, 1);
        }
    }

    /**
     * Addresses the sweep never got to, with the kind of check each was
     * waiting for.
     *
     * This sheet is the re-run list. Everything on it is unknown rather
     * than broken, so it is kept away from the problem sheets, but it
     * still has to be visible, because a policy that is quietly never
     * checked looks exactly like a policy that is fine.
     */
    private static void writeUnchecked(Workbook workbook,
                                       List<PolicyRecord> records,
                                       CellStyle header, CellStyle wrap) {

        Sheet sheet = workbook.createSheet("Not Checked");

        String[] columns = { "S.No", "Policy ID", "Policy Name",
                "Listing Page", "What was not checked", "Reason",
                "Address" };

        Row head = sheet.createRow(0);

        for (int i = 0; i < columns.length; i++) {

            Cell cell = head.createCell(i);

            cell.setCellValue(columns[i]);

            cell.setCellStyle(header);
        }

        String[] kinds = { "thumbnail", "pdf" };

        String[] titles = { "Thumbnail", "Document" };

        int rowNum = 1;

        for (PolicyRecord record : records) {

            for (int k = 0; k < kinds.length; k++) {

                String status = statusFor(record, kinds[k]);

                if (!isUnknown(status)) {

                    continue;
                }

                Row row = sheet.createRow(rowNum);

                row.createCell(0).setCellValue(rowNum);
                row.createCell(1).setCellValue(record.id);

                Cell name = row.createCell(2);
                name.setCellValue(record.name);
                name.setCellStyle(wrap);

                row.createCell(3).setCellValue(record.page);
                row.createCell(4).setCellValue(titles[k]);
                row.createCell(5).setCellValue(status);

                String address = addressFor(record, kinds[k]);

                Cell link = row.createCell(6);
                link.setCellValue(address == null ? "" : address);
                link.setCellStyle(wrap);

                rowNum++;
            }
        }

        sheet.setColumnWidth(0, 2000);
        sheet.setColumnWidth(1, 4500);
        sheet.setColumnWidth(2, 15000);
        sheet.setColumnWidth(3, 3000);
        sheet.setColumnWidth(4, 5500);
        sheet.setColumnWidth(5, 6500);
        sheet.setColumnWidth(6, 18000);

        if (rowNum > 1) {

            sheet.createFreezePane(0, 1);
        }
    }

    /**
     * Every policy with all three results, so a healthy record can be
     * confirmed rather than inferred from its absence elsewhere.
     */
    private static void writeAll(Workbook workbook,
                                 List<PolicyRecord> records,
                                 CellStyle header, CellStyle wrap) {

        Sheet sheet = workbook.createSheet("All Policies");

        String[] columns = { "S.No", "Policy ID", "Policy Name", "Page",
                "Thumbnail", "Document" };

        Row head = sheet.createRow(0);

        for (int i = 0; i < columns.length; i++) {

            Cell cell = head.createCell(i);

            cell.setCellValue(columns[i]);

            cell.setCellStyle(header);
        }

        int rowNum = 1;

        for (PolicyRecord record : records) {

            Row row = sheet.createRow(rowNum);

            row.createCell(0).setCellValue(rowNum);
            row.createCell(1).setCellValue(record.id);

            Cell name = row.createCell(2);
            name.setCellValue(record.name);
            name.setCellStyle(wrap);

            row.createCell(3).setCellValue(record.page);
            row.createCell(4).setCellValue(record.thumbnailStatus);
            row.createCell(5).setCellValue(record.pdfStatus);

            rowNum++;
        }

        sheet.setColumnWidth(0, 2000);
        sheet.setColumnWidth(1, 4500);
        sheet.setColumnWidth(2, 15000);
        sheet.setColumnWidth(3, 2500);
        sheet.setColumnWidth(4, 6500);
        sheet.setColumnWidth(5, 6500);
        sheet.setColumnWidth(6, 7500);

        sheet.createFreezePane(0, 1);
    }

    public static String statusFor(PolicyRecord record, String kind) {

        if ("thumbnail".equals(kind)) {

            return record.thumbnailStatus;
        }

        return record.pdfStatus;
    }

    private static String addressFor(PolicyRecord record, String kind) {

        if ("thumbnail".equals(kind)) {

            return record.thumbnail;
        }

        return record.pdfUrl;
    }

    public static Map<String, Integer> countByStatus(
            List<PolicyRecord> records, String kind) {

        Map<String, Integer> counts = new LinkedHashMap<>();

        for (PolicyRecord record : records) {

            String status = statusFor(record, kind);

            counts.put(status, counts.getOrDefault(status, 0) + 1);
        }

        return counts;
    }

    public static int countProblems(List<PolicyRecord> records,
                                    String kind) {

        int count = 0;

        for (PolicyRecord record : records) {

            String status = statusFor(record, kind);

            // An unchecked address is not evidence of a problem, and
            // adding it to this number turns a partial sweep into an
            // alarming one.
            if (!isHealthy(status) && !isUnknown(status)) {

                count++;
            }
        }

        return count;
    }

    public static int countUnchecked(List<PolicyRecord> records,
                                     String kind) {

        int count = 0;

        for (PolicyRecord record : records) {

            if (isUnknown(statusFor(record, kind))) {

                count++;
            }
        }

        return count;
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