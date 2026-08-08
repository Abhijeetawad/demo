package testcases;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.testng.Assert;
import org.testng.annotations.Test;

import base.BaseTest;
import pom.StateProfilePage;
import utilities.ConfigReader;
import utilities.DownloadUtils;

/**
 * State Profile page at ./state_scorecard_profile.
 *
 * Built to match the Sector Profile suite, with the differences the page
 * actually has. There is no sector filter here, only two theme pills
 * rather than ten, around two dozen indicator cards rather than two
 * hundred and fifty, and no PARAKH indicators, since those belong to the
 * education sector on the Sector Profile.
 *
 * No @BeforeMethod, so one failure stays one failure rather than turning
 * the rest of the class into skips.
 */
public class StateProfileTest extends BaseTest {
    /**
     * The 28 states and 8 union territories the selector must offer.
     *
     * India is deliberately not in this list. Some profiles offer it as a
     * national roll up and some do not, so it is reported rather than
     * required, and the count is checked against the 36 real entries that
     * are always there.
     */
    private static final String[] EXPECTED_STATES = {
            "Andhra Pradesh", "Arunachal Pradesh", "Assam", "Bihar",
            "Chhattisgarh", "Goa", "Gujarat", "Haryana",
            "Himachal Pradesh", "Jharkhand", "Karnataka", "Kerala",
            "Madhya Pradesh", "Maharashtra", "Manipur", "Meghalaya",
            "Mizoram", "Nagaland", "Odisha", "Punjab",
            "Rajasthan", "Sikkim", "Tamil Nadu", "Telangana",
            "Tripura", "Uttar Pradesh", "Uttarakhand", "West Bengal"
    };

    private static final String[] EXPECTED_UTS = {
            "Andaman and Nicobar Islands", "Chandigarh",
            "Dadra and Nagar Haveli and Daman and Diu", "Delhi",
            "Jammu and Kashmir", "Ladakh", "Lakshadweep", "Puducherry"
    };


    private static final String PROFILE = "state_scorecard_profile";

    /**
     * The state used wherever a single state is enough.
     */
    private static final String SAMPLE_STATE = "Kerala";

    /**
     * The summary tiles above the map.
     */
    private static final String[] SUMMARY_LABELS = {
            "Population",
            "Area",
            "Aspirational Districts",
            "Aspirational Blocks"
    };

    private String baseUrl() {
        return ConfigReader.getApplicationUrl().replaceAll("/+$", "");
    }

    private void openProfile() {

        driver.get(baseUrl() + "/" + PROFILE);

        new StateProfilePage(driver).waitForProfileToLoad();
    }

    // =====================================================
    // Page load and state selector
    // =====================================================

    @Test(priority = 1)
    public void verifyProfileLoads() {

        openProfile();

        StateProfilePage page = new StateProfilePage(driver);

        Assert.assertTrue(page.isBreadcrumbDisplayed(),
                "Breadcrumb is not displayed");

        Assert.assertTrue(page.isStateSelectorDisplayed(),
                "State selector is not displayed");

        Assert.assertTrue(page.getIndicatorCardCount() > 0,
                "No indicator cards rendered");
    }

    /**
     * The selector must offer all 28 states and all 8 union territories.
     *
     * An earlier version demanded exactly 37 entries on the assumption
     * that India was always offered alongside them. It is not, so the
     * count is derived from what the page actually lists and India is
     * reported rather than required.
     */
    @Test(priority = 2)
    public void verifyStateSelectorOptions() {

        openProfile();

        StateProfilePage page = new StateProfilePage(driver);

        page.openStateDropdown();

        List<String> labels = page.getStateOptionLabels();

        boolean offersIndia = labels.contains("India");

        System.out.println("State selector offers " + labels.size()
                + " entries, India " + (offersIndia ? "included" : "absent"));

        for (String state : EXPECTED_STATES) {

            Assert.assertTrue(labels.contains(state),
                    "State missing from the selector : " + state
                            + " | Actual : " + labels);
        }

        for (String ut : EXPECTED_UTS) {

            Assert.assertTrue(labels.contains(ut),
                    "Union territory missing from the selector : " + ut
                            + " | Actual : " + labels);
        }

        int expected = EXPECTED_STATES.length + EXPECTED_UTS.length
                + (offersIndia ? 1 : 0);

        Assert.assertEquals(labels.size(), expected,
                "Selector holds entries beyond the 36 states and UTs"
                        + (offersIndia ? " plus India" : "")
                        + " | Actual : " + labels);
    }

