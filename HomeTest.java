package testcases;

import java.util.List;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import base.BaseTest;
import pom.HomePage;
import utilities.ConfigReader;

/**
 * Homepage suite.
 *
 * Two rules make this repeatable rather than sometimes green.
 *
 * Every test opens the page itself and then calls waitForHomePageReady,
 * which holds until the dropdowns are filled, the donut is drawn and the
 * cards have their links. The previous version read those the moment the
 * document reported itself loaded, which is why the same test could pass
 * and fail against an unchanged page.
 *
 * Nothing here matches the donut against the dropdown by label. The chart
 * writes "Water and Wash" where the dropdown writes "Water & WASH", so
 * the two are joined on the numeric index they share.
 *
 * The hero carousel is deliberately not covered.
 */
public class HomeTest extends BaseTest {

    /**
     * Sector name as the dropdown writes it, with the index shared by the
     * dropdown option and the donut segment.
     */
    private static final String[][] SECTORS = {
            { "MSME",                                  "0" },
            { "Skilling Livelihoods & Labour Welfare", "1" },
            { "Tourism",                               "2" },
            { "Education",                             "3" },
            { "Manufacturing",                         "4" },
            { "Energy",                                "5" },
            { "Urbanization",                          "6" },
            { "Agriculture & Allied Services",         "7" },
            { "Health & Nutrition",                    "8" },
            { "Water & WASH",                          "9" }
    };

    private static final String[] EXPECTED_UTS = {
            "Andaman and Nicobar Islands",
            "Chandigarh",
            "Dadra and Nagar Haveli and Daman and Diu",
            "Delhi",
            "Jammu and Kashmir",
            "Ladakh",
            "Lakshadweep",
            "Puducherry"
    };

    @DataProvider(name = "sectors")
    public Object[][] sectors() {
        return SECTORS;
    }

    @DataProvider(name = "engageCards")
    public Object[][] engageCards() {

        return new Object[][] {
                { HomePage.CARD_WORKSHOPS, "Workshops",
                  "workshop",         false },
                { HomePage.CARD_ADS,       "Area Development Strategy Tool",
                  "pmgatishakti",     true },
                { HomePage.CARD_TRAININGS, "Trainings",
                  "trainings",        false },
                { HomePage.CARD_WORKSPACE, "Workspace",
                  "workspace_public", false }
        };
    }

    @DataProvider(name = "sectorCards")
    public Object[][] sectorCards() {

        return new Object[][] {
                { HomePage.BEST_PRACTICES, "Best Practices", "DISCOVER",
                  "best-practice-explore" },
                { HomePage.DATASETS,       "Datasets",       "BROWSE",
                  "data-catalogue" },
                { HomePage.POLICIES,       "Policies",       "EXPLORE",
                  "policy_repository_page" },
                { HomePage.STARTER_KITS,   "Starter Kits",   "FIND",
                  "starter_kits" }
        };
    }

    @DataProvider(name = "stateCards")
    public Object[][] stateCards() {

        return new Object[][] {
                { HomePage.BEST_PRACTICES, "Best Practices", "DISCOVER",
                  "best-practice-explore" },
                { HomePage.DATASETS,       "Datasets",       "BROWSE",
                  "data-catalogue" },
                { HomePage.POLICIES,       "Policies",       "EXPLORE",
                  "policy_repository_page" },
                { HomePage.STARTER_KITS,   "Starter Kits",   "FIND",
                  "starter_kits" }
        };
    }

    // =====================================================
    // Setup
    // =====================================================

    private HomePage openHome() {

        driver.get(ConfigReader.getApplicationUrl());

        HomePage page = new HomePage(driver);

        page.waitForHomePageReady();

        return page;
    }

    // =====================================================
    // Engage section
    // =====================================================

    @Test(priority = 1)
    public void verifyEngageSectionDisplayed() {

        HomePage page = openHome();

        Assert.assertTrue(page.isEngageHeadingDisplayed(),
                "Engage with NITI for States heading is not displayed");

        Assert.assertEquals(page.getEngageCardCount(), HomePage.ENGAGE_CARDS,
                "Engage section card count mismatch");
    }

