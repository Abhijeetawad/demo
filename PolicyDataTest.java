package testcases;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.testng.Assert;
import org.testng.annotations.Test;

import base.BaseTest;
import pom.PolicyDataPage;
import utilities.BpVerificationReporter;
import utilities.ConfigReader;
import utilities.CsvUtils;

/**
 * Checks every policy in the source sheet against what the repository
 * renders.
 *
 * Built the same way as the best practice equivalent: the name is
 * searched, the first result's title is compared before its link is
 * followed, and the viewer's About tab is read and matched.
 *
 * The sheet is not final. Everything that depends on its column names
 * lives in the mapping block below, so a rename means editing one line
 * rather than hunting through the comparison logic.
 */
public class PolicyDataTest extends BaseTest {

    // =====================================================
    // Column mapping
    // =====================================================
    //
    // Left is the heading in the sheet, right is the key this test reads
    // from the page. When the sheet is finalised, only this block and the
    // NOT_RENDERED note below should need touching.

    private static final String[][] FIELD_MAP = {
            { "content_name",            "name" },
            { "content_type",            "content_type" },
            { "sector",                  "sector" },
            { "portal_subsector_name_1", "subsectors" },
            { "state_name",              "state" },
            { "organization_name",       "organisation" },
            { "hyperlink",               "hyperlink" },
            { "year",                    "year" },
            { "language",                "language" },
            { "tags",                    "tags" }
    };

    /**
     * Columns left out, and why.
     *
     * about arrives as three dots in almost every row, so the export
     * truncated it and there is nothing to compare. The rest are either
     * internal codes or fields the viewer does not render.
     */
    private static final String NOT_RENDERED =
            "about (exported as '...'), content_relevance, academic_type,"
            + " institution_type, all *_code columns, nic_* columns,"
            + " portal_subsector_name_2 and _3, portal_topic_* ,"
            + " cross_cutting_theme_*, sdg_goal, beneficiary_type,"
            + " file_format, start_date, end_date, original_year,"
            + " sequence_no, source";

    private static final String NAME_COLUMN = "content_name";

    /**
     * Only approved records reach the site, so anything else would be
     * reported as missing when it is simply not published.
     */
    private static final String APPROVE_COLUMN = "approve_status";

    /**
     * The document and hero image, checked as addresses rather than as
     * text.
     */
    private static final String PDF_COLUMN = "s3_links";

    private static final String IMAGE_COLUMN = "image_url";

    private static final List<String> MULTI_VALUE =
            Arrays.asList("tags", "subsectors");

    // =====================================================
    // Configuration
    // =====================================================

    private static final int DEFAULT_LIMIT = 0;

    private int rowLimit() {

        return readInt("policy.verify.limit", DEFAULT_LIMIT);
    }

    private long throttleMillis() {

        return readInt("policy.verify.delay.ms", 800);
    }

    private int readInt(String key, int fallback) {

        try {

            String configured = ConfigReader.getProperty(key);

            if (configured != null && !configured.trim().isEmpty()) {

                return Integer.parseInt(configured.trim());
            }

        } catch (Exception ignored) {

            // Property absent, use the fallback.

        }

        return fallback;
    }

    private String csvPath() {

        try {

            String configured = ConfigReader.getProperty("policy.verify.csv");

            if (configured != null && !configured.trim().isEmpty()) {

                return configured.trim();
            }

        } catch (Exception ignored) {

            // Fall through to the default location.

        }

        return "src/test/resources/policy.csv";
    }

    private String baseUrl() {
        return ConfigReader.getApplicationUrl().replaceAll("/+$", "");
    }

    // =====================================================
    // Test
    // =====================================================

