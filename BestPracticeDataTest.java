package testcases;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.testng.Assert;
import org.testng.annotations.Test;

import base.BaseTest;
import pom.BestPracticeDataPage;
import utilities.BpVerificationReporter;
import utilities.ConfigReader;
import utilities.CsvUtils;

/**
 * Checks every practice in the source spreadsheet against what the site
 * renders.
 *
 * For each row the name is searched, the first result's title is
 * compared before its link is followed, and the detail page's fields are
 * read and matched against the sheet.
 *
 * Twelve of the twenty nine columns are checked. Six are empty for all
 * 535 rows, format is the same value throughout, and the rest are not
 * rendered anywhere in the detail markup. Two of those deserve naming,
 * because a looser check would have reported them as passing: continent
 * appears only inside a Google Cloud hostname, and geography only as
 * part of Domestic Tourism in an unrelated filter list. Reading values
 * from the elements that carry them, rather than searching the page for
 * the expected text, is what keeps those honest.
 *
 * This is a long job. 535 practices at a search and a page load each
 * runs for roughly an hour, so it belongs in a nightly run rather than
 * on every build.
 */
public class BestPracticeDataTest extends BaseTest {

    /**
     * Fields that are read from the page and compared. Everything else in
     * the sheet is either empty, constant, or not rendered.
     */
    private static final String[] FIELDS = {
            "name",
            "brief_description",
            "source",
            "links",
            "sector",
            "sub_sector",
            "state",
            "district",
            "block",
            "horizontal_1",
            "image_url"
    };

    /**
     * How many rows to check. Zero means all of them. Set bp.verify.limit
     * in config.properties to a small number while developing, so a run
     * takes minutes rather than an hour.
     */
    private static final int DEFAULT_LIMIT = 0;

    private int rowLimit() {

        try {

            String configured = ConfigReader.getProperty("bp.verify.limit");

            if (configured != null && !configured.trim().isEmpty()) {

                return Integer.parseInt(configured.trim());
            }

        } catch (Exception ignored) {

            // Property absent, check everything.

        }

        return DEFAULT_LIMIT;
    }

    /**
     * How long to pause between practices, in milliseconds.
     *
     * Raise it if the run starts collecting 429 responses; lower it on an
     * environment that does not rate limit.
     */
    private long throttleMillis() {

        try {

            String configured =
                    ConfigReader.getProperty("bp.verify.delay.ms");

            if (configured != null && !configured.trim().isEmpty()) {

                return Long.parseLong(configured.trim());
            }

        } catch (Exception ignored) {

            // Property absent, use the default below.

        }

        return 800L;
    }

    private String csvPath() {

        try {

            String configured = ConfigReader.getProperty("bp.verify.csv");

            if (configured != null && !configured.trim().isEmpty()) {

                return configured.trim();
            }

        } catch (Exception ignored) {

            // Fall through to the default location below.

        }

        return "src/test/resources/all_535_new_bps.csv";
    }

    private String baseUrl() {
        return ConfigReader.getApplicationUrl().replaceAll("/+$", "");
    }

