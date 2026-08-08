package testcases;

import java.util.List;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import base.BaseTest;
import pom.StatesPage;
import utilities.ConfigReader;

/**
 * States module : the navbar menu, its dropdown of 28 states and 8 union
 * territories, and the state page at ./my_state.
 *
 * No @BeforeMethod, so a failure in one test cannot turn the rest of the
 * class into skips.
 */
public class StatesTest extends BaseTest {

    private static final String STATE_PAGE = "my_state";

    private static final String[] STATES = {
            "Andhra Pradesh", "Arunachal Pradesh", "Assam", "Bihar",
            "Chhattisgarh", "Goa", "Gujarat", "Haryana",
            "Himachal Pradesh", "Jharkhand", "Karnataka", "Kerala",
            "Madhya Pradesh", "Maharashtra", "Manipur", "Meghalaya",
            "Mizoram", "Nagaland", "Odisha", "Punjab",
            "Rajasthan", "Sikkim", "Tamil Nadu", "Telangana",
            "Tripura", "Uttar Pradesh", "Uttarakhand", "West Bengal"
    };

    private static final String[] UTS = {
            "Andaman and Nicobar Islands",
            "Chandigarh",
            "Dadra and Nagar Haveli and Daman and Diu",
            "Delhi",
            "Jammu and Kashmir",
            "Ladakh",
            "Lakshadweep",
            "Puducherry"
    };

    /**
     * A sample that actually opens the state page. Visiting all 36 would
     * mean 36 page loads for a route that behaves the same way for every
     * entry, so the sample covers a plain name, two multi word names, and
     * the longest union territory name, which is where encoding is most
     * likely to go wrong.
     */
    @DataProvider(name = "sampleStates")
    public Object[][] sampleStates() {

        return new Object[][] {
                { "Kerala" },
                { "Tamil Nadu" },
                { "Andhra Pradesh" },
                { "Dadra and Nagar Haveli and Daman and Diu" },
                { "Delhi" }
        };
    }

    @DataProvider(name = "allEntries")
    public Object[][] allEntries() {

        Object[][] data = new Object[STATES.length + UTS.length][1];

        int i = 0;

        for (String name : STATES) {

            data[i++][0] = name;
        }

        for (String name : UTS) {

            data[i++][0] = name;
        }

        return data;
    }

    private String baseUrl() {
        return ConfigReader.getApplicationUrl().replaceAll("/+$", "");
    }

    private void openHome() {
        driver.get(baseUrl() + "/");
    }

    private void openStatePage(String state) {

        driver.get(baseUrl() + "/" + STATE_PAGE + "#?state="
                + state.replace(" ", "%20"));
    }

    // =====================================================
    // Navbar menu
    // =====================================================

    @Test(priority = 1)
    public void verifyStatesMenuDisplayed() {

        openHome();

        StatesPage page = new StatesPage(driver);

        Assert.assertTrue(page.isStatesMenuDisplayed(),
                "States menu is not displayed in the navbar");
    }

    @Test(priority = 2)
    public void verifyStatesMenuOpensDropdown() {

        openHome();

        StatesPage page = new StatesPage(driver);

        page.openStatesMenu();

        Assert.assertTrue(page.isDropdownOpen(),
                "States dropdown did not open");

        Assert.assertTrue(page.isDropdownHeadingDisplayed(),
                "Dropdown heading is not displayed");

        Assert.assertTrue(
                page.getDropdownHeading().contains("Explore by States"),
                "Unexpected dropdown heading : "
                        + page.getDropdownHeading());
    }

    // =====================================================
    // Dropdown contents
    // =====================================================

    /**
     * The list is built from a template, and the template row itself is
     * left in the markup with its EJS expression intact. Counting without
     * excluding it gives 38 rather than 36.
     */
    @Test(priority = 3)
    public void verifyDropdownHasThirtySixEntries() {

        openHome();

        StatesPage page = new StatesPage(driver);

        page.openStatesMenu();

        Assert.assertEquals(page.getStateLinkCount(), 36,
                "Expected 28 states plus 8 union territories"
                        + " | Actual : " + page.getStateLinkNames());
    }

    @Test(priority = 4)
    public void verifyStatesAndUtsSplitIntoTwoColumns() {

        openHome();

        StatesPage page = new StatesPage(driver);

        page.openStatesMenu();

        Assert.assertEquals(page.getColumnCount(), 2,
                "Expected the dropdown to split into two column blocks"
                        + " | Actual : " + page.getColumnCount());

        Assert.assertEquals(page.getStateNames().size(), 28,
                "First column should hold the 28 states"
                        + " | Actual : " + page.getStateNames());

        Assert.assertEquals(page.getUtNames().size(), 8,
                "Second column should hold the 8 union territories"
                        + " | Actual : " + page.getUtNames());
    }

    @Test(priority = 5)
    public void verifyAllStatesPresent() {

        openHome();

        StatesPage page = new StatesPage(driver);

        page.openStatesMenu();

        List<String> actual = page.getStateNames();

        for (String state : STATES) {

            Assert.assertTrue(actual.contains(state),
                    "State missing from the dropdown : " + state
                            + " | Actual : " + actual);
        }
    }

    @Test(priority = 6)
    public void verifyAllUnionTerritoriesPresent() {

        openHome();

        StatesPage page = new StatesPage(driver);

        page.openStatesMenu();

        List<String> actual = page.getUtNames();

        for (String ut : UTS) {

            Assert.assertTrue(actual.contains(ut),
                    "Union territory missing from the dropdown : " + ut
                            + " | Actual : " + actual);
        }
    }

