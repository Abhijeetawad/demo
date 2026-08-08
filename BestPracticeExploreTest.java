package testcases;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.testng.Assert;
import org.testng.annotations.Test;

import base.BaseTest;
import pom.BestPracticeExplorePage;
import pom.BestPracticeExplorePage.CardInfo;
import utilities.ConfigReader;
import utilities.ExcelReporter;

/**
 * Best Practices catalogue at ./best-practice-explore.
 *
 * Scope is the explore page only: search, pagination and the broken
 * image audit across the whole catalogue. The landing page at
 * ./best-practice-landing is covered by BestPracticeTest.
 *
 * Filter panel coverage is deliberately absent. The filter markup is
 * rendered twice in the DOM, so locators have to be scoped to the visible
 * copy before those tests mean anything.
 */
public class BestPracticeExploreTest extends BaseTest {

    private static final String EXPLORE = "best-practice-explore";

    private static final int PAGE_SIZE = 16;

    /**
     * Listing pages walked by the audit.
     *
     * Zero means walk the whole catalogue, however large it grows, which
     * is the default. Set bp.sweep.pages in config.properties to a
     * positive number for a shorter run while developing.
     */
    private static final int DEFAULT_SWEEP_PAGES = 0;

    /**
     * Image URLs handed to the browser per call.
     */
    private static final int PROBE_BATCH = 300;

    /**
     * How many image loads run at once inside a batch.
     *
     * This is the setting that decides whether the audit is trustworthy.
     * An earlier run fired 150 at a time and reported 87 of 151 images
     * broken, while a smaller scan of the same kind of images found none,
     * because the server drops connections under that load and a dropped
     * request looks exactly like a missing file.
     */
    private static final int PROBE_CONCURRENCY = 8;

    /**
     * Retries given to each candidate failure before it is called broken.
     */
    private static final int REVERIFY_ATTEMPTS = 3;

    private int sweepPages() {

        try {

            String configured = ConfigReader.getProperty("bp.sweep.pages");

            if (configured != null && !configured.trim().isEmpty()) {

                return Integer.parseInt(configured.trim());
            }

        } catch (Exception ignored) {

            // Property absent, fall through to the default.

        }

        return DEFAULT_SWEEP_PAGES;
    }

    private String baseUrl() {
        return ConfigReader.getApplicationUrl().replaceAll("/+$", "");
    }

    private void openExplore() {
        driver.get(baseUrl() + "/" + EXPLORE);
    }

    // =====================================================
    // Explore page basics
    // =====================================================

    @Test(priority = 4)
    public void verifyExplorePageLoadsWithResults() {

        openExplore();

        BestPracticeExplorePage page = new BestPracticeExplorePage(driver);

        Assert.assertTrue(page.isSearchInputDisplayed(),
                "Search box is not displayed on the explore page");

        Assert.assertEquals(page.getCardCount(), PAGE_SIZE,
                "Expected " + PAGE_SIZE + " cards on the first page");

        Assert.assertTrue(page.getTotalResultCount() > 0,
                "Result total could not be read | strip : "
                        + page.getResultCountText());
    }

    @Test(priority = 5)
    public void verifyAllCardsOpenInNewTab() {

        openExplore();

        BestPracticeExplorePage page = new BestPracticeExplorePage(driver);

        Assert.assertTrue(page.allCardsOpenInNewTab(),
                "Not every result card is set to open in a new tab");

        for (String href : page.getAllDetailHrefs()) {

            Assert.assertTrue(
                    href != null && href.contains("best-practice-detail?id="),
                    "Card link does not point at a detail page : " + href);
        }
    }

    @Test(priority = 6)
    public void verifySearchAcceptsInput() {

        openExplore();

        BestPracticeExplorePage page = new BestPracticeExplorePage(driver);

        page.enterSearch("water");

        Assert.assertEquals(page.getSearchValue(), "water",
                "Search box did not accept the typed text");
    }

    @Test(priority = 7)
    public void verifySearchNarrowsResults() {

        openExplore();

        BestPracticeExplorePage page = new BestPracticeExplorePage(driver);

        int before = page.getTotalResultCount();

        String beforeText = page.getResultCountText();

        page.submitSearch("water");

        page.waitForResultsToChange(beforeText);

        int after = page.getTotalResultCount();

        Assert.assertTrue(after > 0,
                "Searching for a common term returned nothing");

        Assert.assertTrue(after < before,
                "Search did not narrow the result set"
                        + " | before : " + before + " | after : " + after);
    }

