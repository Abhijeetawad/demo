package testcases;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import base.BaseTest;
import pom.ResourcesPage;
import utilities.ConfigReader;

/**
 * Tools menu and the NITI for States Resources page at ./resources.
 *
 * No @BeforeMethod, so one failure stays one failure rather than turning
 * the rest of the class into skips.
 */
public class ResourcesTest extends BaseTest {

    private static final String RESOURCES = "resources";

    private String baseUrl() {
        return ConfigReader.getApplicationUrl().replaceAll("/+$", "");
    }

    private void openHome() {
        driver.get(baseUrl() + "/");
    }

    private void openResources() {
        driver.get(baseUrl() + "/" + RESOURCES);
    }

    @DataProvider(name = "tabs")
    public Object[][] tabs() {

        return new Object[][] {
                { ResourcesPage.TAB_USE_CASES,  ResourcesPage.PANE_USE_CASES,  "Use Cases" },
                { ResourcesPage.TAB_NITI_TALKS, ResourcesPage.PANE_NITI_TALKS, "NITI Talks" },
                { ResourcesPage.TAB_NITI_TARA,  ResourcesPage.PANE_NITI_TARA,  "NITI Tara" }
        };
    }

    // =====================================================
    // Tools menu
    // =====================================================

    @Test(priority = 1)
    public void verifyToolsMenuOpens() {

        openHome();

        ResourcesPage page = new ResourcesPage(driver);

        Assert.assertTrue(page.isToolsMenuDisplayed(),
                "Tools menu is not displayed in the navbar");

        page.openToolsMenu();

        Assert.assertTrue(page.isToolsDropdownOpen(),
                "Tools dropdown did not open");
    }

    /**
     * Five entries exist in the markup but News and Updates sits in a
     * list item marked d-none and points at a bare hash, so only four are
     * offered. Both numbers are asserted, so un-hiding it or dropping it
     * shows up as a deliberate change.
     */
    @Test(priority = 2)
    public void verifyFourVisibleToolsEntries() {

        openHome();

        ResourcesPage page = new ResourcesPage(driver);

        page.openToolsMenu();

        Assert.assertEquals(page.getToolsItemCountInDom(), 5,
                "Expected 5 entries in the Tools markup");

        Assert.assertEquals(page.getVisibleToolsLinkCount(), 4,
                "Expected 4 visible Tools entries"
                        + " | Actual : " + page.getVisibleToolsLabels());
    }

    /**
     * Every Tools destination, checked from the href rather than by
     * visiting. Three of the four leave the application, so following
     * them would tie this suite to systems outside the product.
     */
    @Test(priority = 3)
    public void verifyToolsDestinations() {

        openHome();

        ResourcesPage page = new ResourcesPage(driver);

        page.openToolsMenu();

        List<Map<String, Object>> entries = page.getAllToolsEntries();

        System.out.println("Tools entries : " + entries);

        Assert.assertEquals(entries.size(), 5,
                "Expected 5 Tools entries | Actual : " + entries);

        Assert.assertTrue(page.isToolsLinkPresent("./resources"),
                "NITI Resources link is missing");

        Assert.assertTrue(page.isToolsLinkPresent("./sdg"),
                "SDG-5 link is missing");

        Assert.assertTrue(
                page.isToolsLinkPresent(
                        "https://niti.pmgatishakti.gov.in/NitiIndia/login"),
                "Area Development Strategy Tool link is missing");
    }

    /**
     * External Tools links should open in a new tab, or the visitor
     * leaves the application without meaning to. The hidden entry is
     * skipped, since it is not offered.
     */
    @Test(priority = 4)
    public void verifyExternalToolsLinksOpenInNewTab() {

        openHome();

        ResourcesPage page = new ResourcesPage(driver);

        page.openToolsMenu();

        List<String> offenders = new ArrayList<>();

        for (Map<String, Object> entry : page.getAllToolsEntries()) {

            if (Boolean.TRUE.equals(entry.get("hidden"))) {

                continue;
            }

            String href = String.valueOf(entry.get("href"));

            boolean external = href.startsWith("http://")
                    || href.startsWith("https://");

            if (external && !"_blank".equals(entry.get("target"))) {

                offenders.add(entry.get("label") + " -> " + href);
            }
        }

        Assert.assertTrue(offenders.isEmpty(),
                "External Tools links missing target=_blank : " + offenders);
    }

