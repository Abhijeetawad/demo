package testcases;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.testng.Assert;
import org.testng.annotations.Test;

import base.BaseTest;
import pom.PolicyHealthPage;
import pom.PolicyHealthPage.PolicyRecord;
import utilities.ConfigReader;
import utilities.PolicyHealthReporter;

/**
 * Checks every policy in the repository for three things: the card
 * thumbnail, the document the viewer shows, and the source link.
 *
 * The sweep runs in two stages. First the listing is walked once,
 * collecting every policy's id, name and thumbnail. Then each policy is
 * opened in turn and its viewer read for the document address and the
 * source link. Finally every address collected is loaded to see whether
 * it actually serves anything.
 *
 * Opening each policy is unavoidable. Fetching the viewer's markup was
 * tried and returns only a shell, because the page builds its document
 * frame and source link with script after load, so a run using that
 * reported all 5,280 policies as having no document. That was the method
 * failing rather than the repository being empty.
 *
 * That makes this a long job, in the region of four to six hours for the
 * whole repository. It writes its workbook at the end, so set
 * policy.health.pages while developing and leave the full sweep for an
 * overnight run.
 *
 * Do not add this to the parallel suite. Three other browsers against
 * the same server is what makes a rate limit likely, and this class is
 * already asking the site for a great deal.
 */
public class PolicyHealthTest extends BaseTest {

    private static final String REPOSITORY = "policy_repository_page";

    /**
     * Policies per listing page, used only to estimate progress.
     */
    private static final int PAGE_SIZE = 15;

    private String baseUrl() {
        return ConfigReader.getApplicationUrl().replaceAll("/+$", "");
    }

