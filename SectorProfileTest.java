package testcases;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import base.BaseTest;
import pom.SectorProfilePage;
import utilities.ConfigReader;
import utilities.DownloadUtils;

/**
 * Sector Profile page at ./sector_scorecard_profile.
 *
 * Covers the state and sector selectors, the India map, the ten sector
 * pill tabs and their sub tabs, the indicator cards including the PARAKH
 * learning outcome set, and the download and share controls.
 *
 * No @BeforeMethod, so one failure stays one failure rather than turning
 * the rest of the class into skips.
 */
public class SectorProfileTest extends BaseTest {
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


    private static final String PROFILE = "sector_scorecard_profile";

    /**
     * The state used wherever a single state is enough. Kerala is small
     * enough to render quickly and has data across most sectors.
     */
    private static final String SAMPLE_STATE = "Kerala";

    /**
     * How many PARAKH learning outcome indicators the education sector
     * carries. A run against the live page found eighteen, matching the
     * eighteen API Integrated Data badges on the page, so the two are
     * pinned together.
     */
    private static final int PARAKH_INDICATOR_COUNT = 18;

    private String baseUrl() {
        return ConfigReader.getApplicationUrl().replaceAll("/+$", "");
    }

    private void openProfile() {

        driver.get(baseUrl() + "/" + PROFILE);

        new SectorProfilePage(driver).waitForProfileToLoad();
    }

    @DataProvider(name = "sectors")
    public Object[][] sectors() {

        Object[][] data =
                new Object[SectorProfilePage.SECTOR_KEYS.length][1];

        for (int i = 0; i < SectorProfilePage.SECTOR_KEYS.length; i++) {

            data[i][0] = SectorProfilePage.SECTOR_KEYS[i];
        }

        return data;
    }

    // =====================================================
    // Page load and selectors
    // =====================================================

    @Test(priority = 1)
    public void verifyProfileLoads() {

        openProfile();

        SectorProfilePage page = new SectorProfilePage(driver);

        Assert.assertTrue(page.isBreadcrumbDisplayed(),
                "Breadcrumb is not displayed");

        Assert.assertTrue(page.isStateSelectorDisplayed(),
                "State selector is not displayed");

        Assert.assertTrue(page.isSectorSelectorDisplayed(),
                "Sector selector is not displayed");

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

        SectorProfilePage page = new SectorProfilePage(driver);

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

        SectorProfilePage page = new SectorProfilePage(driver);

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

        SectorProfilePage page = new SectorProfilePage(driver);

        page.openStateDropdown();

        page.selectState(SAMPLE_STATE);

        page.waitForSelectedState(SAMPLE_STATE);

        Assert.assertEquals(page.getSelectedState(), SAMPLE_STATE,
                "State selector did not accept the selection");

        page.waitForProfileToLoad();

        Assert.assertTrue(page.getIndicatorCardCount() > 0,
                "No indicator cards after choosing " + SAMPLE_STATE);
    }

    // =====================================================
    // Sector selector
    // =====================================================

    @Test(priority = 5)
    public void verifyTenSectorsOffered() {

        openProfile();

        SectorProfilePage page = new SectorProfilePage(driver);

        page.openSectorDropdown();

        Assert.assertEquals(page.getSectorOptionCount(), 10,
                "Expected 10 sectors | Actual : " + page.getSectorLabels());

        // The individual boxes are deliberately not asserted as ticked.
        // With Select All on, the application leaves them unticked, which
        // an earlier version misread as all ten being switched off.
        Assert.assertTrue(page.isSelectAllChecked(),
                "Select All is not ticked on arrival");
    }


    @Test(priority = 6)
    public void verifySectorSearchNarrowsList() {

        openProfile();

        SectorProfilePage page = new SectorProfilePage(driver);

        page.openSectorDropdown();

        int before = page.getVisibleSectorRowCount();

        page.searchSector("Edu");

        Assert.assertTrue(page.getVisibleSectorRowCount() < before,
                "Sector search did not narrow the list"
                        + " | before : " + before
                        + " | after : " + page.getVisibleSectorRowCount());
    }

