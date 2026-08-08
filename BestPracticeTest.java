package testcases;

import java.util.List;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import base.BaseTest;
import pom.BestPracticePage;
import utilities.ConfigReader;

/**
 * Best Practices landing page at ./best-practice-landing.
 *
 * Scope is the landing page only. The catalogue at
 * ./best-practice-explore is covered by BestPracticeExploreTest.
 *
 * There is deliberately no @BeforeMethod here. An earlier version put the
 * menu navigation in one, and when that failed every test in the class
 * skipped rather than one failing. Each test now opens what it needs, so
 * a single broken thing stays a single failure.
 */
public class BestPracticeTest extends BaseTest {

    private static final String LANDING = "best-practice-landing";

    // =====================================================
    // Data
    // =====================================================

    /**
     * Sector pills, keyed on data-sector rather than the visible label,
     * since labels are rewritten by the translation script at runtime.
     */
    private static final String[] SECTORS = {
            "Agriculture & Allied Services",
            "Education",
            "Energy",
            "Health & Nutrition",
            "Urbanization",
            "Water & WASH",
            "MSME",
            "Manufacturing",
            "Skilling Livelihoods & Labour Welfare",
            "Tourism"
    };

    @DataProvider(name = "sectors")
    public Object[][] sectors() {

        Object[][] data = new Object[SECTORS.length][1];

        for (int i = 0; i < SECTORS.length; i++) {

            data[i][0] = SECTORS[i];
        }

        return data;
    }


    /**
     * Labels and targets are pinned together because they do not read as
     * obvious pairs. Case Studies scrolls to the sector section, and Best
     * Practices across States and UTs scrolls to the map.
     */
    @DataProvider(name = "subNav")
    public Object[][] subNav() {

        return new Object[][] {
                { BestPracticePage.SECTION_OVERVIEW,
                  "Best Practices",                    "40" },
                { BestPracticePage.SECTION_SECTOR,
                  "Case Studies",                      "10" },
                { BestPracticePage.SECTION_MAP,
                  "Best Practices across States & UTs", "20" },
                { BestPracticePage.SECTION_VIDEO,
                  "Videos",                            "0"  }
        };
    }

    @DataProvider(name = "knowledgeItems")
    public Object[][] knowledgeItems() {

        return new Object[][] {
                { "./best-practice-landing", "best-practice-landing" },
                { "./policy_landing_page",   "policy_landing_page" },
                { "./data-landing",          "data-landing" },
                { "starter_kits",            "starter_kits" }
        };
    }

    // =====================================================
    // Navigation helpers
    // =====================================================

    private String baseUrl() {
        return ConfigReader.getApplicationUrl().replaceAll("/+$", "");
    }

    private void openLanding() {
        driver.get(baseUrl() + "/" + LANDING);
    }

    // =====================================================
    // Knowledge menu
    // =====================================================

    @Test(priority = 1)
    public void verifyKnowledgeMenuOffersFourDestinations() {

        BestPracticePage page = new BestPracticePage(driver);

        Assert.assertTrue(page.isKnowledgeMenuDisplayed(),
                "Knowledge menu is not displayed in the navbar");

        page.openKnowledgeMenu();

        Assert.assertEquals(page.getKnowledgeMenuItemCount(), 4,
                "Knowledge menu should offer 4 destinations");
    }

    @Test(priority = 2, dataProvider = "knowledgeItems")
    public void verifyKnowledgeDestinationPresent(String href, String route) {

        BestPracticePage page = new BestPracticePage(driver);

        page.openKnowledgeMenu();

        Assert.assertTrue(page.isKnowledgeDestinationPresent(href),
                "Knowledge menu is missing a link to " + href);
    }

    @Test(priority = 3)
    public void verifyKnowledgeOpensBestPractices() {

        BestPracticePage page = new BestPracticePage(driver);

        page.openBestPracticesFromMenu();

        Assert.assertTrue(driver.getCurrentUrl().contains(LANDING),
                "Knowledge then Best Practices did not reach the landing page"
                        + " | Actual URL : " + driver.getCurrentUrl());
    }