    private int setting(String key, int fallback) {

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

    /**
     * Listing pages to walk. Zero walks the whole repository.
     */
    private int pageLimit() {
        return setting("policy.health.pages", 0);
    }

    /**
     * Requests running at once when probing addresses.
     *
     * This is the setting that decides whether the run is trustworthy.
     * Too many at once and the server drops connections, which looks
     * exactly like a missing file, so a healthy repository reads as
     * broken. Six is deliberately modest.
     */
    private int concurrency() {
        return setting("policy.health.concurrency", 6);
    }

    private int batchSize() {
        return setting("policy.health.batch", 120);
    }

    /**
     * Pause between opening policies. Raise it if refusals appear.
     */
    private long viewerPause() {
        return setting("policy.health.viewer.delay.ms", 300);
    }

    @Test(priority = 1)
    public void checkEveryPolicyThumbnailDocumentAndLink() {

        long started = System.currentTimeMillis();

        PolicyHealthPage page = new PolicyHealthPage(driver);

        driver.get(baseUrl() + "/" + REPOSITORY);

        Assert.assertTrue(page.waitForListingReady(60),
                "The policy repository did not render any results");

        int catalogueTotal = page.getTotalPolicies();

        int expectedPages = catalogueTotal > 0
                ? (catalogueTotal + PAGE_SIZE - 1) / PAGE_SIZE
                : 0;

        System.out.println("Repository holds " + catalogueTotal
                + " policies across about " + expectedPages + " pages");

        // -----------------------------------------------------------
        // Stage one : walk the listing
        // -----------------------------------------------------------

        List<PolicyRecord> records =
                page.collectAllPolicies(pageLimit(), 2000);

        Assert.assertFalse(records.isEmpty(),
                "No policies were collected from the listing");

        String walkEnded = page.getStopReason();

        System.out.println("Collected " + records.size()
                + " policies | the walk ended because " + walkEnded);

        // -----------------------------------------------------------
        // Stage two : open each policy
        // -----------------------------------------------------------

        long estimate = records.size()
                * (viewerPause() + 2500) / 60000;

        System.out.println("Opening " + records.size()
                + " policies to read their documents and links."
                + " Expect roughly " + estimate + " minutes.");

        int opened = 0;

        int failedToOpen = 0;

        long stageTwo = System.currentTimeMillis();

        for (int i = 0; i < records.size(); i++) {

            PolicyRecord record = records.get(i);

            if (page.openAndRead(record, baseUrl())) {

                opened++;

            } else {

                failedToOpen++;
            }

            if (viewerPause() > 0) {

                try {

                    Thread.sleep(viewerPause());

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();

                    break;
                }
            }

            if ((i + 1) % 25 == 0) {

                long minutes =
                        (System.currentTimeMillis() - stageTwo) / 60000;

                System.out.println("   opened " + (i + 1) + " of "
                        + records.size() + ", " + minutes
                        + " minutes so far"
                        + (failedToOpen > 0
                                ? ", " + failedToOpen + " did not open"
                                : ""));
            }
        }

        // -----------------------------------------------------------
        // Stage three : probe every address collected
        // -----------------------------------------------------------

        driver.get(baseUrl() + "/" + REPOSITORY);

        page.waitForListingReady(45);

        List<String> thumbnails = distinct(records, "thumbnail");

        List<String> documents = distinct(records, "pdf");

        List<String> links = distinct(records, "link");

        System.out.println("Probing " + thumbnails.size()
                + " thumbnails, " + documents.size() + " documents and "
                + links.size() + " source links");

        Map<String, String> thumbResults =
                page.probeImages(thumbnails, batchSize(), concurrency());

        Map<String, String> documentResults =
                page.probeDocuments(documents, batchSize(), concurrency());

        // Source links point at other sites, and a browser will not
        // reveal a cross origin response status, so a lower concurrency
        // is used and the result says reachable rather than working.
        Map<String, String> linkResults =
                page.probeDocuments(links, batchSize(),
                        Math.max(3, concurrency() / 2));

        // -----------------------------------------------------------
        // Attribute results back to each policy
        // -----------------------------------------------------------

        for (PolicyRecord record : records) {

            if (record.thumbnail.isEmpty()) {

                record.thumbnailStatus = "no thumbnail on the card";

            } else {

                record.thumbnailStatus = thumbResults.getOrDefault(
                        record.thumbnail, "not checked");
            }

            // A status already set means the viewer never opened, and
            // that reason is more useful than anything a probe adds.
            if (record.pdfStatus.startsWith("viewer")
                    || record.pdfStatus.startsWith("server")) {

                // leave it as it is

            } else if (record.pdfUrl.isEmpty()) {

                record.pdfStatus = "the viewer shows no document";

            } else {

                record.pdfStatus = documentResults.getOrDefault(
                        record.pdfUrl, "not checked");
            }

            if (record.linkStatus.startsWith("viewer")
                    || record.linkStatus.startsWith("server")) {

                // leave it as it is

            } else if (record.sourceLink.isEmpty()) {

                record.linkStatus = "no source link on the page";

            } else {

                record.linkStatus = linkResults.getOrDefault(
                        record.sourceLink, "not checked");
            }
        }

        report(records, catalogueTotal, expectedPages, walkEnded,
                opened, failedToOpen,
                (System.currentTimeMillis() - started) / 60000);
    }

    private List<String> distinct(List<PolicyRecord> records, String kind) {

        List<String> values = new ArrayList<>();

        for (PolicyRecord record : records) {

            String value = "thumbnail".equals(kind)
                    ? record.thumbnail
                    : "pdf".equals(kind) ? record.pdfUrl
                                         : record.sourceLink;

            if (value != null && !value.isEmpty()
                    && !values.contains(value)) {

                values.add(value);
            }
        }

        return values;
    }

    private void report(List<PolicyRecord> records, int catalogueTotal,
                        int expectedPages, String walkEnded,
                        int opened, int failedToOpen, long minutes) {

        int thumbProblems =
                PolicyHealthReporter.countProblems(records, "thumbnail");

        int documentProblems =
                PolicyHealthReporter.countProblems(records, "pdf");

        int linkProblems =
                PolicyHealthReporter.countProblems(records, "link");

        String[][] summary = {
                { "Environment",          baseUrl() },
                { "Policies in listing",  String.valueOf(catalogueTotal) },
                { "Policies collected",   String.valueOf(records.size()) },
                { "Pages expected",       String.valueOf(expectedPages) },
                { "The walk ended because", walkEnded },
                { "Policies opened",      String.valueOf(opened) },
                { "Failed to open",       String.valueOf(failedToOpen) },
                { "Thumbnail problems",   String.valueOf(thumbProblems) },
                { "Document problems",    String.valueOf(documentProblems) },
                { "Source link problems", String.valueOf(linkProblems) },
                { "How each was checked",
                  "Thumbnails came from the listing cards. Documents and"
                  + " source links needed each policy opened, because the"
                  + " viewer builds both with script after load. The"
                  + " address each points at was then requested, since a"
                  + " frame can carry a perfectly good address to a file"
                  + " that is not there." },
                { "What reachable means",
                  "An address on another site cannot have its response"
                  + " read by a browser. Reachable means the host"
                  + " answered, not that the page exists. A failure means"
                  + " the host could not be reached at all, which is the"
                  + " case that shows an error frame in place of a"
                  + " document." },
                { "Run time",             minutes + " minutes" }
        };

        String path = PolicyHealthReporter.write(records, summary);

        StringBuilder out = new StringBuilder();

        out.append("\n============== POLICY HEALTH CHECK ==============");

        for (String[] line : summary) {

            out.append("\n ").append(String.format("%-24s", line[0]))
               .append(": ").append(line[1]);
        }

        appendBreakdown(out, "THUMBNAILS",
                PolicyHealthReporter.countByStatus(records, "thumbnail"));

        appendBreakdown(out, "DOCUMENTS",
                PolicyHealthReporter.countByStatus(records, "pdf"));

        appendBreakdown(out, "SOURCE LINKS",
                PolicyHealthReporter.countByStatus(records, "link"));

        appendExamples(out, records);

        if (path != null) {

            out.append("\n\n Excel report : ").append(path);
        }

        out.append("\n================================================");

        System.out.println(out);

        // Coverage is asserted before findings. A sweep that stopped
        // early has not shown the repository to be healthy, and reporting
        // few problems in that state would be misleading.
        if (pageLimit() <= 0 && catalogueTotal > 0) {

            Assert.assertTrue(records.size() >= catalogueTotal * 0.99,
                    "Only " + records.size() + " of " + catalogueTotal
                            + " policies were collected, so the sweep is"
                            + " incomplete. The walk ended because "
                            + walkEnded + out);
        }

        Assert.assertEquals(failedToOpen, 0,
                failedToOpen + " policies could not be opened at all."
                        + out);

        Assert.assertEquals(
                thumbProblems + documentProblems + linkProblems, 0,
                thumbProblems + " thumbnails, " + documentProblems
                        + " documents and " + linkProblems
                        + " source links have problems." + out);
    }

    private void appendBreakdown(StringBuilder out, String title,
                                 Map<String, Integer> counts) {

        out.append("\n\n ").append(title).append(" :");

        for (Map.Entry<String, Integer> entry : counts.entrySet()) {

            out.append("\n   ")
               .append(String.format("%-34s", entry.getKey()))
               .append(entry.getValue());
        }
    }

    /**
     * A few named examples of each problem, so a first look does not
     * require opening the workbook.
     */
    private void appendExamples(StringBuilder out,
                                List<PolicyRecord> records) {

        Map<String, List<String>> examples = new LinkedHashMap<>();

        for (PolicyRecord record : records) {

            collect(examples, "thumbnail", record.thumbnailStatus, record);

            collect(examples, "document", record.pdfStatus, record);

            collect(examples, "source link", record.linkStatus, record);
        }

        if (examples.isEmpty()) {

            return;
        }

        out.append("\n\n EXAMPLES :");

        for (Map.Entry<String, List<String>> entry : examples.entrySet()) {

            out.append("\n   ").append(entry.getKey());

            for (String example : entry.getValue()) {

                out.append("\n      ").append(example);
            }
        }
    }

    private void collect(Map<String, List<String>> examples, String kind,
                         String status, PolicyRecord record) {

        if (PolicyHealthReporter.isHealthy(status)) {

            return;
        }

        String key = kind + " : " + status;

        List<String> list = examples.get(key);

        if (list == null) {

            list = new ArrayList<>();

            examples.put(key, list);
        }

        if (list.size() < 3) {

            String label = record.id + "  " + record.name;

            list.add(label.length() > 90
                    ? label.substring(0, 90) + " ..." : label);
        }
    }
}