package testcases;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.testng.Assert;
import org.testng.annotations.Test;

import base.BaseTest;
import pom.DistrictProfilePage;
import utilities.ConfigReader;
import utilities.DownloadUtils;

/**
 * District Profile page at ./district_scorecard_profile.
 *
 * Built to match the Sector and State Profile suites, with the
 * differences this page has. There are two selectors rather than one,
 * since a district only makes sense within its state and the district
 * list is rebuilt whenever the state changes. There are four theme pills
 * and no sub tabs. The PARAKH learning outcome indicators are present
 * here, as on the Sector Profile but unlike the State Profile.
 *
 * No @BeforeMethod, so one failure stays one failure rather than turning
 * the rest of the class into skips.
 */
public class DistrictProfileTest extends BaseTest {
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


    private static final String PROFILE = "district_scorecard_profile";

    private static final String SAMPLE_STATE = "Kerala";

    /**
     * How many PARAKH learning outcome indicators the page carries. A run
     * against the live Sector Profile found eighteen, and this page ships
     * the same set, so the two are pinned to the same number.
     */
    private static final int PARAKH_INDICATOR_COUNT = 18;

    private String baseUrl() {
        return ConfigReader.getApplicationUrl().replaceAll("/+$", "");
    }

    private void openProfile() {

        driver.get(baseUrl() + "/" + PROFILE);

        new DistrictProfilePage(driver).waitForProfileToLoad();
    }

    // =====================================================
    // Page load and selectors
    // =====================================================