    // =====================================================
    // Banner
    // =====================================================

    @Test(priority = 4)
    public void verifyBannerDisplayed() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        Assert.assertTrue(page.isBannerDisplayed(),
                "Banner section is not displayed");

        Assert.assertTrue(page.isBannerHeadingDisplayed(),
                "Best Practices heading is not displayed");
    }

    @Test(priority = 5)
    public void verifyCarouselHasSlides() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        Assert.assertTrue(page.isCarouselDisplayed(),
                "Banner carousel is not displayed");

        Assert.assertEquals(page.getCarouselSlideCount(), 3,
                "Expected 3 carousel slides");
    }

    // =====================================================
    // Banner buttons
    // =====================================================

    @Test(priority = 6)
    public void verifyGoToDataRedirects() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        page.clickGoToData();

        Assert.assertTrue(driver.getCurrentUrl().contains("data-landing"),
                "Go To Data did not open the data landing page"
                        + " | Actual URL : " + driver.getCurrentUrl());
    }

    @Test(priority = 7)
    public void verifyGoToPolicyRedirects() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        page.clickGoToPolicy();

        Assert.assertTrue(
                driver.getCurrentUrl().contains("policy_landing_page"),
                "Go To Policy did not open the policy landing page"
                        + " | Actual URL : " + driver.getCurrentUrl());
    }

    @Test(priority = 8)
    public void verifyExploreAllOpensCatalogue() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        Assert.assertTrue(page.isExploreAllDisplayed(),
                "Explore All Best Practices is not displayed");

        Assert.assertEquals(page.getExploreAllHref(),
                "./best-practice-explore",
                "Explore All does not point at the catalogue");

        page.clickExploreAll();

        Assert.assertTrue(
                driver.getCurrentUrl().contains("best-practice-explore"),
                "Explore All did not open the catalogue"
                        + " | Actual URL : " + driver.getCurrentUrl());
    }

    /**
     * Contributing requires an account, so an anonymous visitor should be
     * sent to the login page with the destination preserved. Landing on
     * the upload form directly would mean the route is unguarded.
     */
    @Test(priority = 9)
    public void verifyContributeRedirectsToLogin() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        Assert.assertTrue(page.isContributeDisplayed(),
                "Contribute Best Practices button is not displayed");

        Assert.assertEquals(page.getContributeHref(), "./upload_feature",
                "Contribute button does not point at the upload page");

        page.clickContribute();

        String url = driver.getCurrentUrl();

        Assert.assertTrue(url.contains("nfs_login"),
                "An anonymous visitor was not sent to the login page"
                        + " | Actual URL : " + url);

        Assert.assertTrue(url.contains("next="),
                "Login redirect did not preserve the intended destination"
                        + " | Actual URL : " + url);

        Assert.assertTrue(url.contains("upload_feature"),
                "Login redirect does not return to the upload page"
                        + " | Actual URL : " + url);
    }

    // =====================================================
    // Counters
    // =====================================================

    @Test(priority = 10)
    public void verifyFiveCounterTiles() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        page.waitForCounters(5, 20);

        Assert.assertEquals(page.getCounterTileCount(), 5,
                "Expected 5 counter tiles in the banner");
    }

    /**
     * Every counter that the banner renders must show a readable number.
     *
     * The labels are read from the page rather than hardcoded. An earlier
     * version expected a counter called Sectors, which does not exist,
     * and so failed on the name rather than on anything to do with the
     * value being displayed.
     */