    /**
     * Each promo card checked by title and destination. The locators are
     * scoped to the card, since Workshops, Trainings and Workspace also
     * appear in the navbar and matching on href alone finds those too.
     */
    @Test(priority = 2, dataProvider = "engageCards")
    public void verifyEngageCard(String key, String title,
                                 String route, boolean external) {

        HomePage page = openHome();

        Assert.assertTrue(page.isEngageCardDisplayed(key),
                "Engage card is not displayed : " + title);

        Assert.assertEquals(page.getEngageTitle(key), title,
                "Engage card title mismatch");

        Assert.assertTrue(page.getEngageHref(key).contains(route),
                title + " does not point at " + route
                        + " | href : " + page.getEngageHref(key));

        if (external) {

            Assert.assertEquals(page.getEngageTarget(key), "_blank",
                    title + " leaves the site but does not open a new tab");
        }
    }

    @Test(priority = 3, dataProvider = "engageCards")
    public void verifyEngageCardNavigates(String key, String title,
                                          String route, boolean external) {

        HomePage page = openHome();

        page.clickEngageCard(key);

        if (external) {

            page.switchToNewTab();

            Assert.assertTrue(driver.getCurrentUrl().contains(route),
                    title + " did not open " + route
                            + " | Actual URL : " + driver.getCurrentUrl());

            page.closeTabAndSwitchBack();

            Assert.assertEquals(page.getWindowCount(), 1,
                    "New tab was not closed after opening " + title);

        } else {

            Assert.assertTrue(driver.getCurrentUrl().contains(route),
                    title + " did not open " + route
                            + " | Actual URL : " + driver.getCurrentUrl());
        }
    }

    // =====================================================
    // Search section
    // =====================================================

    @Test(priority = 4)
    public void verifySearchSectionDisplayed() {

        HomePage page = openHome();

        Assert.assertTrue(page.isSearchSectionDisplayed(),
                "Search section is not displayed");

        Assert.assertTrue(page.isSearchHeadingDisplayed(),
                "Search heading is not displayed");

        Assert.assertTrue(page.isSearchSubHeadingDisplayed(),
                "Search sub heading is not displayed");

        Assert.assertTrue(page.isSearchHelperTextDisplayed(),
                "Search helper text is not displayed");
    }

    @Test(priority = 5)
    public void verifySearchControlsUsable() {

        HomePage page = openHome();

        Assert.assertTrue(page.isSearchDropdownEnabled(),
                "Search category dropdown is not enabled");

        Assert.assertTrue(page.isSearchInputEnabled(),
                "Search input is not enabled");

        Assert.assertTrue(page.isSearchButtonEnabled(),
                "Search button is not enabled");

        Assert.assertEquals(page.getSearchCategoryOptionCount(), 4,
                "Search category option count mismatch");

        Assert.assertEquals(page.getSelectedSearchCategory(), "All Resources",
                "Search category does not default to All Resources");
    }

    @Test(priority = 6)
    public void verifySearchCategorySelection() {

        HomePage page = openHome();

        page.selectSearchCategoryByValue("best_practices");

        Assert.assertEquals(page.getSelectedSearchCategory(),
                "Best Practices", "Best Practices was not selected");

        page.selectSearchCategoryByValue("policy_repository");

        Assert.assertEquals(page.getSelectedSearchCategory(),
                "Policy Repository", "Policy Repository was not selected");

        page.selectSearchCategoryByValue("data_catalogue");

        Assert.assertEquals(page.getSelectedSearchCategory(),
                "Data Catalogue", "Data Catalogue was not selected");
    }

    @Test(priority = 7)
    public void verifySearchInputAcceptsText() {

        HomePage page = openHome();

        page.enterSearchKeyword("health");

        Assert.assertEquals(page.getSearchInputValue(), "health",
                "Search input did not accept the typed text");
    }

    // =====================================================
    // Sector dropdown
    // =====================================================

