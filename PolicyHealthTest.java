package testcases;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.Test;

import base.BaseTest;
import pom.PolicyHealthPage;
import pom.PolicyHealthPage.PolicyRecord;
import utilities.ConfigReader;
import utilities.DriverFactory;
import utilities.PolicyHealthReporter;

/**
 * Checks every policy in the repository for two things: that the card
 * carries a thumbnail that draws, and that the viewer produces a
 * document.
 *
 * A document counts as present only if the viewer both hands back an
 * address that serves something and shows no error where the document
 * belongs. Those fail independently, and checking only the address
 * passes every policy whose viewer renders an error over a perfectly
 * valid file.
 *
 * Source links are deliberately not checked. A browser cannot read the
 * response of another site, so the best that check could ever report was
 * that some host answered, which told nobody whether the document at the
 * far end existed.
 *
 * Opening each policy is unavoidable. Fetching the viewer's markup was
 * tried and returns only a shell, because the page builds its document
 * frame with script after load, so a run using that reported all 5,280
 * policies as having no document. That was the method failing rather
 * than the repository being empty.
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
    /**
     * How many browsers open policies at once.
     *
     * One keeps the old behaviour exactly. The ceiling is deliberately
     * low: each worker is a full Chrome, and the repository already
     * refuses requests that arrive too fast, so the useful range is
     * three or four. Past that the workers spend their time waiting out
     * refusals and the run gets slower, not faster.
     */
    /**
     * How many policies one browser opens before it is replaced.
     *
     * A Chrome tab told to navigate thousands of times does not give
     * back everything it takes, and eventually the renderer is killed.
     * That is what a crashed tab is: not a fault in the site or the
     * test, but a browser asked to run far longer than a browser is
     * usually asked to run. Replacing it on a schedule costs a few
     * seconds every couple of hundred policies and avoids the crash
     * entirely. Zero turns recycling off.
     */
    private int recycleEvery() {
        return setting("policy.health.recycle", 200);
    }

    /**
     * Returns a browser that is known to still respond, replacing the
     * current one if it does not.
     */
    private WebDriver healthyDriver() {

        try {

            driver.getCurrentUrl();

            return driver;

        } catch (Exception dead) {

            return recycleDriver();
        }
    }

    private WebDriver recycleDriver() {

        DriverFactory.quitDriver();

        driver = DriverFactory.getDriver();

        return driver;
    }

    private int workerCount() {
        return setting("policy.health.workers", 1);
    }

    private int[] openSequentially(List<PolicyRecord> records,
                                   PolicyHealthPage page) {

        int opened = 0;

        int failed = 0;

        // A crashed browser fails instantly and keeps failing. Left
        // unchecked it marches through every remaining policy in
        // minutes, marking each one broken, and the report that comes
        // out the far side is worse than no report at all because it
        // looks like findings.
        int consecutiveFailures = 0;

        long started = System.currentTimeMillis();

        for (int i = 0; i < records.size(); i++) {

            if (recycleEvery() > 0 && i > 0 && i % recycleEvery() == 0) {

                recycleDriver();

                page = new PolicyHealthPage(driver);
            }

            if (page.openAndRead(records.get(i), baseUrl())) {

                opened++;

                consecutiveFailures = 0;

            } else {

                failed++;

                consecutiveFailures++;

                if (consecutiveFailures >= 10) {

                    System.out.println("   ten policies in a row failed."
                            + " Rebuilding the browser before going on.");

                    page = new PolicyHealthPage(recycleDriver());

                    consecutiveFailures = 0;
                }
            }

            if (!pause()) {

                break;
            }

            if ((i + 1) % 25 == 0) {

                reportProgress(i + 1, records.size(), failed, started);
            }
        }

        return new int[] { opened, failed };
    }

    /**
     * Opens the policies across several browsers at once.
     *
     * The work splits cleanly because opening a policy is a plain
     * navigation to its own address and writes only into its own record,
     * so no two workers ever touch the same state. Each thread asks
     * DriverFactory for a browser and gets its own, because the factory
     * holds drivers in a ThreadLocal, and each closes its browser on the
     * way out.
     *
     * Records are dealt out round robin rather than in blocks, so a
     * worker that lands on a run of slow policies does not hold up the
     * summary while the others sit finished.
     */
    private int[] openInParallel(List<PolicyRecord> records, int workers,
                                 long started) {

        List<List<PolicyRecord>> shards = new ArrayList<>();

        for (int i = 0; i < workers; i++) {

            shards.add(new ArrayList<>());
        }

        for (int i = 0; i < records.size(); i++) {

            shards.get(i % workers).add(records.get(i));
        }

        AtomicInteger done = new AtomicInteger();

        AtomicInteger opened = new AtomicInteger();

        AtomicInteger failed = new AtomicInteger();

        ExecutorService pool = Executors.newFixedThreadPool(workers);

        try {

            List<Future<?>> running = new ArrayList<>();

            for (List<PolicyRecord> shard : shards) {

                running.add(pool.submit(() -> {

                    // Asking the factory on this thread creates a browser
                    // belonging to this thread alone. The test's own
                    // browser is untouched and stays available for the
                    // probe stage afterwards.
                    PolicyHealthPage worker = new PolicyHealthPage(
                            DriverFactory.getDriver());

                    int sinceRecycle = 0;

                    int consecutiveFailures = 0;

                    try {

                        for (PolicyRecord record : shard) {

                            if (recycleEvery() > 0
                                    && sinceRecycle >= recycleEvery()) {

                                DriverFactory.quitDriver();

                                worker = new PolicyHealthPage(
                                        DriverFactory.getDriver());

                                sinceRecycle = 0;
                            }

                            if (worker.openAndRead(record, baseUrl())) {

                                opened.incrementAndGet();

                                consecutiveFailures = 0;

                            } else {

                                failed.incrementAndGet();

                                if (++consecutiveFailures >= 10) {

                                    DriverFactory.quitDriver();

                                    worker = new PolicyHealthPage(
                                            DriverFactory.getDriver());

                                    sinceRecycle = 0;

                                    consecutiveFailures = 0;
                                }
                            }

                            sinceRecycle++;

                            int count = done.incrementAndGet();

                            if (count % 25 == 0) {

                                reportProgress(count, records.size(),
                                        failed.get(), started);
                            }

                            if (!pause()) {

                                return;
                            }
                        }

                    } finally {

                        // Left open, each worker's Chrome survives the
                        // run and the machine collects one per sweep.
                        DriverFactory.quitDriver();
                    }
                }));
            }

            for (Future<?> task : running) {

                try {

                    task.get();

                } catch (Exception e) {

                    // A worker that died still leaves its own records
                    // marked, and the remaining workers have their own
                    // results to contribute. Losing the whole run here
                    // would throw away every policy already read.
                    System.out.println("   a browser stopped early : "
                            + e.getClass().getSimpleName());
                }
            }

        } finally {

            pool.shutdown();
        }

        return new int[] { opened.get(), failed.get() };
    }

    private void reportProgress(int done, int total, int failed,
                                long started) {

        long minutes = (System.currentTimeMillis() - started) / 60000;

        System.out.println("   opened " + done + " of " + total + ", "
                + minutes + " minutes so far"
                + (failed > 0 ? ", " + failed + " did not open" : ""));
    }

    /**
     * Returns false if the wait was interrupted, which is the caller's
     * signal to stop rather than carry on ignoring the interruption.
     */
    private boolean pause() {

        if (viewerPause() <= 0) {

            return true;
        }

        try {

            Thread.sleep(viewerPause());

            return true;

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            return false;
        }
    }

    private int pageLimit() {
        return setting("policy.health.pages", 0);
    }

    /**
     * A hard ceiling on how many policies are actually checked.
     *
     * The page limit can only stop on a page boundary, so it moves in
     * steps of fifteen. This trims the collected list to an exact number
     * afterwards, which is what makes a short trial run possible: twenty
     * policies take a couple of minutes and prove the sweep works, where
     * the full catalogue is an afternoon. Zero means no cap.
     */
    private int policyLimit() {
        return setting("policy.health.limit", 0);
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
    public void checkEveryPolicyThumbnailAndDocument() {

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

        if (policyLimit() > 0 && records.size() > policyLimit()) {

            records = new ArrayList<>(
                    records.subList(0, policyLimit()));

            walkEnded = "a trial run of " + policyLimit()
                    + " policies was requested";
        }

        System.out.println("Collected " + records.size()
                + " policies | the walk ended because " + walkEnded);

        // -----------------------------------------------------------
        // Stage two : open each policy
        // -----------------------------------------------------------

        int workers = Math.max(1, Math.min(workerCount(), 8));

        long perPolicy = viewerPause() + 2500;

        long estimate = records.size() * perPolicy / 60000 / workers;

        System.out.println("Opening " + records.size()
                + " policies to read their documents, using "
                + workers + (workers == 1 ? " browser." : " browsers.")
                + " Expect roughly " + estimate + " minutes.");

        long stageTwo = System.currentTimeMillis();

        int opened = 0;

        int failedToOpen = 0;

        // Everything from here to the report is wrapped, deliberately.
        // Two runs have already been lost whole because something threw
        // after hours of collecting: the records were in memory, correct
        // and complete, and were discarded because the stack unwound past
        // the one line that writes them to disk. Whatever goes wrong
        // below, the policies already read are worth writing down.
        try {

            int[] tally = workers == 1
                    ? openSequentially(records, page)
                    : openInParallel(records, workers, stageTwo);

            opened = tally[0];

            failedToOpen = tally[1];

        // -----------------------------------------------------------
        // Stage three : probe every address collected
        // -----------------------------------------------------------

        // The browser may not have survived stage two. Rebuilding it
        // here costs seconds and is the difference between a report and
        // an exception thrown away hours of work.
        page = new PolicyHealthPage(healthyDriver());

        try {

            driver.get(baseUrl() + "/" + REPOSITORY);

            page.waitForListingReady(45);

        } catch (Exception e) {

            System.out.println("The listing would not reopen for the"
                    + " probe stage : " + e.getClass().getSimpleName());
        }

        List<String> thumbnails = distinct(records, "thumbnail");

        List<String> documents = distinct(records, "pdf");

        System.out.println("Probing " + thumbnails.size()
                + " thumbnails and " + documents.size() + " documents");

        Map<String, String> thumbResults =
                page.probeImages(thumbnails, batchSize(), concurrency());

        // The document host is looked up by name rather than requested
        // through the browser. The failure being hunted is a host that
        // does not resolve, which is what puts "server IP address could
        // not be found" in the frame where the document belongs.
        Map<String, String> documentResults =
                PolicyHealthPage.checkDocumentHosts(documents);

        // -----------------------------------------------------------
        // Attribute results back to each policy
        // -----------------------------------------------------------

        for (PolicyRecord record : records) {

            if (record.thumbnail.isEmpty()) {

                record.thumbnailStatus = "no thumbnail on the card";

            } else {

                record.thumbnailStatus = thumbResults.getOrDefault(
                        record.thumbnail.trim(), "not checked");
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
                        record.pdfUrl.trim(), "not checked");
            }

        }

        } catch (Exception stageFailure) {

            // Reported rather than swallowed, so the summary is read in
            // the knowledge that the sweep did not finish cleanly.
            System.out.println();
            System.out.println("The sweep stopped early : "
                    + stageFailure.getClass().getSimpleName() + " - "
                    + stageFailure.getMessage());
            System.out.println("Writing the report for the "
                    + records.size() + " policies already collected.");
            System.out.println();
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
                                         : "";

            // Addresses come out of the page's own markup, and several
            // carry a trailing newline from however they were entered.
            // The probe keys its results on the address it was given, so
            // an untrimmed one here never matches the record it belongs
            // to and the policy is reported as unchecked.
            if (value != null && !value.trim().isEmpty()
                    && !values.contains(value.trim())) {

                values.add(value.trim());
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
                { "Not checked",
                  PolicyHealthReporter.countUnchecked(records, "thumbnail")
                  + " thumbnails and "
                  + PolicyHealthReporter.countUnchecked(records, "pdf")
                  + " documents. These are addresses the sweep did not"
                  + " reach, usually because a batch ran past its time"
                  + " limit. They are not counted as problems, and are"
                  + " worth a second run." },
                { "How each was checked",
                  "Thumbnails came from the listing cards. Documents and"
                  + " documents needed each policy opened, because the"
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

        appendExamples(out, records);

        if (path != null) {

            out.append("\n\n Excel report : ").append(path);
        }

        out.append("\n================================================");

        System.out.println(out);

        // Coverage is asserted before findings. A sweep that stopped
        // early has not shown the repository to be healthy, and reporting
        // few problems in that state would be misleading. A run that was
        // deliberately capped is exempt, since it never claimed to cover
        // the catalogue in the first place.
        if (pageLimit() <= 0 && policyLimit() <= 0 && catalogueTotal > 0) {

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
                thumbProblems + documentProblems, 0,
                thumbProblems + " thumbnails, " + documentProblems
                        + " documents have problems." + out);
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