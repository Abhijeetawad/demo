package testcases;

import java.util.List;
import java.util.Map;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import base.BaseTest;
import pom.DataLandingPage;
import utilities.ConfigReader;

/**
 * Data landing page at ./data-landing, reached from Data in the
 * Knowledge menu.
 *
 * Coverage is spread evenly across the four sections : the overview
 * banner, Data Profiles, Data Catalogue and Data Explorer.
 *
 * No @BeforeMethod, so one failure stays one failure rather than turning
 * the rest of the class into skips.
 */
public class DataLandingTest extends BaseTest {

    private static final String DATA_LANDING = "data-landing";

    private String baseUrl() {
        return ConfigReader.getApplicationUrl().replaceAll("/+$", "");
    }

    private void openDataLanding() {
        driver.get(baseUrl() + "/" + DATA_LANDING);
    }

    @DataProvider(name = "counters")
    public Object[][] counters() {

        return new Object[][] {
                { "Data Sets" },
                { "Sector Profiles" },
                { "State Profiles" },
                { "District Profiles" },
                { "Block Profiles" }
        };
    }

    @DataProvider(name = "sections")
    public Object[][] sections() {

        return new Object[][] {
                { DataLandingPage.SECTION_OVERVIEW,  "Overview" },
                { DataLandingPage.SECTION_PROFILES,  "Data Profiles" },
                { DataLandingPage.SECTION_CATALOGUE, "Data Catalogue" },
                { DataLandingPage.SECTION_EXPLORER,  "Data Explorer" }
        };
    }

    /**
     * Profile cards and where each leads. Block Profile leaves the site
     * for the Aspirational Blocks portal, so it is marked accordingly.
     */
    @DataProvider(name = "profileCards")
    public Object[][] profileCards() {

        return new Object[][] {
                { "./sector_scorecard_profile",   "Sector Profile",   false },
                { "./state_scorecard_profile",    "State Profile",    false },
                { "./district_scorecard_profile", "District Profile", false },
                { "https://abp.championsofchange.gov.in/block_profile",
                  "Block Profile", true }
        };
    }

    // =====================================================
    // Banner
    // =====================================================

    @Test(priority = 1)
    public void verifyBannerDisplayed() {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        Assert.assertTrue(page.isBannerDisplayed(),
                "Overview banner is not displayed");

        Assert.assertTrue(page.isBannerHeadingDisplayed(),
                "Data heading is not displayed");

        Assert.assertTrue(page.isExploreCatalogueButtonDisplayed(),
                "Explore Data catalogue button is not displayed");
    }

    @Test(priority = 2)
    public void verifyCarouselHasSlides() {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        Assert.assertTrue(page.isCarouselDisplayed(),
                "Banner carousel is not displayed");

        Assert.assertEquals(page.getCarouselSlideCount(), 3,
                "Expected 3 banner carousel slides");
    }

    @Test(priority = 3)
    public void verifyGoToPolicyRedirects() {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        page.clickGoToPolicy();

        Assert.assertTrue(
                driver.getCurrentUrl().contains("policy_landing_page"),
                "Go to Policy did not open the policy landing page"
                        + " | Actual URL : " + driver.getCurrentUrl());
    }

    @Test(priority = 4)
    public void verifyGoToBestPracticesRedirects() {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        page.clickGoToBestPractices();

        Assert.assertTrue(
                driver.getCurrentUrl().contains("best-practice-landing"),
                "Go to Best Practices did not open the landing page"
                        + " | Actual URL : " + driver.getCurrentUrl());
    }

    @Test(priority = 5)
    public void verifyExploreCatalogueOpensCatalogue() {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        page.clickExploreCatalogue();

        Assert.assertTrue(driver.getCurrentUrl().contains("data-catalogue"),
                "Explore Data catalogue did not open the catalogue"
                        + " | Actual URL : " + driver.getCurrentUrl());
    }