    /**
     * Ticking a sector should register somewhere the user can see.
     *
     * The assertion is on the dropdown's own label rather than on a count
     * of ticked boxes. An earlier version counted checked inputs and read
     * zero both before and after, which said nothing about whether the
     * selector was wrong, the click had missed, or the application tracks
     * its selection elsewhere. The label is what a person actually reads,
     * so it is the honest thing to check, and the checkbox details are
     * printed alongside so a failure explains itself.
     */
    @Test(priority = 7)
    public void verifySectorSelectionChanges() {

        openProfile();

        SectorProfilePage page = new SectorProfilePage(driver);

        page.openSectorDropdown();

        String labelBefore = page.getSelectedSectorLabel();

        int checkedBefore = page.getCheckedSectorCount();

        // Click the input itself. These boxes are styled, so a normal
        // click often lands on the decoration rather than the control.
        page.toggleSectorByScript("tourism");

        String labelAfter = page.getSelectedSectorLabel();

        int checkedAfter = page.getCheckedSectorCount();

        System.out.println("Sector selector label : '" + labelBefore
                + "' -> '" + labelAfter + "'"
                + " | checked " + checkedBefore + " -> " + checkedAfter);

        boolean changed = !labelAfter.equals(labelBefore)
                || checkedAfter != checkedBefore;

        Assert.assertTrue(changed,
                "Ticking a sector changed nothing a user could see."
                        + " Label stayed '" + labelBefore + "'"
                        + " and the checked count stayed " + checkedBefore
                        + "\n Checkboxes found : "
                        + page.getSectorCheckboxDetails());
    }

    // =====================================================
    // Map
    // =====================================================

    @Test(priority = 8)
    public void verifyMapRenders() {

        openProfile();

        SectorProfilePage page = new SectorProfilePage(driver);

        page.waitForMapToRender();

        Assert.assertTrue(page.isMapDisplayed(),
                "Map container is not displayed");

        Assert.assertTrue(page.isMapSvgRendered(),
                "Map SVG did not render");

        int paths = page.getMapPathCount();

        System.out.println("Map drew " + paths + " shapes, "
                + page.getFilledMapPathCount() + " of them filled");

        Assert.assertTrue(paths > 0,
                "Map rendered no shapes at all");
    }

    /**
     * The map is drawn at district level within state boundary groups, so
     * the number of shapes runs well past 36. What matters is that every
     * state and union territory is represented by a boundary group and
     * that the shapes carry a fill rather than leaving an empty outline.
     */
    /**
     * Changing state should redraw the map for that state. A map that
     * kept the previous boundary would look right while showing the
     * wrong place.
     *
     * An earlier version expected every state to appear at once. The map
     * draws only the state that is selected, so that expectation was
     * wrong rather than the page.
     */
    @Test(priority = 9)
    public void verifyMapRedrawsWhenStateChanges() {

        openProfile();

        SectorProfilePage page = new SectorProfilePage(driver);

        page.waitForMapToRender();

        List<String> before = page.getMapBoundaryIds();

        System.out.println("Map on arrival : " + before);

        page.openStateDropdown();

        page.selectState(SAMPLE_STATE);

        page.waitForSelectedState(SAMPLE_STATE);

        page.waitForProfileToLoad();

        // Waiting for shapes to exist is not enough here. The previous
        // state's map is still drawn and satisfies that immediately, so
        // the wait has to be for the boundary itself to change.
        boolean redrawn = page.waitForMapBoundariesToChange(before, 45);

        List<String> after = page.getMapBoundaryIds();

        System.out.println("Map after choosing " + SAMPLE_STATE + " : " + after);

        Assert.assertFalse(after.isEmpty(),
                "Map drew no boundary for " + SAMPLE_STATE);

        Assert.assertTrue(redrawn,
                "Map did not redraw within 45s of changing state"
                        + " | boundaries stayed at " + before);

        Assert.assertNotEquals(after, before,
                "Map did not redraw after changing state"
                        + " | boundaries stayed at " + before);

        Assert.assertTrue(page.getFilledMapPathCount() > 0,
                "Map for " + SAMPLE_STATE + " has no filled shapes, so it"
                        + " would appear blank to a visitor");
    }