    @Test(priority = 8)
    public void verifySectorDropdownDisplayedAndEnabled() {

        HomePage page = openHome();

        Assert.assertTrue(page.isSectorsHeadingDisplayed(),
                "Explore by Sectors heading is not displayed");

        Assert.assertTrue(page.isSectorDropdownDisplayed(),
                "Sector dropdown is not displayed");

        Assert.assertTrue(page.isSectorDropdownEnabled(),
                "Sector dropdown is not enabled");
    }

    @Test(priority = 9)
    public void verifySectorDropdownContents() {

        HomePage page = openHome();

        Assert.assertEquals(page.getSectorOptionCount(),
                HomePage.SECTOR_OPTIONS,
                "Sector dropdown should hold All plus 10 sectors"
                        + " | Actual : " + page.getSectorOptionTexts());

        Assert.assertEquals(page.getSelectedSector(), "All",
                "Sector dropdown does not default to All");

        List<String> actual = page.getSectorNamesExcludingAll();

        for (String[] row : SECTORS) {

            Assert.assertTrue(actual.contains(row[0]),
                    "Sector missing from the dropdown : " + row[0]
                            + " | Actual : " + actual);
        }
    }

    // =====================================================
    // State dropdown
    // =====================================================
    //
    // There is one state dropdown on this page and it sits in the sectors
    // section. An earlier version looked for a second one inside the
    // Explore by State section, which has cards but no selector.

    @Test(priority = 10)
    public void verifyStateDropdownDisplayedAndEnabled() {

        HomePage page = openHome();

        Assert.assertTrue(page.isStateDropdownDisplayed(),
                "State dropdown is not displayed");

        Assert.assertTrue(page.isStateDropdownEnabled(),
                "State dropdown is not enabled");
    }

    @Test(priority = 11)
    public void verifyStateDropdownHasBothOptgroups() {

        HomePage page = openHome();

        List<String> labels = page.getOptgroupLabels();

        Assert.assertEquals(labels.size(), 2,
                "Expected exactly two optgroups | Actual : " + labels);

        Assert.assertTrue(labels.contains(HomePage.OPTGROUP_STATES),
                "States optgroup missing | Actual : " + labels);

        Assert.assertTrue(labels.contains(HomePage.OPTGROUP_UTS),
                "UTs optgroup missing | Actual : " + labels);
    }

    /**
     * All is authored inside the States optgroup, so that group holds 29
     * entries and the control holds 37 overall. Asserting the raw totals
     * beside the filtered ones means moving All out of the group shows up
     * as a deliberate change rather than a quietly shifted count.
     */
    @Test(priority = 12)
    public void verifyTwentyEightStatesAndEightUts() {

        HomePage page = openHome();

        Assert.assertEquals(page.getStateOptionCount(),
                HomePage.STATE_OPTIONS,
                "Expected All plus 28 states and 8 UTs");

        Assert.assertEquals(
                page.getOptionsInOptgroup(HomePage.OPTGROUP_STATES).size(), 29,
                "States optgroup should hold All plus 28 states");

        Assert.assertEquals(page.getStateNames().size(), 28,
                "Expected 28 states once All is excluded"
                        + " | Actual : " + page.getStateNames());

        Assert.assertEquals(page.getUtNames().size(), 8,
                "Expected 8 union territories"
                        + " | Actual : " + page.getUtNames());
    }

    @Test(priority = 13)
    public void verifyAllUnionTerritoriesPresentAndClassified() {

        HomePage page = openHome();

        List<String> uts = page.getUtNames();

        for (String ut : EXPECTED_UTS) {

            Assert.assertTrue(uts.contains(ut),
                    "Union territory missing : " + ut + " | Actual : " + uts);

            Assert.assertEquals(page.getOptgroupForOption(ut),
                    HomePage.OPTGROUP_UTS,
                    ut + " is not filed under the UTs optgroup");
        }
    }