    @Test(priority = 1)
    public void verifyEveryPolicyMatchesTheSheet() {

        List<Map<String, String>> rows = CsvUtils.read(csvPath());

        Assert.assertFalse(rows.isEmpty(),
                "No rows were read from " + csvPath());

        int limit = rowLimit();

        // A short run samples across the whole sheet rather than taking
        // the first few rows. The sheet opens with test records that are
        // unapproved or were never published, so a run limited to the top
        // of the file checks nothing real and reports that as a failure.
        List<Map<String, String>> selected = sample(rows, limit);

        int total = selected.size();

        System.out.println("Verifying " + total + " of " + rows.size()
                + " policies from " + csvPath()
                + (limit > 0 ? " (spread across the sheet)" : ""));

        List<BpVerificationReporter.Mismatch> mismatches = new ArrayList<>();

        List<BpVerificationReporter.NotVerified> notVerified =
                new ArrayList<>();

        Map<String, Integer> fieldChecks = new LinkedHashMap<>();

        int verified = 0;

        int rateLimited = 0;

        int missingPdf = 0;

        int skippedUnapproved = 0;

        int malformedRows = 0;

        long started = System.currentTimeMillis();

        PolicyDataPage page = new PolicyDataPage(driver);

        for (int i = 0; i < total; i++) {

            Map<String, String> row = selected.get(i);

            String name = row.get(NAME_COLUMN);

            if (name == null || name.trim().isEmpty()) {

                continue;
            }

            // Only approved records are published, so an unapproved one
            // would be reported as missing when it was never meant to be
            // on the site.
            String approved = row.get(APPROVE_COLUMN);

            if (approved != null && !approved.trim().equals("1")) {

                skippedUnapproved++;

                continue;
            }

            // Some rows arrive with their values shifted into the wrong
            // columns, because the export let commas inside the document
            // and tag fields split the row. Verifying one of those would
            // report a dozen mismatches that say nothing about the site,
            // so they are recorded as a sheet problem instead.
            String shapeProblem = describeShapeProblem(row);

            if (shapeProblem != null) {

                malformedRows++;

                notVerified.add(new BpVerificationReporter.NotVerified(
                        name, "Row looks misaligned in the sheet",
                        shapeProblem));

                continue;
            }

            if (i % 25 == 0) {

                System.out.println("   " + i + " of " + total
                        + " checked, " + mismatches.size()
                        + " mismatches so far");
            }

            try {

                // A short pause between records. Two page loads each,
                // several hundred times over, is enough traffic for the
                // site to start refusing requests.
                if (i > 0 && throttleMillis() > 0) {

                    Thread.sleep(throttleMillis());
                }

                driver.get(baseUrl() + "/policy_repository_page");

                String queryUsed = page.searchWithFallback(name);

                Map<String, Object> first = page.getFirstResult();

                if (queryUsed.isEmpty()
                        || first.isEmpty() || first.get("id") == null) {

                    notVerified.add(new BpVerificationReporter.NotVerified(
                            name, "No search results",
                            "Tried the full title and then \""
                                    + PolicyDataPage.shorten(name, 6)
                                    + "\" | listing said : "
                                    + page.getResultCountText()));

                    continue;
                }

                String foundTitle = String.valueOf(first.get("title"));

                // The repository holds several thousand policies and the
                // search is keyword based, so the top card is only the
                // right one if its title matches. Following it on rank
                // alone would verify a different policy and report all of
                // its fields as mismatches.
                if (!CsvUtils.matches(name, foundTitle)) {

                    notVerified.add(new BpVerificationReporter.NotVerified(
                            name, "First result is a different policy",
                            "Top result was : " + foundTitle
                                    + " | searched for : " + queryUsed));

                    continue;
                }

                String id = String.valueOf(first.get("id"));

                if (!page.openViewerWithRetry(baseUrl(), id, 3)) {

                    boolean limited = page.isRateLimited();

                    if (limited) {

                        rateLimited++;
                    }

                    notVerified.add(new BpVerificationReporter.NotVerified(
                            name,
                            limited ? "Server refused the request (429)"
                                    : "Viewer did not load",
                            page.getCurrentUrl()));

                    continue;
                }

                page.openAboutTab();

                Map<String, Object> shown = page.readViewerFields(id);

                verified++;

                for (String[] mapping : FIELD_MAP) {

                    String column = mapping[0];

                    String key = mapping[1];

                    compare(mismatches, fieldChecks, name, id,
                            column, key, row.get(column), shown.get(key));
                }

                // The embedded document is the point of a policy record,
                // so a frame pointing at a file that is not there matters
                // more than any single metadata field.
                Object pdf = shown.get("pdf");

                String pdfUrl = pdf == null ? "" : String.valueOf(pdf);

                if (pdfUrl.isEmpty()) {

                    missingPdf++;

                    mismatches.add(new BpVerificationReporter.Mismatch(
                            name, id, PDF_COLUMN,
                            value(row, PDF_COLUMN),
                            "the viewer has no document to show"));

                } else if (!page.isPdfReachable(pdfUrl)) {

                    missingPdf++;

                    mismatches.add(new BpVerificationReporter.Mismatch(
                            name, id, PDF_COLUMN,
                            value(row, PDF_COLUMN),
                            "document did not load : " + pdfUrl));
                }

            } catch (Exception e) {

                // One awkward record should not end the run.
                notVerified.add(new BpVerificationReporter.NotVerified(
                        name, e.getClass().getSimpleName(),
                        String.valueOf(e.getMessage()).split("\n")[0]));
            }
        }

        long minutes = (System.currentTimeMillis() - started) / 60000;

        report(rows.size(), total, verified, rateLimited, missingPdf,
                skippedUnapproved, malformedRows,
                minutes, fieldChecks, mismatches, notVerified);
    }