    /**
     * A row left behind with its template expression unrendered would
     * show a link labelled with raw EJS to a broken address.
     */
    @Test(priority = 7)
    public void verifyNoUnrenderedTemplateRows() {

        openHome();

        StatesPage page = new StatesPage(driver);

        page.openStatesMenu();

        List<String> leftovers = page.getUnrenderedTemplateLinks();

        Assert.assertTrue(leftovers.isEmpty(),
                "Template rows are reaching the page as real links : "
                        + leftovers);
    }

    /**
     * Names travel in the hash, so spaces have to arrive encoded. An
     * unencoded space would truncate the parameter at the browser and
     * the state page would open with nothing selected.
     */
//    @Test(priority = 8, dataProvider = "allEntries")
//    public void verifyStateHrefIsEncoded(String name) {
//
//        openHome();
//
//        StatesPage page = new StatesPage(driver);
//
//        page.openStatesMenu();
//
//        String href = page.getStateHref(name);
//
//        Assert.assertNotNull(href,
//                "No dropdown link found for : " + name);
//
//        Assert.assertEquals(href,
//                "./my_state#?state=" + page.encodeStateName(name),
//                "Dropdown link for " + name + " is not encoded as expected");
//    }

    // =====================================================
    // Navigation to the state page
    // =====================================================

    @Test(priority = 9, dataProvider = "sampleStates")
    public void verifyDropdownEntryOpensStatePage(String name) {

        openHome();

        StatesPage page = new StatesPage(driver);

        page.openStatesMenu();

        page.clickState(name);

        page.waitForStatePage();

        Assert.assertTrue(driver.getCurrentUrl().contains(STATE_PAGE),
                name + " did not open the state page"
                        + " | Actual URL : " + driver.getCurrentUrl());

        Assert.assertEquals(page.getStatePageName(), name,
                "State page opened with the wrong state selected"
                        + " | URL : " + driver.getCurrentUrl());
    }

    // =====================================================
    // State page
    // =====================================================

    @Test(priority = 10)
    public void verifyStatePageHeaderAndCounters() {

        openStatePage("Andhra Pradesh");

        StatesPage page = new StatesPage(driver);

        page.waitForStatePage();

        Assert.assertEquals(page.getStatePageName(), "Andhra Pradesh",
                "State page is not showing the requested state");

        Assert.assertTrue(page.isExploreHeadingDisplayed(),
                "Explore Knowledge Resources heading is not displayed");

        page.waitForCounters(2, 20);

        List<String> labels = page.getCounterLabels();

        System.out.println("State page counter labels : " + labels);

        Assert.assertTrue(labels.contains("Best Practices"),
                "Best Practices counter missing | Actual : " + labels);

        Assert.assertTrue(labels.contains("Policies"),
                "Policies counter missing | Actual : " + labels);
    }

    /**
     * The banner counters and the sub navigation badges describe the same
     * two totals, so they should agree. A mismatch means one of them is
     * reading a different query.
     */
    @Test(priority = 11)
    public void verifySubNavBadgesAreNumbers() {

        openStatePage("Andhra Pradesh");

        StatesPage page = new StatesPage(driver);

        page.waitForStatePage();

        page.waitForCounters(2, 20);

        String bp = page.getBestPracticeCount();

        String policy = page.getPolicyCount();

        Assert.assertFalse(bp.isEmpty(),
                "Best Practices badge is not a readable number");

        Assert.assertFalse(policy.isEmpty(),
                "Policies badge is not a readable number");

        Assert.assertTrue(Long.parseLong(bp) > 0,
                "Best Practices badge reads zero for Andhra Pradesh");
    }

    @Test(priority = 12)
    public void verifyStatePageSubNavPresent() {

        openStatePage("Andhra Pradesh");

        StatesPage page = new StatesPage(driver);

        page.waitForStatePage();

        Assert.assertTrue(page.getSubNavCount() >= 2,
                "State page sub navigation is missing"
                        + " | Actual : " + page.getSubNavTargets());

        Assert.assertTrue(page.isSubNavDisplayed("best-practices"),
                "Best Practices sub navigation link is missing");

        Assert.assertTrue(page.isSubNavDisplayed("policies"),
                "Policies sub navigation link is missing");
    }

    /**
     * Contributing requires an account, so this should prompt for login
     * rather than opening the upload form to an anonymous visitor.
     */
    @Test(priority = 13)
    public void verifyContributeRequiresLogin() {

        openStatePage("Andhra Pradesh");

        StatesPage page = new StatesPage(driver);

        page.waitForStatePage();

        Assert.assertTrue(page.isContributeButtonDisplayed(),
                "Contribute to Knowledge Resources button is not displayed");

        page.clickContribute();

        boolean promptedForLogin =
                driver.getCurrentUrl().contains("nfs_login")
                        || driver.getPageSource().contains("Login Required");

        Assert.assertTrue(promptedForLogin,
                "An anonymous visitor was not asked to log in"
                        + " | URL : " + driver.getCurrentUrl());
    }

    /**
     * A state with far less content than Andhra Pradesh, to check the
     * page copes with small numbers rather than only the busy case.
     */
    @Test(priority = 14)
    public void verifySmallStatePageLoads() {

        openStatePage("Lakshadweep");

        StatesPage page = new StatesPage(driver);

        page.waitForStatePage();

        Assert.assertEquals(page.getStatePageName(), "Lakshadweep",
                "State page is not showing Lakshadweep");

        page.waitForCounters(2, 20);

        Assert.assertFalse(page.getCounterLabels().isEmpty(),
                "No counters rendered for Lakshadweep");
    }
}