    /**
     * Each Tools destination pinned to its expected value.
     *
     * The Strategy Room currently points at a Firebase host rather than a
     * path on this site, and the markup carries a commented out
     * alternative pointing at /explore-viksit-bharat-strategy-room. That
     * is deliberate for now, so the current address is recorded as
     * expected rather than flagged. If it moves, whether to the internal
     * path or anywhere else, this will say so.
     */
    @DataProvider(name = "toolsDestinations")
    public Object[][] toolsDestinations() {

        return new Object[][] {
                { "Explore Viksit Bharat Strategy Room",
                  "https://niti-aayog-vbsr-dev.web.app/", "_blank" },
                { "NITI Resources",
                  "./resources", "" },
                { "Area Development Strategy Tool",
                  "https://niti.pmgatishakti.gov.in/NitiIndia/login", "_blank" },
                { "SDG-5 (Gender Equality)",
                  "./sdg", "" }
        };
    }

    @Test(priority = 5, dataProvider = "toolsDestinations")
    public void verifyToolsLinkDestination(String label,
                                           String expectedHref,
                                           String expectedTarget) {

        openHome();

        ResourcesPage page = new ResourcesPage(driver);

        page.openToolsMenu();

        String actualHref = null;

        String actualTarget = null;

        for (Map<String, Object> entry : page.getAllToolsEntries()) {

            if (label.equals(String.valueOf(entry.get("label")))) {

                actualHref = String.valueOf(entry.get("href"));

                actualTarget = String.valueOf(entry.get("target"));

                break;
            }
        }

        Assert.assertNotNull(actualHref,
                "Tools entry not found : " + label
                        + " | Actual entries : " + page.getAllToolsEntries());

        Assert.assertEquals(actualHref, expectedHref,
                label + " points somewhere unexpected");

        Assert.assertEquals(actualTarget, expectedTarget,
                label + " has an unexpected target attribute");
    }

    @Test(priority = 6)
    public void verifyNitiResourcesOpensResourcesPage() {

        openHome();

        ResourcesPage page = new ResourcesPage(driver);

        page.openToolsMenu();

        page.clickToolsLink("./resources");

        Assert.assertTrue(driver.getCurrentUrl().contains(RESOURCES),
                "NITI Resources did not open the resources page"
                        + " | Actual URL : " + driver.getCurrentUrl());

        Assert.assertTrue(page.isBannerHeadingDisplayed(),
                "Resources banner heading is not displayed");
    }

    // =====================================================
    // Resources banner
    // =====================================================

    @Test(priority = 7)
    public void verifyBannerAndCounters() {

        openResources();

        ResourcesPage page = new ResourcesPage(driver);

        Assert.assertTrue(page.isBannerHeadingDisplayed(),
                "NITI for States Resources heading is not displayed");

        Assert.assertTrue(page.isBannerDescriptionDisplayed(),
                "Banner description is not displayed");

        Assert.assertTrue(page.waitForBannerCounters(20),
                "Banner counters did not render within 20s");

        Assert.assertTrue(Long.parseLong(page.getUseCaseCount()) > 0,
                "Use Cases counter reads zero");

        Assert.assertTrue(Long.parseLong(page.getNitiTalkCount()) > 0,
                "NITI Talks counter reads zero");

        Assert.assertTrue(Long.parseLong(page.getNitiTaraCount()) > 0,
                "NITI Tara counter reads zero");
    }

    @Test(priority = 8)
    public void verifyBannerCards() {

        openResources();

        ResourcesPage page = new ResourcesPage(driver);

        List<String> titles = page.getBannerCardTitles();

        for (String expected :
                new String[] { "Use Cases", "NITI Talks", "NITI Tara" }) {

            Assert.assertTrue(titles.contains(expected),
                    "Banner card missing : " + expected
                            + " | Actual : " + titles);
        }
    }

    // =====================================================
    // Tabs
    // =====================================================

//    @Test(priority = 9)
//    public void verifyThreeTabsPresent() {
//
//        openResources();
//
//        ResourcesPage page = new ResourcesPage(driver);
//
//        Assert.assertEquals(page.getTabCount(), 3,
//                "Expected 3 resource tabs | Actual : " + page.getTabLabels());
//
//        Assert.assertEquals(page.getActiveTabLabel(), "Use Cases",
//                "Use Cases is not the tab active on arrival");
//    }