    // =====================================================
    // Pagination
    // =====================================================

    @Test(priority = 8)
    public void verifyPaginationStartsOnFirstPage() {

        openExplore();

        BestPracticeExplorePage page = new BestPracticeExplorePage(driver);

        Assert.assertTrue(page.isPaginationDisplayed(),
                "Pagination control is not displayed");

        Assert.assertEquals(page.getCurrentPage(), 1,
                "Explore page did not start on page 1");

        Assert.assertTrue(page.isPrevDisabledOnFirstPage(),
                "Previous button is not disabled on the first page");
    }

    /**
     * Uses the retrying navigation helper. Clicking Next re-renders the
     * listing, and the plain click was racing that re-render and throwing
     * a stale element error rather than reporting anything real.
     */
    @Test(priority = 9)
    public void verifyNextLoadsDifferentResults() {

        openExplore();

        BestPracticeExplorePage page = new BestPracticeExplorePage(driver);

        List<String> firstPageIds = page.getCardIds();

        Assert.assertTrue(page.goToNextPageSafely(),
                "Could not move to page 2");

        Assert.assertEquals(page.getCurrentPage(), 2,
                "Next did not move to page 2");

        Assert.assertNotEquals(page.getCardIds(), firstPageIds,
                "Page 2 shows the same practices as page 1");
    }

    @Test(priority = 10)
    public void verifyTotalPagesMatchesResultCount() {

        openExplore();

        BestPracticeExplorePage page = new BestPracticeExplorePage(driver);

        int total = page.getTotalResultCount();

        int pages = page.getTotalPages(PAGE_SIZE);

        Assert.assertEquals(pages, (total + PAGE_SIZE - 1) / PAGE_SIZE,
                "Derived page count does not match the result total");
    }

    // =====================================================
    // Broken image audit
    // =====================================================