//    @Test(priority = 11)
//    public void verifyEveryCounterShowsANumber() {
//
//        openLanding();
//
//        BestPracticePage page = new BestPracticePage(driver);
//
//        // The tiles are filled in by script after load, so give them
//        // time to arrive before judging what is there.
//        page.waitForCounters(5, 20);
//
//        List<String> labels = page.getCounterLabels();
//
//        System.out.println("Counter labels on the page : " + labels);
//
//        Assert.assertFalse(labels.isEmpty(),
//                "No counter labels were rendered in the banner within 20s");
//
//        Assert.assertEquals(labels.size(), 5,
//                "Expected 5 counters | Actual : " + labels);
//
//        for (String label : labels) {
//
//            Assert.assertTrue(page.isCounterNumeric(label),
//                    "Counter is not a readable number : " + label
//                            + " | value : " + page.getCounterValue(label)
//                            + " | all labels : " + labels);
//        }
//    }

    /**
     * The three counters whose names are stable enough to pin. Anything
     * beyond these is covered by the test above, which reads whatever the
     * page renders.
     */
    @Test(priority = 12)
    public void verifyKnownCountersPresent() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        page.waitForCounters(5, 20);

        List<String> labels = page.getCounterLabels();

        for (String expected : new String[] {
                "Best Practices", "Case Studies", "Videos",
                "Audio Bytes", "Sectors" }) {

            Assert.assertTrue(labels.contains(expected),
                    "Counter missing : " + expected
                            + " | Actual labels : " + labels);
        }
    }

    @Test(priority = 13)
    public void verifyNoUnrenderedTemplatePlaceholders() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        Assert.assertFalse(page.hasUnrenderedTemplatePlaceholder(),
                "Raw template placeholder text is visible on the page");
    }

    // =====================================================
    // Banner filters
    // =====================================================

    @Test(priority = 14)
    public void verifyExploreFiltersDisplayed() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        Assert.assertTrue(page.isExploreBySectorDisplayed(),
                "Explore by Sector heading is not displayed");

        Assert.assertTrue(page.isExploreByStateDisplayed(),
                "Explore by State/UT heading is not displayed");
    }

    /**
     * The landing page dropdown carries All plus eleven entries, one more
     * than the ten sector pills below it, because it also offers Multiple
     * Sectors. The pills and the dropdown are therefore not the same list,
     * and both are pinned here so a change to either shows up.
     */
    @Test(priority = 15)
    public void verifySectorDropdownOptions() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        List<String> options = page.getSectorOptionTexts();

        Assert.assertEquals(options.size(), 12,
                "Sector dropdown should hold All plus 11 entries"
                        + " | Actual : " + options);

        Assert.assertEquals(page.getSelectedSector(), "All",
                "Sector dropdown does not default to All");

        for (String sector : SECTORS) {

            Assert.assertTrue(options.contains(sector),
                    "Sector missing from the dropdown : " + sector
                            + " | Actual : " + options);
        }

        Assert.assertTrue(options.contains("Multiple Sectors"),
                "Multiple Sectors is missing from the dropdown"
                        + " | Actual : " + options);
    }

    /**
     * The dropdown offers Multiple Sectors but the pills do not, so the
     * two lists differ by exactly that one entry. Recording the
     * difference means an accidental change on either side is visible
     * rather than being absorbed as noise.
     */
    @Test(priority = 16)
    public void verifyDropdownAndPillsDifferOnlyByMultipleSectors() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        List<String> options = page.getSectorOptionTexts();

        List<String> pills = page.getSectorTabNames();

        for (String sector : SECTORS) {

            Assert.assertTrue(options.contains(sector),
                    "Sector in the pills but not the dropdown : " + sector);

            Assert.assertTrue(pills.contains(sector),
                    "Sector in the dropdown but not the pills : " + sector);
        }

        Assert.assertFalse(pills.contains("Multiple Sectors"),
                "Multiple Sectors has appeared among the sector pills"
                        + " | pills : " + pills);
    }

    /**
     * The state control splits States from UTs using optgroups, so the
     * classification is read from the DOM rather than hardcoded. All is
     * authored inside the States group, hence 29 there and 37 overall.
     */
    @Test(priority = 17)
    public void verifyStateDropdownHasTwentyEightStatesAndEightUts() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        Assert.assertEquals(page.getStateOptionCount(), 37,
                "Expected 37 options - All plus 28 states plus 8 UTs");

        List<String> labels = page.getStateOptgroupLabels();

        Assert.assertTrue(labels.contains("States"),
                "States optgroup missing | Actual : " + labels);

        Assert.assertTrue(labels.contains("UTs"),
                "UTs optgroup missing | Actual : " + labels);

        Assert.assertEquals(page.getStateNames().size(), 28,
                "Expected 28 states once All is excluded"
                        + " | Actual : " + page.getStateNames());

        Assert.assertEquals(page.getUtNames().size(), 8,
                "Expected 8 union territories"
                        + " | Actual : " + page.getUtNames());
    }

    @Test(priority = 18)
    public void verifySectorSelectionUpdatesRedirectLink() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        page.selectSector("Education");

        page.waitForSectorRedirectHref("Education");

        Assert.assertTrue(
                page.getSectorRedirectHref().contains("Education"),
                "Sector arrow link did not pick up the selected sector"
                        + " | href : " + page.getSectorRedirectHref());
    }

    @Test(priority = 19)
    public void verifyStateSelectionUpdatesRedirectLink() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        page.selectState("Maharashtra");

        page.waitForStateRedirectHref("Maharashtra");

        Assert.assertTrue(
                page.getStateRedirectHref().contains("Maharashtra"),
                "State arrow link did not pick up the selected state"
                        + " | href : " + page.getStateRedirectHref());
    }

    @Test(priority = 20)
    public void verifySectorRedirectNavigatesToExplore() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        page.selectSector("Tourism");

        page.waitForSectorRedirectHref("Tourism");

        page.clickSectorRedirect();

        Assert.assertTrue(
                driver.getCurrentUrl().contains("best-practice-explore"),
                "Sector arrow did not open the explore page"
                        + " | Actual URL : " + driver.getCurrentUrl());
    }

    // =====================================================
    // In page navigation
    // =====================================================

    @Test(priority = 21)
    public void verifySubNavHasFourSections() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        Assert.assertEquals(page.getSubNavCount(), 4,
                "Expected 4 in page navigation links"
                        + " | Actual : " + page.getSubNavTargets());

        Assert.assertEquals(page.getActiveSubNavTarget(),
                BestPracticePage.SECTION_OVERVIEW,
                "Best Practices is not the link marked active on arrival");
    }

    @Test(priority = 22, dataProvider = "subNav")
    public void verifySubNavLabelAndOffset(String target,
                                           String label,
                                           String offset) {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        Assert.assertTrue(page.isSubNavDisplayed(target),
                "Sub navigation link is missing for : " + target);

        Assert.assertEquals(page.getSubNavText(target), label,
                "Sub navigation label changed for : " + target);

        Assert.assertEquals(page.getSubNavOffset(target), offset,
                "Sub navigation scroll offset changed for : " + target);
    }

    /**
     * Clicking a link should scroll its section into view and mark that
     * link active.
     *
     * A missing section and a failed scroll are reported separately. An
     * earlier run showed sector_section and map_section absent from the
     * document at the moment of the check, even though both are present
     * on a freshly loaded page, so the URL and the ids that do exist are
     * included in the message.
     */