    @Test(priority = 10, dataProvider = "tabs")
    public void verifyTabSwitchesPane(String tabId,
                                      String paneId,
                                      String label) {

        openResources();

        ResourcesPage page = new ResourcesPage(driver);

        page.clickTab(tabId);

        page.waitForPane(paneId);

        Assert.assertTrue(page.isTabActive(tabId),
                label + " tab did not become active");

        Assert.assertTrue(page.isPaneVisible(paneId),
                label + " pane is not shown after clicking its tab");

        Assert.assertEquals(page.getActiveTabLabel(), label,
                "A different tab is active after clicking " + label);
    }

    // =====================================================
    // Search, filters and sort
    // =====================================================

    @Test(priority = 11)
    public void verifyFilterControlsDisplayed() {

        openResources();

        ResourcesPage page = new ResourcesPage(driver);

        page.waitForResultsToLoad();

        Assert.assertTrue(page.isSearchDisplayed(),
                "Search box is not displayed");

        Assert.assertFalse(page.getSearchPlaceholder().isEmpty(),
                "Search box has no placeholder text");

        Assert.assertTrue(page.isStateFilterDisplayed(),
                "State filter is not displayed");

        Assert.assertTrue(page.isSectorFilterDisplayed(),
                "Sector filter is not displayed");

        Assert.assertTrue(page.isSortDisplayed(),
                "Sort control is not displayed");
    }

    /**
     * The state filter offers All State plus the 28 states and 8 union
     * territories in one flat list, so 37 entries in total.
     */
    @Test(priority = 12)
    public void verifyStateFilterOptions() {

        openResources();

        ResourcesPage page = new ResourcesPage(driver);

        page.waitForResultsToLoad();

        Assert.assertEquals(page.getStateFilterOptionCount(), 37,
                "Expected All State plus 28 states and 8 UTs");

        Assert.assertEquals(page.getSelectedState(), "All State",
                "State filter does not default to All State");
    }

    @Test(priority = 13)
    public void verifySortOptions() {

        openResources();

        ResourcesPage page = new ResourcesPage(driver);

        page.waitForResultsToLoad();

        Assert.assertEquals(page.getSortOptionCount(), 2,
                "Expected two sort options");

        Assert.assertEquals(page.getSelectedSort(), "A to Z",
                "Sort does not default to A to Z");
    }

    @Test(priority = 14)
    public void verifyStateFilterNarrowsResults() {

        openResources();

        ResourcesPage page = new ResourcesPage(driver);

        page.waitForResultsToLoad();

        int before = page.getResultCount();

        String beforeText = page.getResultCountText();

        page.selectState("Jharkhand");

        page.waitForResultCountToChange(beforeText);

        int after = page.getResultCount();

        Assert.assertTrue(after >= 0,
                "Result count could not be read after filtering");

        Assert.assertTrue(after < before,
                "Filtering by Jharkhand did not narrow the results"
                        + " | before : " + before + " | after : " + after);
    }

    @Test(priority = 15)
    public void verifySortChangesOrder() {

        openResources();

        ResourcesPage page = new ResourcesPage(driver);

        page.waitForResultsToLoad();

        List<String> before = page.getCardTitles();

        Assert.assertFalse(before.isEmpty(),
                "No cards to sort");

        page.selectSort("Recently Added");

        page.waitForResultsToLoad();

        List<String> after = page.getCardTitles();

        Assert.assertNotEquals(after, before,
                "Changing the sort did not reorder the results");
    }

    @Test(priority = 16)
    public void verifySearchNarrowsResults() {

        openResources();

        ResourcesPage page = new ResourcesPage(driver);

        page.waitForResultsToLoad();

        int before = page.getResultCount();

        String beforeText = page.getResultCountText();

        page.submitSearch("education");

        page.waitForResultCountToChange(beforeText);

        Assert.assertTrue(page.getResultCount() < before,
                "Searching did not narrow the results"
                        + " | before : " + before
                        + " | after : " + page.getResultCount());
    }

    // =====================================================
    // Cards
    // =====================================================