    /**
     * Compares one field, choosing the rule that suits it.
     *
     * A blank cell is a check rather than a gap: it says the policy has
     * no value for that field, so the page should not be showing one.
     *
     * NA is treated as blank, with one exception. The sheet writes NA in
     * State Name for anything that is not state specific, and the page
     * renders National for exactly those, so the two agree in meaning
     * even though they do not match as text.
     */
    private void compare(List<BpVerificationReporter.Mismatch> mismatches,
                         Map<String, Integer> fieldChecks,
                         String name, String id,
                         String column, String key,
                         String expected, Object rendered) {

        fieldChecks.put(key, fieldChecks.getOrDefault(key, 0) + 1);

        String actual = renderedToText(rendered);

        boolean sheetBlank = expected == null
                || expected.trim().isEmpty()
                || expected.trim().equalsIgnoreCase("NA");

        if ("state".equals(key) && sheetBlank) {

            if (!CsvUtils.matches("National", actual)
                    && !actual.trim().isEmpty()) {

                mismatches.add(new BpVerificationReporter.Mismatch(
                        name, id, column,
                        "NA in sheet, so National on the page", actual));
            }

            return;
        }

        if (sheetBlank) {

            if (!actual.trim().isEmpty() && !isPlaceholder(actual)) {

                mismatches.add(new BpVerificationReporter.Mismatch(
                        name, id, column, "(blank in sheet)", actual));
            }

            return;
        }

        if (MULTI_VALUE.contains(key)) {

            // The sheet separates these with commas and the page renders
            // one element each, so every value in the sheet has to appear
            // among them. Extra values on the page are left alone,
            // because a policy can carry a second subsector that the
            // sheet records in a different column.
            List<String> onPage = renderedToList(rendered);

            for (String wanted : expected.split(",")) {

                if (wanted.trim().isEmpty()
                        || wanted.trim().equalsIgnoreCase("NA")) {

                    continue;
                }

                boolean found = false;

                for (String candidate : onPage) {

                    if (CsvUtils.matches(wanted, candidate)) {

                        found = true;

                        break;
                    }
                }

                if (!found) {

                    mismatches.add(new BpVerificationReporter.Mismatch(
                            name, id, column, wanted.trim(),
                            onPage.isEmpty()
                                    ? "(not rendered)"
                                    : "page shows : " + onPage));
                }
            }

            return;
        }

        if (!CsvUtils.matches(expected, actual)) {

            mismatches.add(new BpVerificationReporter.Mismatch(
                    name, id, column, expected,
                    actual.isEmpty() ? "(not rendered)" : actual));
        }
    }