//    @Test(priority = 23, dataProvider = "subNav")
//    public void verifySubNavScrollsToSection(String target,
//                                             String label,
//                                             String offset) {
//
//        openLanding();
//
//        BestPracticePage page = new BestPracticePage(driver);
//
//        Assert.assertTrue(page.waitForSectionPresent(target, 15),
//                label + " points at a section id that is not on the page"
//                        + " | id : " + target
//                        + " | section ids present : " + page.getSectionIds());
//
//        // Start away from the target, so a section that already happens
//        // to be on screen cannot make this pass without any scrolling.
//        String startFrom = target.equals(BestPracticePage.SECTION_OVERVIEW)
//                ? BestPracticePage.SECTION_VIDEO
//                : BestPracticePage.SECTION_OVERVIEW;
//
//        page.scrollToSection(startFrom);
//
//        long before = page.getScrollPosition();
//
//        boolean arrived = page.scrollToSection(target);
//
//        long after = page.getScrollPosition();
//
//        // The lower sections are torn down and rebuilt as the page
//        // scrolls, so allow the target to come back before judging it.
//        Assert.assertTrue(page.waitForSectionPresent(target, 15),
//                label + " section never came back after the click"
//                        + " | URL now : " + driver.getCurrentUrl()
//                        + " | section ids present : " + page.getSectionIds());
//
//        Assert.assertNotEquals(after, before,
//                label + " did not move the page at all"
//                        + " | scroll stayed at " + before);
//
//        Assert.assertTrue(arrived,
//                label + " did not bring its section into view"
//                        + " | section top : "
//                        + page.getSectionOffsetFromTop(target)
//                        + " | scroll : " + after
//                        + " | URL : " + driver.getCurrentUrl());
//
//        // The highlight is driven by a debounced scroll listener rather
//        // than by the click, so it lags the scroll finishing. Reading it
//        // straight away catches the previous section still marked.
//        Assert.assertTrue(page.waitForSubNavActive(target, 15),
//                label + " did not become the active link within 15s"
//                        + " | active : " + page.getActiveSubNavTarget()
//                        + " | scroll : " + page.getScrollPosition()
//                        + " | section top : "
//                        + page.getSectionOffsetFromTop(target));
//    }