    // =====================================================
    // Counters
    // =====================================================

    @Test(priority = 6)
    public void verifyFiveCounterTiles() {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        Assert.assertTrue(page.waitForCounters(5, 20),
                "Banner counters did not render within 20s"
                        + " | Actual : " + page.getCounterLabels());

        Assert.assertEquals(page.getCounterTileCount(), 5,
                "Expected 5 counter tiles"
                        + " | Actual : " + page.getCounterLabels());
    }

    @Test(priority = 7, dataProvider = "counters")
    public void verifyCounterShowsANumber(String label) {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        page.waitForCounters(5, 20);

        Assert.assertTrue(page.isCounterDisplayed(label),
                "Counter is missing : " + label
                        + " | Actual : " + page.getCounterLabels());

        Assert.assertTrue(page.isCounterNumeric(label),
                "Counter is not a readable number : " + label
                        + " | value : " + page.getCounterValue(label));
    }

    /**
     * The counters arrive through a script template holding expressions
     * such as <%= data.datasets %>. If one leaks into the rendered page a
     * visitor sees raw markup where a number belongs.
     */
    @Test(priority = 8)
    public void verifyNoUnrenderedTemplatePlaceholders() {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        page.waitForCounters(5, 20);

        Assert.assertFalse(page.hasUnrenderedTemplatePlaceholder(),
                "Raw template placeholder text is visible on the page");
    }

    // =====================================================
    // Banner cards
    // =====================================================

    @Test(priority = 9)
    public void verifyThreeBannerCards() {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        Assert.assertTrue(page.isExploreCardDisplayed(),
                "EXPLORE card is not displayed");

        Assert.assertTrue(page.isBrowseCardDisplayed(),
                "BROWSE card is not displayed");

        Assert.assertTrue(page.isTryCardDisplayed(),
                "TRY card is not displayed");

        Assert.assertTrue(
                page.getExploreCardText().contains("Data Profiles"),
                "EXPLORE card does not name Data Profiles"
                        + " | Actual : " + page.getExploreCardText());

        Assert.assertTrue(
                page.getBrowseCardText().contains("Data Catalogue"),
                "BROWSE card does not name Data Catalogue"
                        + " | Actual : " + page.getBrowseCardText());

        Assert.assertTrue(
                page.getTryCardText().contains("Data Explorer"),
                "TRY card does not name Data Explorer"
                        + " | Actual : " + page.getTryCardText());
    }

    // =====================================================
    // In page navigation
    // =====================================================

    @Test(priority = 10)
    public void verifySubNavHasFourSections() {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        Assert.assertEquals(page.getSubNavCount(), 4,
                "Expected 4 in page navigation links"
                        + " | Actual : " + page.getSubNavTargets());

        Assert.assertEquals(page.getActiveSubNavTarget(),
                DataLandingPage.SECTION_OVERVIEW,
                "Overview is not the link marked active on arrival");
    }

    @Test(priority = 11, dataProvider = "sections")
    public void verifySubNavLabel(String sectionId, String label) {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        Assert.assertTrue(page.isSubNavDisplayed(sectionId),
                "Sub navigation link missing for : " + sectionId);

        Assert.assertEquals(page.getSubNavText(sectionId), label,
                "Sub navigation label changed for : " + sectionId);

        Assert.assertTrue(page.sectionExists(sectionId),
                label + " points at a section that is not on the page");
    }