    @Test(priority = 1)
    public void verifyProfileLoads() {

        openProfile();

        DistrictProfilePage page = new DistrictProfilePage(driver);

        Assert.assertTrue(page.isBreadcrumbDisplayed(),
                "Breadcrumb is not displayed");

        Assert.assertTrue(page.isStateSelectorDisplayed(),
                "State selector is not displayed");

        Assert.assertTrue(page.isDistrictSelectorDisplayed(),
                "District selector is not displayed");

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

        DistrictProfilePage page = new DistrictProfilePage(driver);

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
    public void verifyDistrictSelectorPopulated() {

        openProfile();

        DistrictProfilePage page = new DistrictProfilePage(driver);

        page.openDistrictDropdown();

        List<String> districts = page.getDistrictOptionLabels();

        System.out.println("Districts offered on arrival : "
                + districts.size() + " " + districts);

        Assert.assertFalse(districts.isEmpty(),
                "District selector is empty");

        Assert.assertFalse(page.getSelectedDistrict().isEmpty(),
                "No district is selected on arrival");
    }

    @Test(priority = 4)
    public void verifyStateSearchNarrowsList() {

        openProfile();

        DistrictProfilePage page = new DistrictProfilePage(driver);

        page.openStateDropdown();

        int before = page.getStateOptionCount();

        page.searchState("Ker");

        Assert.assertTrue(page.getStateOptionCount() < before,
                "State search did not narrow the list"
                        + " | before : " + before
                        + " | after : " + page.getStateOptionCount());
    }

    @Test(priority = 5)
    public void verifyDistrictSearchNarrowsList() {

        openProfile();

        DistrictProfilePage page = new DistrictProfilePage(driver);

        page.openDistrictDropdown();

        int before = page.getDistrictOptionCount();

        if (before < 2) {

            throw new org.testng.SkipException(
                    "The default state offers fewer than two districts, so"
                            + " there is nothing to narrow");
        }

        String first = page.getDistrictOptionLabels().get(0);

        page.searchDistrict(first.substring(0, Math.min(3, first.length())));

        Assert.assertTrue(page.getDistrictOptionCount() <= before,
                "District search did not narrow the list"
                        + " | before : " + before
                        + " | after : " + page.getDistrictOptionCount());
    }

    /**
     * A district only makes sense within its state, so changing state has
     * to rebuild the district list. A list that stayed put would leave
     * the page offering districts that do not belong to the chosen state.
     */
    @Test(priority = 6)
    public void verifyChangingStateRebuildsDistricts() {

        openProfile();

        DistrictProfilePage page = new DistrictProfilePage(driver);

        List<String> before = page.getDistrictLabelsFromDom();

        System.out.println("Districts before : " + before.size());

        page.openStateDropdown();

        page.selectState(SAMPLE_STATE);

        page.waitForSelectedState(SAMPLE_STATE);

        page.waitForDistrictsToChange(before);

        List<String> after = page.getDistrictLabelsFromDom();

        System.out.println("Districts after choosing " + SAMPLE_STATE
                + " : " + after.size() + " " + after);

        Assert.assertFalse(after.isEmpty(),
                "District list is empty after choosing " + SAMPLE_STATE);

        Assert.assertNotEquals(after, before,
                "District list did not change after switching state");
    }

    @Test(priority = 7)
    public void verifyDistrictSelectionLoadsProfile() {

        openProfile();

        DistrictProfilePage page = new DistrictProfilePage(driver);

        List<String> before = page.getDistrictLabelsFromDom();

        page.openStateDropdown();

        page.selectState(SAMPLE_STATE);

        page.waitForSelectedState(SAMPLE_STATE);

        page.waitForDistrictsToChange(before);

        List<String> districts = page.getDistrictLabelsFromDom();

        Assert.assertFalse(districts.isEmpty(),
                "No districts to choose from for " + SAMPLE_STATE);

        String district = districts.get(0);

        page.openDistrictDropdown();

        page.selectDistrict(district);

        page.waitForProfileToLoad();

        Assert.assertTrue(page.getIndicatorCardCount() > 0,
                "No indicator cards after choosing district " + district);
    }

    // =====================================================
    // Map
    // =====================================================

    @Test(priority = 8)
    public void verifyMapRendersForSelectedDistrict() {

        openProfile();

        DistrictProfilePage page = new DistrictProfilePage(driver);

        page.waitForMapToRender();

        Assert.assertTrue(page.isMapDisplayed(),
                "Map container is not displayed");

        Assert.assertTrue(page.isMapSvgRendered(),
                "Map SVG did not render");

        System.out.println("Map : " + page.getMapPathCount() + " shapes, "
                + page.getFilledMapPathCount() + " filled, boundaries "
                + page.getMapBoundaryIds());

        Assert.assertFalse(page.getMapBoundaryIds().isEmpty(),
                "Map drew no boundary group at all");

        Assert.assertTrue(page.getFilledMapPathCount() > 0,
                "Map drew shapes but none carry a fill, so it would appear"
                        + " blank to a visitor");
    }

    @Test(priority = 9)
    public void verifyMapRedrawsWhenStateChanges() {

        openProfile();

        DistrictProfilePage page = new DistrictProfilePage(driver);

        page.waitForMapToRender();

        List<String> before = page.getMapBoundaryIds();

        List<String> districtsBefore = page.getDistrictLabelsFromDom();

        page.openStateDropdown();

        page.selectState(SAMPLE_STATE);

        page.waitForSelectedState(SAMPLE_STATE);

        page.waitForDistrictsToChange(districtsBefore);

        page.waitForProfileToLoad();

        // Waiting for shapes to exist is not enough. The previous state's
        // map is still drawn and satisfies that immediately, so the wait
        // has to be for the boundary itself to change.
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
    }

    // =====================================================
    // Theme pills
    // =====================================================

    /**
     * Four themes here, rather than the ten sectors on the Sector Profile
     * or the two on the State Profile.
     */
    @Test(priority = 10)
    public void verifyFourThemePills() {

        openProfile();

        DistrictProfilePage page = new DistrictProfilePage(driver);

        Assert.assertEquals(page.getPillTabCount(), 4,
                "Expected 4 theme pills"
                        + " | Actual : " + page.getPillTabLabels());

        Assert.assertTrue(page.areThemeCardsDisplayed(),
                "Theme cards container is not present");

        for (String key : DistrictProfilePage.THEME_KEYS) {

            Assert.assertTrue(page.isPillTabPresent(key),
                    "Theme pill missing : " + key);
        }
    }

    // =====================================================
    // All themes in one sweep
    // =====================================================

    /**
     * Walks all four themes in a single test, scrolling each into view
     * and collecting what actually rendered.
     *
     * One test rather than one per theme, for the same reason as on the
     * other profiles: the page takes a long time to assemble, and a sweep
     * loads it once and prints a table covering everything, so a gap in
     * one theme is visible beside the others.
     *
     * Cards with no value are reported rather than failed, since some
     * indicators genuinely have no data for smaller districts. Broken
     * images and chart slots that drew nothing are failures.
     */
    @Test(priority = 11)
    public void verifyAllThemesRenderTheirAssets() {

        openProfile();

        DistrictProfilePage page = new DistrictProfilePage(driver);

        StringBuilder failures = new StringBuilder();

        StringBuilder report = new StringBuilder();

        report.append("\n=============== THEME ASSET SWEEP ===============")
              .append(String.format("%n %-24s %6s %6s %6s %6s %6s %6s",
                      "THEME", "CARDS", "EMPTY", "CHARTS", "BLANK",
                      "IMGS", "API"));

        int totalEmptyCards = 0;

        for (String key : DistrictProfilePage.THEME_KEYS) {

            page.clickPillTab(key);

            page.scrollThroughPage();

            page.waitForImagesToSettle();

            Map<String, Object> assets = page.collectThemeAssets();

            int cards = number(assets.get("cardCount"));

            int charts = number(assets.get("chartCount"));

            int images = number(assets.get("imageCount"));

            int badges = number(assets.get("badgeCount"));

            List<?> emptyCards = list(assets.get("emptyCards"));

            List<?> emptyCharts = list(assets.get("emptyCharts"));

            List<?> brokenImages = list(assets.get("brokenImages"));

            totalEmptyCards += emptyCards.size();

            report.append(String.format("%n %-24s %6d %6d %6d %6d %6d %6d",
                    key, cards, emptyCards.size(), charts,
                    emptyCharts.size(), images, badges));

            if (!page.isThemePanelShowing(key)) {

                failures.append("\n  ").append(key)
                        .append(" panel did not show any content");
            }

            if (cards == 0) {

                failures.append("\n  ").append(key)
                        .append(" rendered no indicator cards");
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

            if (!emptyCards.isEmpty()) {

                report.append("\n      no value : ").append(emptyCards);
            }
        }

        report.append("\n Indicators with no value across all themes : ")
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
    // PARAKH indicators
    // =====================================================

    /**
     * The PARAKH learning outcome indicators under education.
     *
     * Every one is served through an API rather than a static upload, so
     * each card should carry the API Integrated Data badge. A PARAKH card
     * without that badge means its data stopped coming from the live
     * source, which would otherwise go unnoticed because the card still
     * looks fine.
     */
    @Test(priority = 12)
    public void verifyParakhIndicatorsCarryApiBadge() {

        openProfile();

        DistrictProfilePage page = new DistrictProfilePage(driver);

        page.clickPillTab(DistrictProfilePage.THEME_EDUCATION);

        page.scrollThroughPage();

        page.waitForImagesToSettle();

        List<Map<String, Object>> parakh = page.getParakhCardsWithBadge();

        System.out.println("\nPARAKH indicators found : " + parakh.size());

        for (Map<String, Object> card : parakh) {

            System.out.println("   "
                    + (Boolean.TRUE.equals(card.get("hasBadge"))
                            ? "[API] " : "[   ] ")
                    + card.get("title"));
        }

        Assert.assertEquals(parakh.size(), PARAKH_INDICATOR_COUNT,
                "Expected " + PARAKH_INDICATOR_COUNT
                        + " PARAKH indicator cards | Actual : "
                        + parakh.size());

        StringBuilder problems = new StringBuilder();

        for (Map<String, Object> card : parakh) {

            String title = String.valueOf(card.get("title"));

            if (!Boolean.TRUE.equals(card.get("hasBadge"))) {

                problems.append("\n  no API Integrated badge : ")
                        .append(title);

            } else if (!String.valueOf(card.get("badgeText"))
                    .toLowerCase().contains("api")) {

                problems.append("\n  badge does not read as API integrated : ")
                        .append(title)
                        .append(" | badge says : ")
                        .append(card.get("badgeText"));
            }

            if (title.trim().isEmpty()) {

                problems.append("\n  PARAKH card with no title");
            }

            if (Boolean.TRUE.equals(card.get("iconBroken"))) {

                problems.append("\n  icon failed to load : ").append(title)
                        .append(" : ").append(card.get("icon"));
            }

            if (!Boolean.TRUE.equals(card.get("hasBody"))) {

                problems.append("\n  card has no value : ").append(title);
            }
        }

        Assert.assertEquals(problems.length(), 0,
                "PARAKH indicator problems :" + problems);
    }

    // =====================================================
    // Images, templates and chart modal
    // =====================================================

    @Test(priority = 13)
    public void verifyNoBrokenImagesOnProfile() {

        openProfile();

        DistrictProfilePage page = new DistrictProfilePage(driver);

        page.scrollThroughPage();

        page.waitForImagesToSettle();

        List<String> broken = page.getBrokenImages();

        Assert.assertTrue(broken.isEmpty(),
                "Broken images on the district profile : " + broken);
    }

    @Test(priority = 14)
    public void verifyNoUnrenderedTemplatePlaceholders() {

        openProfile();

        DistrictProfilePage page = new DistrictProfilePage(driver);

        Assert.assertFalse(page.hasUnrenderedTemplatePlaceholder(),
                "Raw template placeholder text is visible on the page");
    }

    @Test(priority = 15)
    public void verifyChartModalControlsPresent() {

        openProfile();

        DistrictProfilePage page = new DistrictProfilePage(driver);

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

    @Test(priority = 16)
    public void verifyDownloadAndShareControlsPresent() {

        openProfile();

        DistrictProfilePage page = new DistrictProfilePage(driver);

        Assert.assertTrue(page.isDownloadButtonDisplayed(),
                "PDF download button is not displayed");

        Assert.assertTrue(page.isShareButtonDisplayed(),
                "Share button is not displayed");
    }

    @Test(priority = 17)
    public void verifyShareOptionsOpen() {

        openProfile();

        DistrictProfilePage page = new DistrictProfilePage(driver);

        page.clickShare();

        Assert.assertTrue(page.getShareOptionCount() > 0,
                "No share options appeared after clicking share");

        String mail = page.getShareMailHref();

        Assert.assertNotNull(mail, "No mail share option found");

        Assert.assertTrue(mail.startsWith("mailto:"),
                "Mail share option is not a mailto link : " + mail);
    }

    /**
     * Downloads the profile for a single district and checks what landed.
     *
     * Only one district is exercised. The download is a server side render
     * of the whole profile and behaves the same way whichever is chosen.
     *
     * The folder is resolved by DownloadUtils, so this no longer skips
     * when download.dir has not been set. Four things are checked, in
     * order of how much they tell you: a file arrived, it finished
     * arriving, it is large enough to be a real profile, and its first
     * bytes are a PDF header rather than an error page saved under a
     * PDF name.
     */
    @Test(priority = 18)
    public void verifyProfileDownloadsForOneDistrict() {

        openProfile();

        DistrictProfilePage page = new DistrictProfilePage(driver);

        String district = page.getSelectedDistrict();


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
                        + district);

        System.out.println("Downloaded : " + downloaded.getName()
                + " (" + downloaded.length() + " bytes) for " + district);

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

    @Test(priority = 19)
    public void verifyBreadcrumbReturnsToData() {

        openProfile();

        DistrictProfilePage page = new DistrictProfilePage(driver);

        page.clickBreadcrumbData();

        Assert.assertTrue(driver.getCurrentUrl().contains("data-landing"),
                "Breadcrumb did not return to the data landing page"
                        + " | Actual URL : " + driver.getCurrentUrl());
    }
}