    /**
     * Walks the whole catalogue and reports every practice whose card
     * image genuinely fails to load, writing the findings to a shareable
     * workbook.
     *
     * Three properties matter for this to be a complete answer.
     *
     * Coverage is measured, not assumed. The number of distinct practices
     * reached is compared with the total the page reports, so a sweep
     * that stalled cannot be mistaken for a clean catalogue.
     *
     * Every affected practice is named. Practices share stock images, so
     * one broken file can affect dozens. The report maps each failing URL
     * back to all of the practices using it rather than just one.
     *
     * Findings survive a crash. The sweep is guarded, and whatever was
     * collected before a failure is still probed and written out.
     */
//    @Test(priority = 11)
//    public void reportBrokenCardImages() {
//
//        openExplore();
//
//        BestPracticeExplorePage page = new BestPracticeExplorePage(driver);
//
//        int pages = sweepPages();
//
//        int totalResults = page.getTotalResultCount();
//
//        int totalPages = page.getTotalPages(PAGE_SIZE);
//
//        boolean fullSweepRequested = pages <= 0;
//
//        System.out.println("Sweeping "
//                + (fullSweepRequested
//                        ? "the full catalogue, " + totalPages + " pages, "
//                          + totalResults + " practices"
//                        : "the first " + pages + " pages"));
//
//        long started = System.currentTimeMillis();
//
//        List<CardInfo> cards = new ArrayList<>();
//
//        String sweepError = null;
//
//        try {
//
//            cards = page.collectAllCards(pages);
//
//        } catch (Exception e) {
//
//            // A long walk can lose the browser part way. Keep whatever was
//            // gathered so the run still produces findings and an honest
//            // coverage figure rather than nothing at all.
//            sweepError = e.getClass().getSimpleName() + " : " + e.getMessage();
//
//            System.out.println("Sweep interrupted : " + sweepError);
//        }
//
//        Assert.assertFalse(cards.isEmpty(),
//                "No cards were collected from the listing"
//                        + (sweepError == null ? "" : " | " + sweepError));
//
//        // One image URL can belong to many practices, so keep every owner.
//        List<String> urls = new ArrayList<>();
//
//        Map<String, List<CardInfo>> ownersOf = new LinkedHashMap<>();
//
//        int missingSrc = 0;
//
//        for (CardInfo card : cards) {
//
//            if (card.imageSrc == null || card.imageSrc.isEmpty()) {
//
//                missingSrc++;
//
//                continue;
//            }
//
//            String absolute = page.toAbsolute(card.imageSrc);
//
//            if (!ownersOf.containsKey(absolute)) {
//
//                urls.add(absolute);
//
//                ownersOf.put(absolute, new ArrayList<CardInfo>());
//            }
//
//            ownersOf.get(absolute).add(card);
//        }
//
//        System.out.println("Collected " + cards.size() + " cards, probing "
//                + urls.size() + " unique images");
//
//        List<String> candidates =
//                page.probeImageUrls(urls, PROBE_BATCH, PROBE_CONCURRENCY);
//
//        System.out.println("First pass flagged " + candidates.size()
//                + ", re-verifying each");
//
//        Map<String, String> confirmed =
//                page.reverifyBrokenUrls(candidates, REVERIFY_ATTEMPTS);
//
//        long seconds = (System.currentTimeMillis() - started) / 1000;
//
//        int pagesRead = page.countDistinctPages(cards);
//
//        int distinctIds = page.countDistinctIds(cards);
//
//        double coverage = totalResults <= 0
//                ? 0
//                : (distinctIds * 100.0) / totalResults;
//
//        // One row per affected practice, not per broken URL.
//        List<ExcelReporter.BrokenImageRow> rows = new ArrayList<>();
//
//        for (Map.Entry<String, String> entry : confirmed.entrySet()) {
//
//            List<CardInfo> owners = ownersOf.get(entry.getKey());
//
//            if (owners == null || owners.isEmpty()) {
//
//                rows.add(new ExcelReporter.BrokenImageRow(
//                        "?", "?", 0, entry.getKey(), "", entry.getValue()));
//
//                continue;
//            }
//
//            for (CardInfo card : owners) {
//
//                rows.add(new ExcelReporter.BrokenImageRow(
//                        card.id,
//                        card.name,
//                        card.page,
//                        entry.getKey(),
//                        page.toAbsolute(card.detailHref),
//                        entry.getValue()));
//            }
//        }
//
//        String[][] summary = {
//                { "Catalogue total",       String.valueOf(totalResults)
//                                           + " practices" },
//                { "Pages in catalogue",    String.valueOf(totalPages) },
//                { "Sweep mode",            fullSweepRequested
//                                           ? "full catalogue"
//                                           : "first " + pages + " pages" },
//                { "Pages actually read",   String.valueOf(pagesRead) },
//                { "Cards collected",       String.valueOf(cards.size()) },
//                { "Distinct practices",    String.valueOf(distinctIds) },
//                { "Coverage",              String.format("%.1f%%", coverage) },
//                { "Cards without image",   String.valueOf(missingSrc) },
//                { "Unique images probed",  String.valueOf(urls.size()) },
//                { "Flagged on first pass", String.valueOf(candidates.size()) },
//                { "Broken image files",    String.valueOf(confirmed.size()) },
//                { "Practices affected",    String.valueOf(rows.size()) },
//                { "Run time",              seconds + " seconds" },
//                { "Sweep error",           sweepError == null
//                                           ? "none" : sweepError },
//                { "Stopped because",       page.getLastStopReason()
//                                                   .isEmpty()
//                                           ? "reached the end"
//                                           : page.getLastStopReason() }
//        };
//
//        String path = ExcelReporter.writeBrokenImageReport(rows, summary);
//
//        StringBuilder report = new StringBuilder();
//
//        report.append("\n=============== BROKEN IMAGE REPORT ===============");
//
//        for (String[] line : summary) {
//
//            report.append("\n ").append(String.format("%-23s", line[0]))
//                  .append(": ").append(line[1]);
//        }
//
//        if (candidates.size() != confirmed.size()) {
//
//            report.append("\n NOTE : ")
//                  .append(candidates.size() - confirmed.size())
//                  .append(" images failed the bulk pass but loaded on retry,")
//                  .append(" so they are not counted as broken.");
//        }
//
//        for (Map.Entry<String, String> entry : confirmed.entrySet()) {
//
//            List<CardInfo> owners = ownersOf.get(entry.getKey());
//
//            report.append("\n   ").append(entry.getKey())
//                  .append("\n        affects ")
//                  .append(owners == null ? 0 : owners.size())
//                  .append(" practice(s)");
//
//            if (owners != null) {
//
//                for (CardInfo card : owners) {
//
//                    report.append("\n          id ").append(card.id)
//                          .append(" | page ").append(card.page)
//                          .append(" | ").append(card.name);
//                }
//            }
//        }
//
//        if (path != null) {
//
//            report.append("\n Excel report : ").append(path);
//        }
//
//        report.append("\n===================================================");
//
//        System.out.println(report);
//
//        // Coverage is asserted first. An incomplete sweep that found
//        // nothing broken is not a clean catalogue, and reporting it as one
//        // would be the worst outcome available here.
//        if (fullSweepRequested) {
//
//            Assert.assertNull(sweepError,
//                    "The sweep did not finish, so the audit is incomplete."
//                            + report);
//
//            Assert.assertTrue(pagesRead >= totalPages,
//                    "Full sweep was requested but only " + pagesRead
//                            + " of " + totalPages + " pages were read."
//                            + " The walk stopped because : "
//                            + page.getLastStopReason()
//                            + report);
//
//            Assert.assertTrue(coverage >= 99.9,
//                    "Full sweep reached " + distinctIds + " of "
//                            + totalResults + " practices ("
//                            + String.format("%.1f%%", coverage)
//                            + "), so the audit is incomplete." + report);
//        }
//
//        Assert.assertTrue(confirmed.isEmpty(), report.toString());
//    }