    /**
     * The listing is split into sections, each with its own Showing N
     * Results strip, so the cards on screen should match the sum of those
     * strips rather than any one of them.
     */
    @Test(priority = 17)
    public void verifyCardsListedAndOpenInNewTab() {

        openResources();

        ResourcesPage page = new ResourcesPage(driver);

        page.waitForResultsToLoad();

        Assert.assertTrue(page.getCardCount() > 0,
                "No resource cards are listed");

        Assert.assertEquals(page.getCardCount(), page.getTotalResultCount(),
                "Cards on screen do not match the section totals"
                        + " | sections : " + page.getSectionHeadings()
                        + " | counts : " + page.getSectionResultCounts());

        Assert.assertTrue(page.allCardsOpenInNewTab(),
                "Not every resource card is set to open in a new tab");

        for (Map<String, Object> card : page.getCardDetails()) {

            String href = String.valueOf(card.get("href"));

            Assert.assertFalse(href.isEmpty() || href.equals("#"),
                    "Card points nowhere : " + card.get("title"));
        }
    }

    /**
     * Card images across all three tabs, checked the way a browser sees
     * them rather than by opening anything. Only the listing thumbnails
     * are judged here, which are served by this site regardless of where
     * a card eventually leads.
     */
    @Test(priority = 18, dataProvider = "tabs")
    public void verifyCardImagesLoad(String tabId,
                                     String paneId,
                                     String label) {

        openResources();

        ResourcesPage page = new ResourcesPage(driver);

        page.clickTab(tabId);

        page.waitForPane(paneId);

        page.waitForResultsToLoad();

        page.waitForImagesToSettle();

        Assert.assertTrue(page.getCardImageCount() > 0,
                "No card images found in the " + label + " tab");

        List<String> broken = page.getBrokenCardImages();

        Assert.assertTrue(broken.isEmpty(),
                "Broken card images in the " + label + " tab : " + broken);
    }

    /**
     * Opens every card on a tab in its own tab, checks what loaded, then
     * closes it and returns to the listing before moving on.
     *
     * Cards do not all lead to our own pages. NITI Talks links straight
     * to YouTube, and a video platform builds its text through script
     * long after load, so checking for rendered content there reports an
     * empty page on something perfectly healthy. External destinations
     * are therefore checked for arriving at the right address, and no
     * more than that. Their imagery is not ours to judge either.
     *
     * Problems are collected rather than thrown at the first one, so a
     * single run reports everything that is wrong.
     */
    @Test(priority = 19, dataProvider = "tabs")
    public void verifyEveryCardOpens(String tabId,
                                     String paneId,
                                     String label) {

        openResources();

        ResourcesPage page = new ResourcesPage(driver);

        page.rememberApplicationHost();

        page.clickTab(tabId);

        page.waitForPane(paneId);

        page.waitForResultsToLoad();

        int count = page.getCardCount();

        Assert.assertTrue(count > 0,
                "No cards to open in the " + label + " tab");

        List<String> titles = page.getCardTitles();

        StringBuilder problems = new StringBuilder();

        int external = 0;

        int withDocument = 0;

        for (int i = 0; i < count; i++) {

            String name = i < titles.size() ? titles.get(i) : "card " + i;

            String parent = page.openCard(i);

            Map<String, Object> found = page.inspectOpenDetailPage();

            String url = String.valueOf(found.get("url"));

            if (Boolean.TRUE.equals(found.get("external"))) {

                external++;

                // All we can fairly ask of somebody else's page is that
                // the card sent us to a real address.
                if (url.isEmpty()
                        || url.startsWith("about:")
                        || url.startsWith("chrome-error")) {

                    problems.append("\n  ").append(name)
                            .append(" opened a dead external address : ")
                            .append(url);
                }

            } else {

                if (!Boolean.TRUE.equals(found.get("hasContent"))) {

                    problems.append("\n  ").append(name)
                            .append(" opened an empty page : ").append(url);
                }

                Object images = found.get("brokenImages");

                if (images instanceof List && !((List<?>) images).isEmpty()) {

                    problems.append("\n  ").append(name)
                            .append(" has broken images : ").append(images);
                }
            }

            Object document = found.get("document");

            if (document instanceof Map) {

                Map<?, ?> doc = (Map<?, ?>) document;

                Object linkCount = doc.get("linkCount");

                boolean linked = linkCount != null
                        && ((Number) linkCount).intValue() > 0;

                if (Boolean.TRUE.equals(doc.get("embedded")) || linked) {

                    withDocument++;
                }
            }

            page.closeCardAndReturn(parent);

            Assert.assertEquals(page.getWindowCount(), 1,
                    "Tab was not closed after opening " + name);
        }

        System.out.println(label + " : opened " + count + " pages, "
                + external + " left the site, "
                + withDocument + " carried an embedded or linked document");

        Assert.assertEquals(problems.length(), 0,
                "Problems found opening " + label + " pages :" + problems);
    }
}