    /**
     * Clicking a link should scroll its section into view. The assertion
     * is that the page moved and the section is on screen, not that it
     * landed a fixed distance from the top, because a section near the
     * foot of the page cannot reach the top once scrolling runs out.
     */
    @Test(priority = 12, dataProvider = "sections")
    public void verifySubNavScrollsToSection(String sectionId, String label) {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        // Start away from the target, so a section that is already on
        // screen cannot pass without any scrolling.
        String startFrom =
                sectionId.equals(DataLandingPage.SECTION_OVERVIEW)
                        ? DataLandingPage.SECTION_EXPLORER
                        : DataLandingPage.SECTION_OVERVIEW;

        page.scrollToSection(startFrom);

        long before = page.getScrollPosition();

        boolean arrived = page.scrollToSection(sectionId);

        long after = page.getScrollPosition();

        Assert.assertNotEquals(after, before,
                label + " did not move the page at all"
                        + " | scroll stayed at " + before);

        Assert.assertTrue(arrived,
                label + " did not bring its section into view"
                        + " | section top : "
                        + page.getSectionOffsetFromTop(sectionId)
                        + " | scroll : " + after);
    }

    // =====================================================
    // Data profiles
    // =====================================================

    @Test(priority = 13)
    public void verifyProfilesSectionDisplayed() {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        Assert.assertTrue(page.isProfilesHeadingDisplayed(),
                "Data Profiles heading is not displayed");

        Assert.assertEquals(page.getProfileCardCount(), 4,
                "Expected 4 profile cards"
                        + " | Actual : " + page.getProfileCards());
    }

    @Test(priority = 14, dataProvider = "profileCards")
    public void verifyProfileCardDestination(String href,
                                             String label,
                                             boolean external) {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        Assert.assertTrue(page.isProfileCardPresent(href),
                label + " card is missing"
                        + " | Actual : " + page.getProfileCards());

        boolean found = false;

        for (Map<String, Object> card : page.getProfileCards()) {

            if (href.equals(String.valueOf(card.get("href")))) {

                found = true;

                Assert.assertTrue(
                        String.valueOf(card.get("label")).contains(label)
                                || label.contains(
                                        String.valueOf(card.get("label"))),
                        "Profile card label changed | expected around "
                                + label + " | actual " + card.get("label"));
            }
        }

        Assert.assertTrue(found,
                "No profile card points at " + href);
    }

    /**
     * Only the internal profile cards are followed. Block Profile leaves
     * for the Aspirational Blocks portal, and visiting it would tie this
     * suite to a system outside the product.
     */
    @Test(priority = 15)
    public void verifyInternalProfileCardsNavigate() {

        String[][] internal = {
                { "./sector_scorecard_profile",   "sector_scorecard_profile" },
                { "./state_scorecard_profile",    "state_scorecard_profile" },
                { "./district_scorecard_profile", "district_scorecard_profile" }
        };

        for (String[] card : internal) {

            openDataLanding();

            DataLandingPage page = new DataLandingPage(driver);

            page.clickProfileCard(card[0]);

            Assert.assertTrue(driver.getCurrentUrl().contains(card[1]),
                    "Profile card did not open " + card[1]
                            + " | Actual URL : " + driver.getCurrentUrl());
        }
    }

    // =====================================================
    // Data catalogue carousel
    // =====================================================

    @Test(priority = 16)
    public void verifyCatalogueSectionDisplayed() {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        page.scrollToSection(DataLandingPage.SECTION_CATALOGUE);

        Assert.assertTrue(page.isCatalogueHeadingDisplayed(),
                "Data Catalogue heading is not displayed");

        Assert.assertTrue(page.getCatalogueSlideCount() > 0,
                "Catalogue carousel has no slides");
    }

    /**
     * The carousel duplicates slides so its track can loop, and those
     * clones carry a slick-cloned class. Counting without excluding them
     * reports several times the number of real entries, so both figures
     * are recorded here.
     */
    @Test(priority = 17)
    public void verifyCatalogueSlideCountExcludesClones() {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        page.scrollToSection(DataLandingPage.SECTION_CATALOGUE);

        int real = page.getCatalogueSlideCount();

        int cloned = page.getCatalogueClonedSlideCount();

        System.out.println("Catalogue carousel : " + real
                + " real slides, " + cloned + " clones");

        Assert.assertTrue(real > 0,
                "No real catalogue slides found");

        Assert.assertEquals(page.getCatalogueLinkCount(), real,
                "Every catalogue slide should carry a link"
                        + " | slides : " + real
                        + " | links : " + page.getCatalogueLinkCount());
    }