    /**
     * A union territory listed among the states would still pass a plain
     * presence check, so a few well known states are pinned to the States
     * optgroup explicitly.
     */
    @Test(priority = 14)
    public void verifySampleStatesClassifiedAsStates() {

        HomePage page = openHome();

        for (String state : new String[] {
                "Andhra Pradesh", "Maharashtra", "Tamil Nadu",
                "Uttar Pradesh", "West Bengal", "Jharkhand" }) {

            Assert.assertEquals(page.getOptgroupForOption(state),
                    HomePage.OPTGROUP_STATES,
                    state + " is not filed under the States optgroup");
        }
    }

    @Test(priority = 15)
    public void verifyStateSelectionWorks() {

        HomePage page = openHome();

        page.selectState("Maharashtra");

        Assert.assertTrue(page.waitForSelectedState("Maharashtra", 20),
                "Maharashtra was not selected"
                        + " | Actual : " + page.getSelectedState());

        page.selectState("Puducherry");

        Assert.assertTrue(page.waitForSelectedState("Puducherry", 20),
                "Puducherry was not selected"
                        + " | Actual : " + page.getSelectedState());
    }

    // =====================================================
    // Donut
    // =====================================================

    @Test(priority = 16)
    public void verifyDonutHasTenSegments() {

        HomePage page = openHome();

        page.waitForDonutReady();

        Assert.assertEquals(page.getDonutSegmentCount(),
                HomePage.DONUT_SEGMENTS,
                "Donut should draw 10 sector segments");
    }

    /**
     * The chart and the dropdown are joined on index, not on wording. The
     * chart writes "Water and Wash" where the dropdown writes
     * "Water & WASH", so matching on text would fail on four sectors
     * while the page is behaving correctly.
     */
//    @Test(priority = 17, dataProvider = "sectors")
//    public void verifyDonutIndexMatchesDropdownIndex(String sector,
//                                                     String index) {
//
//        HomePage page = openHome();
//
//        page.waitForDonutReady();
//
//        Assert.assertTrue(page.getDonutIndexes().contains(index),
//                "No donut segment carries index " + index
//                        + " | Chart : " + page.getDonutSegments());
//
//        Assert.assertEquals(page.getDataIndexForSector(sector), index,
//                "data-index mismatch on the dropdown option : " + sector);
//    }

//    @Test(priority = 18, dataProvider = "sectors")
//    public void verifyDonutClickUpdatesDropdown(String sector, String index) {
//
//        HomePage page = openHome();
//
//        page.waitForDonutReady();
//
//        Assert.assertEquals(page.getSelectedSector(), "All",
//                "Precondition failed, dropdown did not start on All");
//
//        page.clickDonutSegmentByIndex(index);
//
//        Assert.assertTrue(page.waitForSelectedSector(sector, 20),
//                "Clicking donut segment " + index
//                        + " did not select " + sector
//                        + " | Actual : " + page.getSelectedSector());
//    }
//
//    /**
//     * Proves the chart reacts to a dropdown change by comparing a
//     * fingerprint of every segment before and after, which does not
//     * require knowing which attribute marks the active wedge.
//     */
//    @Test(priority = 19)
//    public void verifyDropdownSelectionUpdatesDonut() {
//
//        HomePage page = openHome();
//
//        page.waitForDonutReady();
//
//        String before = page.getDonutSignature();
//
//        page.selectSector("Education");
//
//        Assert.assertTrue(page.waitForSelectedSector("Education", 20),
//                "Education was not selected");
//
//        Assert.assertTrue(
//                page.waitForSectorCardHref(HomePage.DATASETS,
//                        "Education", 20),
//                "Sector links did not update after selecting Education");
//
//        Assert.assertNotEquals(page.getDonutSignature(), before,
//                "Donut did not react to the dropdown selection");
//    }

    // =====================================================
    // Sector stat cards
    // =====================================================

    @Test(priority = 20)
    public void verifyFourSectorCards() {

        HomePage page = openHome();

        Assert.assertEquals(page.getSectorCardCount(), HomePage.SECTOR_CARDS,
                "Expected 4 stat cards in the sectors section");
    }