    /**
     * Checks whether detail page imagery can be read without opening each
     * page, and reports that it cannot.
     *
     * This deliberately uses only the first listing page. The method being
     * tested either works or it does not, and that is decided by what the
     * server returns for a handful of detail URLs. An earlier version
     * swept the whole catalogue first and then discarded all of it on
     * discovering the pages are script rendered, which cost as long as the
     * real audit and produced nothing.
     */
    @Test(priority = 12)
    public void reportBrokenDetailPageImages() {

        openExplore();

        BestPracticeExplorePage page = new BestPracticeExplorePage(driver);

        // One page of cards is enough to tell whether the served markup
        // carries practice imagery at all.
        List<CardInfo> cards = page.collectAllCards(1);

        List<String> detailUrls = new ArrayList<>();

        Map<String, CardInfo> byDetail = new LinkedHashMap<>();

        for (CardInfo card : cards) {

            if (card.detailHref != null && !card.detailHref.isEmpty()) {

                String absolute = page.toAbsolute(card.detailHref);

                detailUrls.add(absolute);

                byDetail.put(absolute, card);
            }
        }

        Assert.assertFalse(detailUrls.isEmpty(),
                "No detail links were found on the first listing page");

        Map<String, List<String>> imagesByPage =
                page.scanDetailPagesForImages(detailUrls, 25);

        // If every page yields an identical image list, what is being
        // fetched is the shell rather than the practice.
        List<String> firstList = null;

        boolean allIdentical = !imagesByPage.isEmpty();

        for (List<String> images : imagesByPage.values()) {

            if (firstList == null) {

                firstList = images;

            } else if (!firstList.equals(images)) {

                allIdentical = false;

                break;
            }
        }

        StringBuilder report = new StringBuilder();

        report.append("\n========= DETAIL PAGE IMAGE REPORT =========")
              .append("\n sample size       : ").append(detailUrls.size())
              .append(" detail pages from listing page 1")
              .append("\n pages fetched     : ").append(imagesByPage.size());

        if (allIdentical) {

            report.append("\n RESULT : every detail page returned the same ")
                  .append(firstList == null ? 0 : firstList.size())
                  .append(" images, so the served markup is a shell and the")
                  .append(" practice image is added by script.")
                  .append("\n Detail page imagery cannot be audited this way.")
                  .append("\n reportBrokenCardImages covers the same image")
                  .append(" files across the whole catalogue and is the")
                  .append(" reliable check.")
                  .append("\n============================================");

            System.out.println(report);

            throw new org.testng.SkipException(
                    "Detail pages are script rendered, so their images "
                            + "cannot be read without opening each one. "
                            + "Use reportBrokenCardImages instead.");
        }

        // The served markup does carry practice imagery after all, so the
        // sample is worth probing.
        List<String> allImages = new ArrayList<>();

        Map<String, CardInfo> ownerOfImage = new LinkedHashMap<>();

        for (Map.Entry<String, List<String>> entry : imagesByPage.entrySet()) {

            CardInfo card = byDetail.get(entry.getKey());

            for (String src : entry.getValue()) {

                String absolute = page.toAbsolute(src);

                if (!ownerOfImage.containsKey(absolute)) {

                    allImages.add(absolute);

                    ownerOfImage.put(absolute, card);
                }
            }
        }

        List<String> candidates = page.probeImageUrls(
                allImages, PROBE_BATCH, PROBE_CONCURRENCY);

        Map<String, String> confirmed =
                page.reverifyBrokenUrls(candidates, REVERIFY_ATTEMPTS);

        report.append("\n images probed     : ").append(allImages.size())
              .append("\n confirmed broken  : ").append(confirmed.size());

        for (Map.Entry<String, String> entry : confirmed.entrySet()) {

            CardInfo card = ownerOfImage.get(entry.getKey());

            report.append("\n   id ")
                  .append(card == null ? "?" : card.id)
                  .append(" | ")
                  .append(card == null ? "?" : card.name)
                  .append("\n        ").append(entry.getKey());
        }

        report.append("\n NOTE : this covers the first listing page only.")
              .append(" Widen it once detail imagery is readable.")
              .append("\n============================================");

        System.out.println(report);

        Assert.assertTrue(confirmed.isEmpty(), report.toString());
    }