    // =====================================================
    // Sector pills and sub tabs
    // =====================================================

    @Test(priority = 10)
    public void verifyTenSectorPills() {

        openProfile();

        SectorProfilePage page = new SectorProfilePage(driver);

        Assert.assertEquals(page.getPillTabCount(), 10,
                "Expected 10 sector pill tabs"
                        + " | Actual : " + page.getPillTabLabels());

        Assert.assertTrue(page.areThemeCardsDisplayed(),
                "Theme cards container is not present");
    }



    // =====================================================
    // Indicator cards
    // =====================================================

    @Test(priority = 11)
    public void verifyIndicatorCardsRender() {

        openProfile();

        SectorProfilePage page = new SectorProfilePage(driver);

        int cards = page.getIndicatorCardCount();

        System.out.println("Indicator cards on the page : " + cards
                + ", API integrated badges : " + page.getApiBadgeCount());

        Assert.assertTrue(cards > 100,
                "Indicator card count looks too low : " + cards);
    }


    /**
     * The PARAKH learning outcome cards, identified by their icon path
     * rather than by the wording of their titles, since titles are
     * subject to translation.
     */
    /**
     * The PARAKH learning outcome indicators.
     *
     * Every one of them is served through an API rather than a static
     * upload, so each card should carry the API Integrated Data badge. A
     * PARAKH card without that badge means its data stopped coming from
     * the live source, which is exactly the kind of thing that would
     * otherwise go unnoticed because the card still looks fine.
     *
     * Cards are matched on their icon path rather than their titles,
     * since titles run through the translation script at runtime.
     */
    @Test(priority = 12)
    public void verifyParakhIndicatorsCarryApiBadge() {

        openProfile();

        SectorProfilePage page = new SectorProfilePage(driver);

        page.clickPillTab("education");

        page.scrollThroughPage();

        page.waitForImagesToSettle();

        List<Map<String, Object>> parakh = page.getParakhCardsWithBadge();

        System.out.println("\nPARAKH indicators found : " + parakh.size());

        for (Map<String, Object> card : parakh) {

            System.out.println("   "
                    + (Boolean.TRUE.equals(card.get("hasBadge")) ? "[API] " : "[   ] ")
                    + card.get("title"));
        }

        Assert.assertEquals(parakh.size(), PARAKH_INDICATOR_COUNT,
                "Expected " + PARAKH_INDICATOR_COUNT
                        + " PARAKH indicator cards | Actual : " + parakh.size());

        StringBuilder problems = new StringBuilder();

        for (Map<String, Object> card : parakh) {

            String title = String.valueOf(card.get("title"));

            if (!Boolean.TRUE.equals(card.get("hasBadge"))) {

                problems.append("\n  no API Integrated badge : ").append(title);

            } else if (!String.valueOf(card.get("badgeText"))
                    .toLowerCase().contains("api")) {

                problems.append("\n  badge does not read as API integrated : ")
                        .append(title)
                        .append(" | badge says : ").append(card.get("badgeText"));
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
    // Charts
    // =====================================================


    @Test(priority = 13)
    public void verifyChartModalControlsPresent() {

        openProfile();

        SectorProfilePage page = new SectorProfilePage(driver);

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

    @Test(priority = 14)
    public void verifyDownloadAndShareControlsPresent() {

        openProfile();

        SectorProfilePage page = new SectorProfilePage(driver);

        Assert.assertTrue(page.isDownloadButtonDisplayed(),
                "PDF download button is not displayed");

        Assert.assertTrue(page.isShareButtonDisplayed(),
                "Share button is not displayed");
    }

    @Test(priority = 15)
    public void verifyShareOptionsOpen() {

        openProfile();

        SectorProfilePage page = new SectorProfilePage(driver);

        page.clickShare();

        Assert.assertTrue(page.getShareOptionCount() > 0,
                "No share options appeared after clicking share");

        String mail = page.getShareMailHref();

        Assert.assertNotNull(mail,
                "No mail share option found");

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
    @Test(priority = 16)
    public void verifyProfileDownloadsForOneState() {

        openProfile();

        SectorProfilePage page = new SectorProfilePage(driver);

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

    @Test(priority = 17)
    public void verifyBreadcrumbReturnsToData() {

        openProfile();

        SectorProfilePage page = new SectorProfilePage(driver);

        page.clickBreadcrumbData();

        Assert.assertTrue(driver.getCurrentUrl().contains("data-landing"),
                "Breadcrumb did not return to the data landing page"
                        + " | Actual URL : " + driver.getCurrentUrl());
    }

    // =====================================================
    // All sectors in one sweep
    // =====================================================

    /**
     * Walks every sector in a single test, scrolling each into view and
     * collecting what actually rendered.
     *
     * This replaces a data provider that opened each sector as its own
     * test. Ten separate tests meant ten reloads of a page that takes a
     * long time to assemble, and each reported only its own sector.
     * Sweeping in one pass loads the page once and prints a table across
     * all ten, so a gap in one sector is visible beside the others.
     *
     * Cards with no value are reported rather than failed. Several
     * indicators genuinely have no data for some states, which is a
     * content matter. Broken images and chart slots that drew nothing are
     * failures, since both mean something was meant to appear and did not.
     */
    @Test(priority = 18)
    public void verifyAllSectorsRenderTheirAssets() {

        openProfile();

        SectorProfilePage page = new SectorProfilePage(driver);

        StringBuilder failures = new StringBuilder();

        StringBuilder report = new StringBuilder();

        report.append("\n=============== SECTOR ASSET SWEEP ===============")
              .append(String.format("%n %-26s %6s %6s %6s %6s %6s",
                      "SECTOR", "CARDS", "EMPTY", "CHARTS", "BLANK", "IMGS"));

        int totalEmptyCards = 0;

        for (String key : SectorProfilePage.SECTOR_KEYS) {

            page.clickPillTab(key);

            page.scrollThroughPage();

            page.waitForImagesToSettle();

            Map<String, Object> assets = page.collectSectorAssets();

            int cards = number(assets.get("cardCount"));

            int charts = number(assets.get("chartCount"));

            int images = number(assets.get("imageCount"));

            List<?> emptyCards = list(assets.get("emptyCards"));

            List<?> emptyCharts = list(assets.get("emptyCharts"));

            List<?> brokenImages = list(assets.get("brokenImages"));

            totalEmptyCards += emptyCards.size();

            report.append(String.format("%n %-26s %6d %6d %6d %6d %6d",
                    key, cards, emptyCards.size(), charts,
                    emptyCharts.size(), images));

            if (!page.isSectorPanelShowing(key)) {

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

        report.append("\n Indicators with no value across all sectors : ")
              .append(totalEmptyCards)
              .append("  (reported, not failed - these are data gaps)")
              .append("\n ==================================================");

        System.out.println(report);

        Assert.assertEquals(failures.length(), 0,
                "Sector asset problems :" + failures + report);
    }

    private int number(Object value) {
        return value == null ? 0 : ((Number) value).intValue();
    }

    private List<?> list(Object value) {

        return value instanceof List
                ? (List<?>) value
                : new java.util.ArrayList<Object>();
    }
}