    @Test(priority = 18)
    public void verifyCatalogueArrowsMoveCarousel() {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        page.scrollToSection(DataLandingPage.SECTION_CATALOGUE);

        if (!page.hasCatalogueArrows()) {

            throw new org.testng.SkipException(
                    "Catalogue carousel has no arrow controls to test");
        }

        String before = page.getCurrentSlideKey();

        page.clickCatalogueNext();

        page.waitForScrollToStop();

        String after = page.getCurrentSlideKey();

        Assert.assertNotEquals(after, before,
                "Next arrow did not move the catalogue carousel"
                        + " | slide stayed at " + before);
    }

    @Test(priority = 19)
    public void verifyCatalogueLinksArePopulated() {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        page.scrollToSection(DataLandingPage.SECTION_CATALOGUE);

        List<Map<String, Object>> links = page.getCatalogueSlideLinks();

        Assert.assertFalse(links.isEmpty(),
                "No catalogue slide links found");

        for (Map<String, Object> link : links) {

            String href = String.valueOf(link.get("href"));

            Assert.assertFalse(href.isEmpty() || href.equals("#"),
                    "Catalogue slide points nowhere : " + link.get("text"));

            Assert.assertFalse(href.contains("<%"),
                    "Catalogue slide carries an unrendered template link : "
                            + href);
        }
    }

    // =====================================================
    // Data explorer
    // =====================================================

    @Test(priority = 20)
    public void verifyExplorerSectionDisplayed() {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        page.scrollToSection(DataLandingPage.SECTION_EXPLORER);

        Assert.assertTrue(page.isExplorerHeadingDisplayed(),
                "Data Explorer heading is not displayed");

        Assert.assertTrue(page.isSelectDatasetDisplayed(),
                "Select a Dataset button is not displayed");

        Assert.assertTrue(
                page.getSelectDatasetHref().contains("data-catalogue"),
                "Select a Dataset does not point at the catalogue"
                        + " | href : " + page.getSelectDatasetHref());
    }

    @Test(priority = 21)
    public void verifySelectDatasetOpensCatalogue() {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        page.scrollToSection(DataLandingPage.SECTION_EXPLORER);

        page.clickSelectDataset();

        Assert.assertTrue(driver.getCurrentUrl().contains("data-catalogue"),
                "Select a Dataset did not open the catalogue"
                        + " | Actual URL : " + driver.getCurrentUrl());
    }

    // =====================================================
    // Images and subscribe
    // =====================================================

    @Test(priority = 22)
    public void verifyNoBrokenImagesOnPage() {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        // Walk the page so lazily loaded imagery is requested before the
        // check runs.
        page.scrollToSection(DataLandingPage.SECTION_PROFILES);
        page.scrollToSection(DataLandingPage.SECTION_CATALOGUE);
        page.scrollToSection(DataLandingPage.SECTION_EXPLORER);

        page.waitForImagesToSettle();

        List<String> broken = page.getBrokenImages();

        Assert.assertTrue(broken.isEmpty(),
                "Broken images on the data landing page : " + broken);
    }

    @Test(priority = 23)
    public void verifySubscribeRejectsInvalidEmail() {

        openDataLanding();

        DataLandingPage page = new DataLandingPage(driver);

        Assert.assertTrue(page.isSubscribeInputDisplayed(),
                "Subscribe email input is not displayed");

        Assert.assertTrue(page.isSubscribeButtonDisplayed(),
                "Subscribe button is not displayed");

        page.enterSubscribeEmail("not-an-email");

        page.clickSubscribe();

        Assert.assertTrue(page.hasSubscribeMessage(),
                "No validation message shown for an invalid email address");
    }
}