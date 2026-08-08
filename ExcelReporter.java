package utilities;

import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Writes broken image findings to a shareable .xlsx workbook.
 *
 * Two sheets are produced. Summary carries the run totals so a reader
 * knows how much of the catalogue was covered, and Broken Images carries
 * one row per confirmed failure.
 */
public class ExcelReporter {

    /**
     * One confirmed broken image.
     */
    public static class BrokenImageRow {

        public final String practiceId;
        public final String practiceName;
        public final int listingPage;
        public final String imageUrl;
        public final String detailUrl;
        public final String failureDetail;

        public BrokenImageRow(String practiceId,
                              String practiceName,
                              int listingPage,
                              String imageUrl,
                              String detailUrl,
                              String failureDetail) {

            this.practiceId = practiceId;
            this.practiceName = practiceName;
            this.listingPage = listingPage;
            this.imageUrl = imageUrl;
            this.detailUrl = detailUrl;
            this.failureDetail = failureDetail;
        }
    }

    private static final String[] HEADERS = {
            "S.No", "Practice ID", "Best Practice Name",
            "Listing Page", "Image URL", "Detail Page URL", "Result"
    };

    /**
     * Writes the workbook and returns its absolute path.
     *
     * summaryLines are written as label and value pairs, so the run
     * context travels with the findings rather than living only in a
     * console log.
     */
    public static String writeBrokenImageReport(
            List<BrokenImageRow> rows,
            String[][] summaryLines) {

        String stamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));

        File dir = new File("test-output/reports");

        if (!dir.exists()) {

            dir.mkdirs();
        }

        File file = new File(dir, "broken_images_" + stamp + ".xlsx");

        try (Workbook workbook = new XSSFWorkbook();
             FileOutputStream out = new FileOutputStream(file)) {

            CellStyle headerStyle = headerStyle(workbook);
            CellStyle wrapStyle = wrapStyle(workbook);
            CellStyle labelStyle = labelStyle(workbook);

            writeSummarySheet(workbook, summaryLines, labelStyle, headerStyle);

            writeBrokenSheet(workbook, rows, headerStyle, wrapStyle);

            workbook.write(out);

            return file.getAbsolutePath();

        } catch (Exception e) {

            System.out.println(
                    "Could not write the Excel report : " + e.getMessage());

            return null;
        }
    }

    private static void writeSummarySheet(Workbook workbook,
                                          String[][] summaryLines,
                                          CellStyle labelStyle,
                                          CellStyle headerStyle) {

        Sheet sheet = workbook.createSheet("Summary");

        Row title = sheet.createRow(0);

        Cell titleCell = title.createCell(0);

        titleCell.setCellValue("Broken Image Audit");

        titleCell.setCellStyle(headerStyle);

        title.createCell(1).setCellValue("");

        int rowNum = 2;

        for (String[] line : summaryLines) {

            Row row = sheet.createRow(rowNum++);

            Cell label = row.createCell(0);

            label.setCellValue(line[0]);

            label.setCellStyle(labelStyle);

            row.createCell(1).setCellValue(line[1]);
        }

        sheet.setColumnWidth(0, 9000);
        sheet.setColumnWidth(1, 12000);
    }

    private static void writeBrokenSheet(Workbook workbook,
                                         List<BrokenImageRow> rows,
                                         CellStyle headerStyle,
                                         CellStyle wrapStyle) {

        Sheet sheet = workbook.createSheet("Broken Images");

        Row header = sheet.createRow(0);

        for (int i = 0; i < HEADERS.length; i++) {

            Cell cell = header.createCell(i);

            cell.setCellValue(HEADERS[i]);

            cell.setCellStyle(headerStyle);
        }

        int rowNum = 1;

        for (BrokenImageRow item : rows) {

            Row row = sheet.createRow(rowNum);

            row.createCell(0).setCellValue(rowNum);
            row.createCell(1).setCellValue(item.practiceId);

            Cell name = row.createCell(2);
            name.setCellValue(item.practiceName);
            name.setCellStyle(wrapStyle);

            row.createCell(3).setCellValue(item.listingPage);

            Cell url = row.createCell(4);
            url.setCellValue(item.imageUrl);
            url.setCellStyle(wrapStyle);

            Cell detail = row.createCell(5);
            detail.setCellValue(item.detailUrl == null ? "" : item.detailUrl);
            detail.setCellStyle(wrapStyle);

            row.createCell(6).setCellValue(item.failureDetail);

            rowNum++;
        }

        sheet.setColumnWidth(0, 2000);
        sheet.setColumnWidth(1, 3500);
        sheet.setColumnWidth(2, 18000);
        sheet.setColumnWidth(3, 3500);
        sheet.setColumnWidth(4, 20000);
        sheet.setColumnWidth(5, 14000);
        sheet.setColumnWidth(6, 8000);

        if (rowNum > 1) {

            sheet.createFreezePane(0, 1);
        }
    }

    private static CellStyle headerStyle(Workbook workbook) {

        CellStyle style = workbook.createCellStyle();

        Font font = workbook.createFont();

        font.setBold(true);

        font.setColor(IndexedColors.WHITE.getIndex());

        style.setFont(font);

        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());

        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        style.setAlignment(HorizontalAlignment.LEFT);

        style.setBorderBottom(BorderStyle.THIN);

        return style;
    }

    private static CellStyle wrapStyle(Workbook workbook) {

        CellStyle style = workbook.createCellStyle();

        style.setWrapText(true);

        style.setVerticalAlignment(
                org.apache.poi.ss.usermodel.VerticalAlignment.TOP);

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