    @Test(priority = 3)
    public void verifyStateSearchNarrowsList() {

        openProfile();

        StateProfilePage page = new StateProfilePage(driver);

        page.openStateDropdown();

        int before = page.getStateOptionCount();

        page.searchState("Ker");

        Assert.assertTrue(page.getStateOptionCount() < before,
                "State search did not narrow the list"
                        + " | before : " + before
                        + " | after : " + page.getStateOptionCount());
    }

    @Test(priority = 4)
    public void verifyStateSelectionChangesProfile() {

        openProfile();

        StateProfilePage page = new StateProfilePage(driver);

        Map<String, String> before = page.getSummaryValues();

        page.openStateDropdown();

        page.selectState(SAMPLE_STATE);

        page.waitForSelectedState(SAMPLE_STATE);

        page.waitForProfileToLoad();

        Assert.assertEquals(page.getSelectedState(), SAMPLE_STATE,
                "State selector did not accept the selection");

        Map<String, String> after = page.getSummaryValues();

        System.out.println("Summary before : " + before);
        System.out.println("Summary after  : " + after);

        Assert.assertNotEquals(after, before,
                "Summary figures did not change after switching state,"
                        + " so the profile may not have reloaded");
    }

    // =====================================================
    // Summary cards
    // =====================================================

    @Test(priority = 5)
    public void verifySummaryCardsShowValues() {

        openProfile();

        StateProfilePage page = new StateProfilePage(driver);

        Map<String, String> summary = page.getSummaryValues();

        System.out.println("Summary tiles : " + summary);

        for (String label : SUMMARY_LABELS) {

            Assert.assertTrue(summary.containsKey(label),
                    "Summary tile missing : " + label
                            + " | Actual : " + summary.keySet());

            Assert.assertFalse(
                    summary.get(label) == null
                            || summary.get(label).trim().isEmpty(),
                    "Summary tile has no value : " + label);
        }
    }

    /**
     * The summary tiles and the map both arrive through script templates
     * holding EJS expressions. If one leaks into the rendered page a
     * visitor sees raw markup where a value belongs.
     */
    @Test(priority = 6)
    public void verifyNoUnrenderedTemplatePlaceholders() {

        openProfile();

        StateProfilePage page = new StateProfilePage(driver);

        Assert.assertFalse(page.hasUnrenderedTemplatePlaceholder(),
                "Raw template placeholder text is visible on the page");
    }

    // =====================================================
    // Map
    // =====================================================

    /**
     * The map draws the state that is currently selected rather than the
     * whole country, so it is checked per state.
     */
    @Test(priority = 7)
    public void verifyMapRendersForSelectedState() {

        openProfile();

        StateProfilePage page = new StateProfilePage(driver);

        page.waitForMapToRender();

        Assert.assertTrue(page.isMapDisplayed(),
                "Map container is not displayed");

        Assert.assertTrue(page.isMapSvgRendered(),
                "Map SVG did not render");

        List<String> boundaries = page.getMapBoundaryIds();

        System.out.println("Default state map : " + page.getMapPathCount()
                + " shapes, " + page.getFilledMapPathCount()
                + " filled, boundaries " + boundaries);

        Assert.assertFalse(boundaries.isEmpty(),
                "Map drew no boundary group at all");

        Assert.assertTrue(page.getFilledMapPathCount() > 0,
                "Map drew shapes but none carry a fill, so it would appear"
                        + " blank to a visitor");
    }

    /**
     * Changing state should redraw the map. A map that kept the previous
     * boundary would look right while showing the wrong place.
     */
    @Test(priority = 8)
    public void verifyMapRedrawsWhenStateChanges() {

        openProfile();

        StateProfilePage page = new StateProfilePage(driver);

        page.waitForMapToRender();

        List<String> before = page.getMapBoundaryIds();

        page.openStateDropdown();

        page.selectState(SAMPLE_STATE);

        page.waitForSelectedState(SAMPLE_STATE);

        page.waitForProfileToLoad();

        // The previous state's map still satisfies a wait for shapes to
        // exist, so wait for the boundary itself to change instead.
        boolean redrawn = page.waitForMapBoundariesToChange(before, 45);

        List<String> after = page.getMapBoundaryIds();

        System.out.println("Map after choosing " + SAMPLE_STATE
                + " : " + after);

        Assert.assertFalse(after.isEmpty(),
                "Map drew no boundary for " + SAMPLE_STATE);

        Assert.assertTrue(redrawn,
                "Map did not redraw within 45s of changing state"
                        + " | boundaries stayed at " + before);

        Assert.assertNotEquals(after, before,
                "Map did not redraw after changing state"
                        + " | boundaries stayed at " + before);

        Assert.assertTrue(page.getFilledMapPathCount() > 0,
                "Map for " + SAMPLE_STATE + " has no filled shapes");
    }