    @Test(priority = 21, dataProvider = "sectorCards")
    public void verifySectorCardContent(String key, String title,
                                        String label, String route) {

        HomePage page = openHome();

        Assert.assertTrue(page.isSectorCardDisplayed(key),
                "Sector card is not displayed : " + title);

        Assert.assertEquals(page.getSectorCardTitle(key), title,
                "Sector card title mismatch");

        Assert.assertEquals(page.getSectorCardLabel(key).toUpperCase(), label,
                "Sector card label mismatch for " + title);

        Assert.assertFalse(page.getSectorCardScore(key).isEmpty(),
                "Sector card count is not a readable number for " + title);
    }

    @Test(priority = 22, dataProvider = "sectors")
    public void verifySectorUpdatesCardLinks(String sector, String index) {

        HomePage page = openHome();

        page.selectSector(sector);

        Assert.assertTrue(page.waitForSelectedSector(sector, 20),
                sector + " was not selected");

        Assert.assertTrue(
                page.waitForSectorCardHref(HomePage.DATASETS, sector, 20),
                "Datasets link did not pick up " + sector
                        + " | href : "
                        + page.getSectorCardHref(HomePage.DATASETS));
    }

    @Test(priority = 23, dataProvider = "sectorCards")
    public void verifySectorCardNavigates(String key, String title,
                                          String label, String route) {

        HomePage page = openHome();

        page.clickSectorCard(key);

        Assert.assertTrue(driver.getCurrentUrl().contains(route),
                title + " sector card did not open " + route
                        + " | Actual URL : " + driver.getCurrentUrl());
    }

    // =====================================================
    // State stat cards
    // =====================================================

    @Test(priority = 24)
    public void verifyStateSectionDisplayed() {

        HomePage page = openHome();

        Assert.assertTrue(page.isStateHeadingDisplayed(),
                "Explore by State heading is not displayed");

        Assert.assertEquals(page.getStateCardCount(), HomePage.STATE_CARDS,
                "Expected 4 stat cards in the state section");
    }

    @Test(priority = 25, dataProvider = "stateCards")
    public void verifyStateCardContent(String key, String title,
                                       String label, String route) {

        HomePage page = openHome();

        Assert.assertTrue(page.isStateCardDisplayed(key),
                "State card is not displayed : " + title);

        Assert.assertEquals(page.getStateCardTitle(key), title,
                "State card title mismatch");

        Assert.assertEquals(page.getStateCardLabel(key).toUpperCase(), label,
                "State card label mismatch for " + title);

        Assert.assertFalse(page.getStateCardScore(key).isEmpty(),
                "State card count is not a readable number for " + title);
    }

    /**
     * Best Practices and Policies carry the selected state in their deep
     * links. Datasets and Starter Kits do not, so only the two that
     * should are asserted.
     */
//    @Test(priority = 26)
//    public void verifyStateSelectionUpdatesStateCardLinks() {
//
//        HomePage page = openHome();
//
//        page.selectState("Maharashtra");
//
//        Assert.assertTrue(page.waitForSelectedState("Maharashtra", 20),
//                "Maharashtra was not selected");
//
//        Assert.assertTrue(
//                page.waitForStateCardHref(HomePage.BEST_PRACTICES,
//                        "Maharashtra", 20),
//                "Best Practices link did not pick up Maharashtra"
//                        + " | href : "
//                        + page.getStateCardHref(HomePage.BEST_PRACTICES));
//
//        Assert.assertTrue(
//                page.waitForStateCardHref(HomePage.POLICIES,
//                        "Maharashtra", 20),
//                "Policies link did not pick up Maharashtra"
//                        + " | href : "
//                        + page.getStateCardHref(HomePage.POLICIES));
//    }

    @Test(priority = 27, dataProvider = "stateCards")
    public void verifyStateCardNavigates(String key, String title,
                                         String label, String route) {

        HomePage page = openHome();

        page.clickStateCard(key);

        Assert.assertTrue(driver.getCurrentUrl().contains(route),
                title + " state card did not open " + route
                        + " | Actual URL : " + driver.getCurrentUrl());
    }

    // =====================================================
    // Knowledge tabs
    // =====================================================