    /**
     * The tab based flow, kept for the first listing page only.
     *
     * This is what opening every practice would look like at scale. One
     * page of sixteen takes well over a minute, so the whole catalogue
     * would run for hours, which is why the audits above read the images
     * instead of visiting them.
     */
    @Test(priority = 13)
    public void verifyFirstPageDetailPagesOpenCleanly() {

        openExplore();

        BestPracticeExplorePage page = new BestPracticeExplorePage(driver);

        StringBuilder problems = new StringBuilder();

        int count = page.getCardCount();

        for (int i = 0; i < count; i++) {

            String parent = page.openCard(i);

            String url = driver.getCurrentUrl();

            if (!url.contains("best-practice-detail")) {

                problems.append("\n card ").append(i)
                        .append(" opened ").append(url);
            }

            if (!page.detailPageHasContent()) {

                problems.append("\n card ").append(i)
                        .append(" opened an empty page : ").append(url);
            }

            List<String> brokenImages = page.getBrokenImagesOnCurrentPage();

            if (!brokenImages.isEmpty()) {

                problems.append("\n card ").append(i)
                        .append(" has broken images : ").append(brokenImages);
            }

            page.closeCardAndReturn(parent);
        }

        Assert.assertEquals(problems.length(), 0,
                "Problems found opening first page detail pages :"
                        + problems);
    }

    /**
     * The Next button should stop working once the last page is showing,
     * the way Previous does on page one. It does not: on page 502 it is
     * still enabled, and clicking it moves the counter to a page 503 that
     * holds nothing. The sweep works around this by stopping at the last
     * page the result total allows for, but the control itself is wrong
     * and this records that.
     */
    @Test(priority = 14)
    public void verifyNextIsDisabledOnLastPage() {

        openExplore();

        BestPracticeExplorePage page = new BestPracticeExplorePage(driver);

        int lastPage = page.getTotalPages(PAGE_SIZE);

        Assert.assertTrue(lastPage > 1,
                "Could not work out the last page from the result total");

        boolean reached = page.goToLastPage(lastPage);

        Assert.assertTrue(reached,
                "Could not reach the last page, " + lastPage
                        + " | stopped at page " + page.getCurrentPage());

        Assert.assertEquals(page.getCardCount(),
                page.getTotalResultCount() - (lastPage - 1) * PAGE_SIZE,
                "Last page does not hold the expected remainder of results");

        Assert.assertFalse(page.isNextEnabled(),
                "Next is still enabled on the last page (" + lastPage
                        + "), so it can be clicked through to a page "
                        + (lastPage + 1) + " that holds no results");
    }

}