    // =====================================================
    // Theme pills
    // =====================================================

    /**
     * This page carries two themes rather than the ten sectors on the
     * Sector Profile.
     */
    @Test(priority = 9)
    public void verifyTwoThemePills() {

        openProfile();

        StateProfilePage page = new StateProfilePage(driver);

        Assert.assertEquals(page.getPillTabCount(), 2,
                "Expected 2 theme pills"
                        + " | Actual : " + page.getPillTabLabels());

        Assert.assertTrue(page.areThemeCardsDisplayed(),
                "Theme cards container is not present");

        for (String key : StateProfilePage.THEME_KEYS) {

            Assert.assertTrue(page.isPillTabPresent(key),
                    "Theme pill missing : " + key);
        }
    }

    // =====================================================
    // All themes in one sweep
    // =====================================================

    /**
     * Walks both themes in a single test, scrolling each into view and
     * collecting what actually rendered.
     *
     * One test rather than one per theme, for the same reason as on the
     * Sector Profile: the page takes a long time to assemble, and a sweep
     * reloads it once and prints a table covering everything, so a gap in
     * one theme is visible beside the other.
     *
     * Cards with no value are reported rather than failed, since some
     * indicators genuinely have no data for smaller territories. Broken
     * images and chart slots that drew nothing are failures, because both
     * mean something was meant to appear and did not.
     */
    @Test(priority = 10)
    public void verifyAllThemesRenderTheirAssets() {

        openProfile();

        StateProfilePage page = new StateProfilePage(driver);

        StringBuilder failures = new StringBuilder();

        StringBuilder report = new StringBuilder();

        report.append("\n=============== THEME ASSET SWEEP ===============")
              .append(String.format("%n %-30s %6s %6s %6s %6s %6s",
                      "THEME", "CARDS", "EMPTY", "CHARTS", "BLANK", "IMGS"));

        int totalEmptyCards = 0;

        for (String key : StateProfilePage.THEME_KEYS) {

            page.clickPillTab(key);

            page.scrollThroughPage();

            page.waitForImagesToSettle();

            Map<String, Object> assets = page.collectThemeAssets();

            int cards = number(assets.get("cardCount"));

            int charts = number(assets.get("chartCount"));

            int images = number(assets.get("imageCount"));

            List<?> emptyCards = list(assets.get("emptyCards"));

            List<?> emptyCharts = list(assets.get("emptyCharts"));

            List<?> brokenImages = list(assets.get("brokenImages"));

            totalEmptyCards += emptyCards.size();

            report.append(String.format("%n %-30s %6d %6d %6d %6d %6d",
                    key, cards, emptyCards.size(), charts,
                    emptyCharts.size(), images));

            if (!page.isThemePanelShowing(key)) {

                failures.append("\n  ").append(key)
                        .append(" panel did not show any content");
            }

            if (cards == 0) {

                failures.append("\n  ").append(key)
                        .append(" rendered no indicator cards");
            }

            if (page.getSubTabCount(key) == 0) {

                failures.append("\n  ").append(key)
                        .append(" has no sub tabs");
            }

            if (!emptyCharts.isEmpty()) {

                failures.append("\n  ").append(key)
                        .append(" has chart slots that drew nothing : ")
                        .append(emptyCharts);
            }

            if (!brokenImages.isEmpty()) {

                failures.append("\n  ").append(key)
                        .append(" has broken images : ")
                        .append(brokenImages);
            }

            report.append("\n      sub tabs : ")
                  .append(page.getSubTabLabels(key));

            if (!emptyCards.isEmpty()) {

                report.append("\n      no value : ").append(emptyCards);
            }
        }

        report.append("\n Indicators with no value across both themes : ")
              .append(totalEmptyCards)
              .append("  (reported, not failed - these are data gaps)")
              .append("\n =================================================");

        System.out.println(report);

        Assert.assertEquals(failures.length(), 0,
                "Theme asset problems :" + failures + report);
    }

    private int number(Object value) {
        return value == null ? 0 : ((Number) value).intValue();
    }