    @SuppressWarnings("unchecked")
    private List<String> renderedToList(Object rendered) {

        if (rendered instanceof List) {

            List<String> values = new ArrayList<>();

            for (Object item : (List<Object>) rendered) {

                values.add(String.valueOf(item));
            }

            return values;
        }

        List<String> single = new ArrayList<>();

        if (rendered != null) {

            single.add(String.valueOf(rendered));
        }

        return single;
    }

    private String renderedToText(Object rendered) {

        if (rendered == null) {

            return "";
        }

        if (rendered instanceof List) {

            return String.join(", ", renderedToList(rendered));
        }

        return String.valueOf(rendered).trim();
    }

    /**
     * Picks rows spread evenly through the sheet.
     *
     * Taking the first n is misleading here. The sheet begins with test
     * records that were never published, so a limited run spends its
     * whole budget on rows that cannot be found and then reports the run
     * as incomplete. Striding through the file gives a small run a fair
     * view of the real data.
     */
    private List<Map<String, String>> sample(List<Map<String, String>> rows,
                                             int limit) {

        if (limit <= 0 || limit >= rows.size()) {

            return rows;
        }

        List<Map<String, String>> picked = new ArrayList<>();

        double stride = rows.size() / (double) limit;

        for (int i = 0; i < limit; i++) {

            picked.add(rows.get((int) Math.floor(i * stride)));
        }

        return picked;
    }

    /**
     * Whether a row's values have landed in the wrong columns.
     *
     * The export let commas inside the document list and the tag list
     * split rows apart, so a handful arrive with a beneficiary type in
     * the hyperlink column and a date where the year should be. Checking
     * a few columns against the shape their values must have catches
     * those without needing to know which row broke.
     *
     * Returns a description of the problem, or null when the row looks
     * sound.
     */
    private String describeShapeProblem(Map<String, String> row) {

        String hyperlink = value(row, "hyperlink");

        if (!hyperlink.isEmpty()
                && !hyperlink.toLowerCase().startsWith("http")) {

            return "hyperlink holds \"" + cut(hyperlink, 60)
                    + "\" rather than an address";
        }

        String pdf = value(row, PDF_COLUMN);

        if (!pdf.isEmpty() && !pdf.toLowerCase().startsWith("http")
                && !pdf.startsWith("[")) {

            return PDF_COLUMN + " holds \"" + cut(pdf, 60)
                    + "\" rather than an address";
        }

        String year = value(row, "year");

        if (!year.isEmpty() && !year.matches("\\d{4}")) {

            return "year holds \"" + cut(year, 40)
                    + "\" rather than four digits";
        }

        String image = value(row, IMAGE_COLUMN);

        if (!image.isEmpty() && !image.toLowerCase().startsWith("http")) {

            return IMAGE_COLUMN + " holds \"" + cut(image, 60)
                    + "\" rather than an address";
        }

        return null;
    }

    private String value(Map<String, String> row, String column) {

        String raw = row.get(column);

        return raw == null ? "" : raw.trim();
    }

    /**
     * Whether a rendered value is a placeholder rather than real content.
     * A field with nothing to show is not always an empty element.
     */
    private boolean isPlaceholder(String value) {

        String cleaned = CsvUtils.normalise(value).toLowerCase();

        return cleaned.isEmpty()
                || cleaned.equals("-")
                || cleaned.equals("--")
                || cleaned.equals("na")
                || cleaned.equals("n/a")
                || cleaned.equals("none")
                || cleaned.equals("null")
                || cleaned.equals("undefined");
    }

    // =====================================================
    // Reporting
    // =====================================================