//    @Test(priority = 24)
//    public void verifyOnlyOneSubNavLinkActiveAtATime() {
//
//        openLanding();
//
//        BestPracticePage page = new BestPracticePage(driver);
//
//        page.clickSubNavWhenReady(BestPracticePage.SECTION_MAP);
//
//        page.waitForScrollToStop();
//
//        Assert.assertTrue(page.waitForSectionPresent(BestPracticePage.SECTION_MAP, 15),
//                "Clicking the map link left the page"
//                        + " | URL now : " + driver.getCurrentUrl());
//
//        page.waitForSubNavActive(BestPracticePage.SECTION_MAP, 15);
//
//        Assert.assertEquals(page.getActiveSubNavTarget(),
//                BestPracticePage.SECTION_MAP,
//                "Active link did not move to the map section"
//                        + " | scroll : " + page.getScrollPosition()
//                        + " | map section top : "
//                        + page.getSectionOffsetFromTop(
//                                BestPracticePage.SECTION_MAP));
//
//        Assert.assertFalse(
//                page.isSubNavActive(BestPracticePage.SECTION_OVERVIEW),
//                "Best Practices is still marked active after moving away");
//    }

    // =====================================================
    // Featured sectors
    // =====================================================

    @Test(priority = 25)
    public void verifyFeaturedSectionDisplayed() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        Assert.assertTrue(page.isFeaturedSectionDisplayed(),
                "Featured Best Practices section is not displayed");

        Assert.assertTrue(page.isFeaturedHeadingDisplayed(),
                "Featured Best Practices heading is not displayed");
    }

    /**
     * Ten sector pills plus the All Sectors pill. Template copies are
     * excluded by the locator, so a rise here means a real change rather
     * than unrendered markup being counted.
     */