    private List<?> list(Object value) {

        return value instanceof List
                ? (List<?>) value
                : new java.util.ArrayList<Object>();
    }

    // =====================================================
    // Images and chart modal
    // =====================================================

    @Test(priority = 11)
    public void verifyNoBrokenImagesOnProfile() {

        openProfile();

        StateProfilePage page = new StateProfilePage(driver);

        page.scrollThroughPage();

        page.waitForImagesToSettle();

        List<String> broken = page.getBrokenImages();

        Assert.assertTrue(broken.isEmpty(),
                "Broken images on the state profile : " + broken);
    }

    @Test(priority = 12)
    public void verifyChartModalControlsPresent() {

        openProfile();

        StateProfilePage page = new StateProfilePage(driver);

        Assert.assertTrue(page.isChartModalPresent(),
                "Chart modal is not present in the page");

        Assert.assertTrue(page.isChartModalDownloadPresent(),
                "Chart modal has no download control");

        Assert.assertFalse(page.isChartModalVisible(),
                "Chart modal is showing before anything opened it");
    }

    // =====================================================
    // Download and share
    // =====================================================

    @Test(priority = 13)
    public void verifyDownloadAndShareControlsPresent() {

        openProfile();

        StateProfilePage page = new StateProfilePage(driver);

        Assert.assertTrue(page.isDownloadButtonDisplayed(),
                "PDF download button is not displayed");

        Assert.assertTrue(page.isShareButtonDisplayed(),
                "Share button is not displayed");
    }

    @Test(priority = 14)
    public void verifyShareOptionsOpen() {

        openProfile();

        StateProfilePage page = new StateProfilePage(driver);

        page.clickShare();

        Assert.assertTrue(page.getShareOptionCount() > 0,
                "No share options appeared after clicking share");

        String mail = page.getShareMailHref();

        Assert.assertNotNull(mail, "No mail share option found");

        Assert.assertTrue(mail.startsWith("mailto:"),
                "Mail share option is not a mailto link : " + mail);
    }

    /**
     * Downloads the profile for a single state and checks what landed.
     *
     * Only one state is exercised. The download is a server side render
     * of the whole profile and behaves the same way whichever is chosen.
     *
     * The folder is resolved by DownloadUtils, so this no longer skips
     * when download.dir has not been set. Four things are checked, in
     * order of how much they tell you: a file arrived, it finished
     * arriving, it is large enough to be a real profile, and its first
     * bytes are a PDF header rather than an error page saved under a
     * PDF name.
     */
    @Test(priority = 15)
    public void verifyProfileDownloadsForOneState() {

        openProfile();

        StateProfilePage page = new StateProfilePage(driver);

        page.openStateDropdown();

        page.selectState(SAMPLE_STATE);

        page.waitForSelectedState(SAMPLE_STATE);

        page.waitForProfileToLoad();


        // Remove anything an earlier run left behind, so this cannot pass
        // on a file that was already sitting in the folder.
        DownloadUtils.clearPrevious(".pdf", ".crdownload");

        Set<String> before = DownloadUtils.snapshot();

        page.clickDownload();

        File downloaded = DownloadUtils.waitForNewDownload(before, 120);

        Assert.assertNotNull(downloaded,
                "No completed download appeared in "
                        + DownloadUtils.getDownloadPath()
                        + " within 120s of clicking download for "
                        + SAMPLE_STATE);

        System.out.println("Downloaded : " + downloaded.getName()
                + " (" + downloaded.length() + " bytes) for " + SAMPLE_STATE);

        Assert.assertTrue(downloaded.length() > 10240,
                "Downloaded file is too small to be a real profile : "
                        + downloaded.getName()
                        + " (" + downloaded.length() + " bytes)");

        Assert.assertTrue(DownloadUtils.isRealPdf(downloaded),
                "Downloaded file is not a PDF. Its name is "
                        + downloaded.getName()
                        + " but its contents do not start with a PDF header,"
                        + " which usually means an error page was saved.");
    }




    // =====================================================
    // Breadcrumb
    // =====================================================

    @Test(priority = 16)
    public void verifyBreadcrumbReturnsToData() {

        openProfile();

        StateProfilePage page = new StateProfilePage(driver);

        page.clickBreadcrumbData();

        Assert.assertTrue(driver.getCurrentUrl().contains("data-landing"),
                "Breadcrumb did not return to the data landing page"
                        + " | Actual URL : " + driver.getCurrentUrl());
    }
}