    private void report(int sheetRows, int total, int verified,
                        int rateLimited, int missingPdf,
                        int skippedUnapproved, int malformedRows,
                        long minutes,
                        Map<String, Integer> fieldChecks,
                        List<BpVerificationReporter.Mismatch> mismatches,
                        List<BpVerificationReporter.NotVerified> notVerified) {

        StringBuilder fieldLine = new StringBuilder();

        for (Map.Entry<String, Integer> entry : fieldChecks.entrySet()) {

            if (fieldLine.length() > 0) {

                fieldLine.append(", ");
            }

            fieldLine.append(entry.getKey())
                     .append(" ").append(entry.getValue());
        }

        String[][] summary = {
                { "Source file",       csvPath() },
                { "Environment",       baseUrl() },
                { "Rows in sheet",     String.valueOf(sheetRows) },
                { "Rows checked",      String.valueOf(total) },
                { "Opened and read",   String.valueOf(verified) },
                { "Could not verify",  String.valueOf(notVerified.size()) },
                { "Field mismatches",  String.valueOf(mismatches.size()) },
                { "Documents missing", String.valueOf(missingPdf) },
                { "Skipped, unapproved", String.valueOf(skippedUnapproved)
                                        + "  (approve_status is not 1)" },
                { "Skipped, misaligned", String.valueOf(malformedRows)
                                        + "  (row broken by the export)" },
                { "Refused (429)",     String.valueOf(rateLimited)
                                       + "  (pause between records : "
                                       + throttleMillis() + "ms)" },
                { "Comparisons made",  fieldLine.toString() },
                { "Blank cells",       "checked as absent, and NA in State"
                                       + " Name expects National" },
                { "Not rendered",      NOT_RENDERED },
                { "Run time",          minutes + " minutes" }
        };

        String path = BpVerificationReporter.write(
                mismatches, notVerified, summary, "policy");

        StringBuilder out = new StringBuilder();

        out.append("\n============ POLICY DATA VERIFICATION ============");

        for (String[] line : summary) {

            out.append("\n ").append(String.format("%-19s", line[0]))
               .append(": ").append(line[1]);
        }

        if (!notVerified.isEmpty()) {

            out.append("\n\n COULD NOT VERIFY :");

            for (BpVerificationReporter.NotVerified item : notVerified) {

                out.append("\n   ").append(item.practice)
                   .append("\n      ").append(item.reason);

                if (item.detail != null && !item.detail.isEmpty()) {

                    out.append(" | ").append(cut(item.detail, 150));
                }
            }
        }

        if (!mismatches.isEmpty()) {

            Map<String, Integer> byField = new LinkedHashMap<>();

            for (BpVerificationReporter.Mismatch item : mismatches) {

                byField.put(item.field,
                        byField.getOrDefault(item.field, 0) + 1);
            }

            out.append("\n\n MISMATCHES BY FIELD :");

            for (Map.Entry<String, Integer> entry : byField.entrySet()) {

                out.append("\n   ")
                   .append(String.format("%-36s", entry.getKey()))
                   .append(entry.getValue());
            }

            out.append("\n\n FIRST FEW MISMATCHES :");

            int shown = 0;

            for (BpVerificationReporter.Mismatch item : mismatches) {

                if (shown++ >= 10) {

                    out.append("\n   ... ").append(mismatches.size() - 10)
                       .append(" more in the workbook");

                    break;
                }

                out.append("\n   ").append(item.field)
                   .append(" | ").append(cut(item.practice, 60))
                   .append("\n      sheet : ").append(cut(item.expected, 110))
                   .append("\n      site  : ").append(cut(item.actual, 110));
            }
        }

        if (path != null) {

            out.append("\n\n Excel report : ").append(path);
        }

        out.append("\n=================================================");

        System.out.println(out);

        int allowed = Math.max(2, (int) Math.ceil(total * 0.05));

        Assert.assertTrue(notVerified.size() <= allowed,
                notVerified.size() + " of " + total
                        + " policies could not be opened and read, which is"
                        + " more than the " + allowed + " allowed, so the"
                        + " comparison is incomplete." + out);

        Assert.assertTrue(mismatches.isEmpty(),
                mismatches.size() + " values differ from the sheet." + out);
    }

    private String cut(String value, int limit) {

        if (value == null) {

            return "";
        }

        String cleaned = CsvUtils.normalise(value);

        return cleaned.length() <= limit
                ? cleaned
                : cleaned.substring(0, limit) + " ...";
    }
}