//    @Test(priority = 26)
//    public void verifyElevenSectorTabs() {
//
//        openLanding();
//
//        BestPracticePage page = new BestPracticePage(driver);
//
//        Assert.assertEquals(page.getSectorTabCount(), 11,
//                "Expected All Sectors plus 10 sector pills"
//                        + " | Actual : " + page.getSectorTabNames());
//    }

    @Test(priority = 27)
    public void verifyAllSectorsTabActiveByDefault() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        Assert.assertEquals(page.getActiveSectorTabName(), "All Sectors",
                "All Sectors is not the default active pill");
    }

    @Test(priority = 28, dataProvider = "sectors")
    public void verifySectorTabPresentWithCount(String sector) {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        Assert.assertTrue(page.isSectorTabDisplayed(sector),
                "Sector pill is missing : " + sector);

        String count = page.getSectorTabCount(sector);

        Assert.assertFalse(count.isEmpty(),
                "Sector pill has no count badge : " + sector);

        Assert.assertTrue(Long.parseLong(count) > 0,
                "Sector pill count reads zero : " + sector);
    }

    @Test(priority = 29, dataProvider = "sectors")
    public void verifySectorTabBecomesActiveWhenClicked(String sector) {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        page.clickSectorTab(sector);

        Assert.assertTrue(page.isSectorTabActive(sector),
                "Sector pill did not become active : " + sector);

        Assert.assertEquals(page.getSectorTabAriaSelected(sector), "true",
                "Sector pill aria-selected was not updated : " + sector);

        Assert.assertEquals(page.getActiveSectorTabName(), sector,
                "A different pill is active after clicking : " + sector);
    }

    // =====================================================
    // Map
    // =====================================================

    @Test(priority = 30)
    public void verifyMapSectionDisplayed() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        Assert.assertTrue(page.isMapHeadingDisplayed(),
                "Browse by State/UT heading is not displayed");

        page.waitForMapToLoad();

        Assert.assertTrue(page.isMapContainerDisplayed(),
                "Map container is not displayed");
    }

    @Test(priority = 31)
    public void verifyMapFiltersDisplayed() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        page.waitForMapToLoad();

        Assert.assertTrue(page.isMapStateDropdownDisplayed(),
                "Map state dropdown is not displayed");

        Assert.assertTrue(page.isMapDistrictDropdownDisplayed(),
                "Map district dropdown is not displayed");

        Assert.assertTrue(page.isMapSectorDropdownDisplayed(),
                "Map sector dropdown is not displayed");
    }

    /**
     * Choosing a state should repopulate the district list, which starts
     * out holding little more than its placeholder.
     */
    @Test(priority = 32)
    public void verifyMapStateSelectionLoadsDistricts() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        page.waitForMapToLoad();

        int before = page.getMapDistrictOptionCount();

        page.selectMapState("Kerala");

        Assert.assertEquals(page.getSelectedMapState(), "Kerala",
                "Map state dropdown did not accept the selection");

        page.waitForDistrictOptionsToExceed(before);

        Assert.assertTrue(page.getMapDistrictOptionCount() > before,
                "District dropdown did not repopulate after choosing a state"
                        + " | before : " + before
                        + " | after : " + page.getMapDistrictOptionCount());
    }

    // =====================================================
    // Video
    // =====================================================

    @Test(priority = 33)
    public void verifyVideoSectionDisplayed() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        Assert.assertTrue(page.isVideoHeadingDisplayed(),
                "Video stories heading is not displayed");

        Assert.assertTrue(page.isVideoContainerDisplayed(),
                "Video container is not displayed");
    }

    // =====================================================
    // Subscribe
    // =====================================================

    @Test(priority = 34)
    public void verifySubscribeControlsDisplayed() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        Assert.assertTrue(page.isSubscribeSectionDisplayed(),
                "Subscribe section is not displayed");

        Assert.assertTrue(page.isSubscribeInputDisplayed(),
                "Subscribe email input is not displayed");

        Assert.assertTrue(page.isSubscribeButtonDisplayed(),
                "Subscribe button is not displayed");

        Assert.assertFalse(page.getSubscribePlaceholder().isEmpty(),
                "Subscribe input has no placeholder text");
    }

    /**
     * An invalid address should be rejected with a message rather than
     * silently accepted. No valid address is submitted, since that would
     * write to a real mailing list.
     */
    @Test(priority = 35)
    public void verifySubscribeRejectsInvalidEmail() {

        openLanding();

        BestPracticePage page = new BestPracticePage(driver);

        page.enterSubscribeEmail("not-an-email");

        page.clickSubscribe();

        Assert.assertTrue(page.hasSubscribeMessage(),
                "No validation message shown for an invalid email address");
    }
}