    @Test(priority = 1)
    public void verifyEveryPracticeMatchesTheSheet() {

        List<Map<String, String>> rows = CsvUtils.read(csvPath());

        Assert.assertFalse(rows.isEmpty(),
                "No rows were read from " + csvPath());

        int limit = rowLimit();

        int total = limit > 0 ? Math.min(limit, rows.size()) : rows.size();

        System.out.println("Verifying " + total + " of " + rows.size()
                + " practices from " + csvPath());

        List<BpVerificationReporter.Mismatch> mismatches = new ArrayList<>();

        List<BpVerificationReporter.NotVerified> notVerified =
                new ArrayList<>();

        Map<String, Integer> fieldChecks = new LinkedHashMap<>();

        int verified = 0;

        int brokenImages = 0;

        int rateLimited = 0;

        long started = System.currentTimeMillis();

        BestPracticeDataPage page = new BestPracticeDataPage(driver);

        for (int i = 0; i < total; i++) {

            Map<String, String> row = rows.get(i);

            String name = row.get("name");

            if (name == null || name.trim().isEmpty()) {

                continue;
            }

            if (i % 25 == 0) {

                System.out.println("   " + i + " of " + total
                        + " checked, " + mismatches.size()
                        + " mismatches so far");
            }

            try {

                // A short pause between practices. Two page loads each,
                // several hundred times over, is enough traffic for the
                // site to start refusing requests, and staying just under
                // that is far cheaper than backing off after being
                // turned away.
                if (i > 0 && throttleMillis() > 0) {

                    Thread.sleep(throttleMillis());
                }

                // Every row starts from a clean explore page. Reusing the
                // previous search's state is how a stale result set ends
                // up being read as the next practice.
                driver.get(baseUrl() + "/best-practice-explore");

                // A long title carrying punctuation can match nothing at
                // all, so a failed search is retried with the opening
                // words before the practice is called missing.
                String queryUsed = page.searchWithFallback(name);

                Map<String, Object> first = page.getFirstResult();

                if (queryUsed.isEmpty()
                        || first.isEmpty() || first.get("id") == null) {

                    notVerified.add(new BpVerificationReporter.NotVerified(
                            name, "No search results",
                            "Tried the full title and then \""
                                    + BestPracticeDataPage.shorten(name, 6)
                                    + "\" | listing said : "
                                    + page.getResultCountText()));

                    continue;
                }

                String foundTitle = String.valueOf(first.get("title"));

                // Search is keyword based and returns thousands of
                // results, so the top card is only the right one if its
                // title actually matches. Following it on rank alone
                // would verify a different practice and report all of its
                // fields as mismatches.
                if (!CsvUtils.matches(name, foundTitle)) {

                    notVerified.add(new BpVerificationReporter.NotVerified(
                            name, "First result is a different practice",
                            "Top result was : " + foundTitle
                                    + " | listing said : "
                                    + page.getResultCountText()
                                    + " | searched for : " + queryUsed));

                    continue;
                }

                String id = String.valueOf(first.get("id"));

                // Three attempts with a lengthening pause, because the
                // server starts refusing requests partway through a long
                // walk and answers with a bare 429 page.
                if (!page.openDetailPageWithRetry(baseUrl(), id, 3)) {

                    boolean limited = page.isRateLimited();

                    if (limited) {

                        rateLimited++;
                    }

                    notVerified.add(new BpVerificationReporter.NotVerified(
                            name,
                            limited ? "Server refused the request (429)"
                                    : "Detail page did not load",
                            page.getCurrentUrl()));

                    continue;
                }

                page.waitForImagesToSettle();

                Map<String, Object> shown = page.readDetailFields(id);

                verified++;

                for (String field : FIELDS) {

                    String expected = row.get(field);

                    Object rendered = shown.get(field);

                    String actual = rendered == null
                            ? "" : String.valueOf(rendered).trim();

                    fieldChecks.put(field,
                            fieldChecks.getOrDefault(field, 0) + 1);

                    boolean sheetIsBlank =
                            expected == null || expected.trim().isEmpty();

                    if (sheetIsBlank) {

                        // A blank cell means the practice has no value
                        // for that field, so the page should not be
                        // showing one. Skipping these would leave the
                        // commonest kind of stale data unchecked: a value
                        // that was removed from the source but still
                        // renders on the site.
                        if (!actual.isEmpty()
                                && !isPlaceholder(actual)) {

                            mismatches.add(
                                    new BpVerificationReporter.Mismatch(
                                            name, id, field,
                                            "(blank in sheet)",
                                            actual));
                        }

                        continue;
                    }

                    if (!CsvUtils.matches(expected, actual)) {

                        mismatches.add(new BpVerificationReporter.Mismatch(
                                name, id, field, expected,
                                actual.isEmpty()
                                        ? "(not rendered)" : actual));
                    }
                }

                // individual_case is a badge that is only present when the
                // answer is Yes, so absence is the correct rendering for a
                // No and this is an existence check rather than a text
                // comparison.
                String expectedCase = row.get("individual_case");

                if (expectedCase != null && !expectedCase.trim().isEmpty()) {

                    String actualCase =
                            String.valueOf(shown.get("individual_case"));

                    fieldChecks.put("individual_case",
                            fieldChecks.getOrDefault("individual_case", 0) + 1);

                    if (!CsvUtils.matches(expectedCase, actualCase)) {

                        mismatches.add(new BpVerificationReporter.Mismatch(
                                name, id, "individual_case",
                                expectedCase, actualCase));
                    }
                }

                if (Boolean.TRUE.equals(shown.get("imageBroken"))) {

                    brokenImages++;

                    mismatches.add(new BpVerificationReporter.Mismatch(
                            name, id, "image_url (broken)",
                            String.valueOf(row.get("image_url")),
                            "image did not load"));
                }

            } catch (Exception e) {

                // One awkward practice should not end the run. Record it
                // and carry on, so a single failure does not cost the
                // other five hundred.
                notVerified.add(new BpVerificationReporter.NotVerified(
                        name, e.getClass().getSimpleName(),
                        String.valueOf(e.getMessage()).split("\n")[0]));
            }
        }

        long minutes = (System.currentTimeMillis() - started) / 60000;

        StringBuilder fieldLine = new StringBuilder();

        for (Map.Entry<String, Integer> entry : fieldChecks.entrySet()) {

            if (fieldLine.length() > 0) {

                fieldLine.append(", ");
            }

            fieldLine.append(entry.getKey())
                     .append(" ").append(entry.getValue());
        }

        String[][] summary = {
                { "Source file",        csvPath() },
                { "Environment",        baseUrl() },
                { "Rows in sheet",      String.valueOf(rows.size()) },
                { "Rows checked",       String.valueOf(total) },
                { "Opened and read",    String.valueOf(verified) },
                { "Could not verify",   String.valueOf(notVerified.size()) },
                { "Field mismatches",   String.valueOf(mismatches.size()) },
                { "Broken hero images", String.valueOf(brokenImages) },
                { "Refused (429)",      String.valueOf(rateLimited)
                                        + "  (pause between practices : "
                                        + throttleMillis() + "ms)" },
                { "Comparisons made",   fieldLine.toString() },
                { "Blank cells",
                  "checked as absent - the page must not render a value" },
                { "Fields not checked",
                  "topic, keyword_1..3, nation, country, continent,"
                  + " geography, village, format, date_of_completion,"
                  + " page, sub_topic, aspect, horizontal_2, horizontal_3"
                  + " (empty in every row, constant, or not rendered)" },
                { "Run time",           minutes + " minutes" }
        };

        String path = BpVerificationReporter.write(
                mismatches, notVerified, summary);

        StringBuilder report = new StringBuilder();

        report.append("\n========== BEST PRACTICE DATA VERIFICATION ==========");

        for (String[] line : summary) {

            report.append("\n ").append(String.format("%-20s", line[0]))
                  .append(": ").append(line[1]);
        }

        if (!notVerified.isEmpty()) {

            report.append("\n\n COULD NOT VERIFY :");

            for (BpVerificationReporter.NotVerified item : notVerified) {

                report.append("\n   ").append(item.practice)
                      .append("\n      ").append(item.reason);

                if (item.detail != null && !item.detail.isEmpty()) {

                    report.append(" | ").append(cut(item.detail, 160));
                }
            }
        }

        if (!mismatches.isEmpty()) {

            // Grouped by field, because one column wrong everywhere is a
            // different problem from a few scattered edits, and that is
            // the first thing worth knowing.
            Map<String, Integer> byField = new LinkedHashMap<>();

            for (BpVerificationReporter.Mismatch item : mismatches) {

                byField.put(item.field,
                        byField.getOrDefault(item.field, 0) + 1);
            }

            report.append("\n\n MISMATCHES BY FIELD :");

            for (Map.Entry<String, Integer> entry : byField.entrySet()) {

                report.append("\n   ")
                      .append(String.format("%-20s", entry.getKey()))
                      .append(entry.getValue());
            }

            report.append("\n\n FIRST FEW MISMATCHES :");

            int shownCount = 0;

            for (BpVerificationReporter.Mismatch item : mismatches) {

                if (shownCount++ >= 10) {

                    report.append("\n   ... ")
                          .append(mismatches.size() - 10)
                          .append(" more in the workbook");

                    break;
                }

                report.append("\n   ").append(item.field)
                      .append(" | ").append(cut(item.practice, 60))
                      .append("\n      sheet : ")
                      .append(cut(item.expected, 120))
                      .append("\n      site  : ")
                      .append(cut(item.actual, 120));
            }
        }

        if (path != null) {

            report.append("\n\n Excel report : ").append(path);
        }

        report.append("\n====================================================");

        System.out.println(report);

        // Coverage is asserted first. A run that could not open most of
        // the practices has not shown the data to be correct, and
        // reporting few mismatches in that state would be misleading.
        //
        // The allowance is proportional with a floor, because a fixed
        // percentage is meaningless on a small sample. One unreachable
        // practice out of ten is ninety percent and would fail a ninety
        // five percent gate, while telling you nothing except that one
        // practice is missing, which the report already says.
        int allowed = Math.max(2, (int) Math.ceil(total * 0.05));

        Assert.assertTrue(notVerified.size() <= allowed,
                notVerified.size() + " of " + total
                        + " practices could not be opened and read, which"
                        + " is more than the " + allowed + " allowed, so"
                        + " the comparison is incomplete." + report);

        Assert.assertTrue(mismatches.isEmpty(),
                mismatches.size() + " field values differ from the sheet."
                        + report);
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

    /**
     * Whether a rendered value is a placeholder rather than real content.
     *
     * A field with nothing to show is not always an empty element. Some
     * render a dash or the word None, and treating those as real values
     * would report hundreds of practices as showing data they do not
     * have.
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
}