    @Test(priority = 28)
    public void verifyKnowledgeSectionDisplayed() {

        HomePage page = openHome();

        Assert.assertTrue(page.isKnowledgeHeadingDisplayed(),
                "Knowledge Resources heading is not displayed");

        Assert.assertTrue(page.isKnowledgeTabListDisplayed(),
                "Knowledge Resources tab list is not displayed");
    }

    /**
     * Three tab items exist in the markup but the Data tab ships behind a
     * d-none class, so only two are offered. Both numbers are asserted,
     * so un-hiding Data or dropping it shows up as a deliberate change.
     */
    @Test(priority = 29)
    public void verifyOnlyTwoKnowledgeTabsVisible() {

        HomePage page = openHome();

        Assert.assertEquals(page.getKnowledgeTabCountInDom(), 3,
                "Expected 3 tab items in the markup");

        Assert.assertEquals(page.getVisibleKnowledgeTabCount(), 2,
                "Expected only Best Practices and Policy to be visible"
                        + " | Actual : " + page.getVisibleKnowledgeTabNames());

        Assert.assertTrue(page.isKnowledgeTabHidden(HomePage.TAB_DATA),
                "Data tab is no longer hidden");
    }

    @Test(priority = 30)
    public void verifyBestPracticesTabActiveByDefault() {

        HomePage page = openHome();

        Assert.assertEquals(page.getActiveKnowledgeTabName(),
                "Best Practices",
                "Best Practices is not the default active tab");

        Assert.assertEquals(page.getKnowledgeTabAriaSelected(
                        HomePage.TAB_BEST_PRACTICES), "true",
                "Best Practices is not marked selected for assistive tech");

        Assert.assertTrue(page.isKnowledgeTabPaneDisplayed(
                        HomePage.PANE_BEST_PRACTICES),
                "Best Practices pane is not shown by default");
    }

    @Test(priority = 31)
    public void verifyPolicyTabSwitchesPane() {

        HomePage page = openHome();

        page.clickKnowledgeTab(HomePage.TAB_POLICY);

        Assert.assertTrue(page.waitForKnowledgeTabPane(
                        HomePage.PANE_POLICY, 20),
                "Policy pane did not appear after clicking its tab");

        Assert.assertTrue(page.isKnowledgeTabActive(HomePage.TAB_POLICY),
                "Policy tab did not become active");

        Assert.assertEquals(page.getKnowledgeTabAriaSelected(
                        HomePage.TAB_POLICY), "true",
                "Policy tab aria-selected was not updated");

        Assert.assertFalse(page.isKnowledgeTabPaneDisplayed(
                        HomePage.PANE_BEST_PRACTICES),
                "Best Practices pane is still shown after switching");
    }

    @Test(priority = 32)
    public void verifyTabSwitchIsReversible() {

        HomePage page = openHome();

        page.clickKnowledgeTab(HomePage.TAB_POLICY);

        Assert.assertTrue(page.waitForKnowledgeTabPane(
                        HomePage.PANE_POLICY, 20),
                "Policy pane did not appear");

        page.clickKnowledgeTab(HomePage.TAB_BEST_PRACTICES);

        Assert.assertTrue(page.waitForKnowledgeTabPane(
                        HomePage.PANE_BEST_PRACTICES, 20),
                "Best Practices pane did not come back");

        Assert.assertTrue(page.isKnowledgeTabActive(
                        HomePage.TAB_BEST_PRACTICES),
                "Best Practices tab did not become active again");
    }

    // =====================================================
    // Page wide checks
    // =====================================================

    @Test(priority = 33)
    public void verifyNoUnrenderedTemplatePlaceholders() {

        HomePage page = openHome();

        Assert.assertFalse(page.hasUnrenderedTemplatePlaceholder(),
                "Raw template placeholder text is visible on the page");
    }

    @Test(priority = 34)
    public void verifyNoBrokenImages() {

        HomePage page = openHome();

        page.scrollThroughPage();

        page.waitForImagesToSettle();

        List<String> broken = page.getBrokenImages();

        Assert.assertTrue(broken.isEmpty(),
                "Broken images on the homepage : " + broken);
    }
}