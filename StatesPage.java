package pom;

import java.util.ArrayList;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import utilities.ActionUtils;
import utilities.ScrollUtils;
import utilities.WaitUtils;

/**
 * Page object for the States module.
 *
 * Covers the States menu in the navbar, its dropdown of 28 states and 8
 * union territories, and the state page each entry leads to at
 * ./my_state#?state=NAME.
 *
 * Three things about this markup shape the locators.
 *
 * The States toggle carries id="navbar_knowledge", the same id used by
 * the Knowledge and Sectors menus. By.id would return whichever comes
 * first in the DOM, so the menu is found by its label instead.
 *
 * The dropdown is rendered twice, so everything is scoped to the copy
 * that is actually visible.
 *
 * The list ends with EJS template rows whose href still holds
 * <%= encodeURIComponent(stateObj.state) %>. Those are excluded, or the
 * counts come out at 38 rather than 36.
 */
public class StatesPage {

    WebDriver driver;

    public StatesPage(WebDriver driver) {
        this.driver = driver;
    }

    /**
     * 28 states plus 8 union territories.
     */
    public static final int EXPECTED_ENTRIES = 36;

    // =====================================================
    // Locators : navbar menu
    // =====================================================

    private By statesMenu =
            By.xpath("//nav//a[normalize-space()='States']");

    /**
     * The dropdown panel, anchored on its own heading so it cannot
     * resolve to the Knowledge or Sectors panel.
     */
    private By statesDropdown =
            By.xpath("//h2[contains(normalize-space(),"
                    + "'Explore by States')]"
                    + "/ancestor::div[contains(@class,'dropdown-container')][1]");

    private By dropdownHeading =
            By.xpath("//h2[contains(normalize-space(),'Explore by States')]");

    /**
     * Real state links only. A template row still holds the raw EJS
     * expression in its href, so anything containing a percent-angle
     * bracket is skipped.
     */
    private By stateLinks =
            By.xpath("//h2[contains(normalize-space(),'Explore by States')]"
                    + "/ancestor::div[contains(@class,'dropdown-container')][1]"
                    + "//a[starts-with(@href,'./my_state#?state=')]"
                    + "[not(contains(@href,'<%'))]");

    private By stateLink(String name) {
        return By.xpath("//h2[contains(normalize-space(),'Explore by States')]"
                + "/ancestor::div[contains(@class,'dropdown-container')][1]"
                + "//a[starts-with(@href,'./my_state#?state=')]"
                + "[not(contains(@href,'<%'))]"
                + "[.//span[normalize-space()=\"" + name + "\"]]");
    }

    /**
     * The dropdown splits its entries into two column blocks. The first
     * holds the states, the second the union territories. There is no
     * label on either, so position is the only thing distinguishing them.
     */
    private By columnWrapper(int index) {
        return By.xpath("(//h2[contains(normalize-space(),'Explore by States')]"
                + "/ancestor::div[contains(@class,'dropdown-container')][1]"
                + "//div[contains(@class,'column-wrapper')])[" + index + "]");
    }

    // =====================================================
    // Locators : my_state page
    // =====================================================

    private By stateNameHeading =
            By.id("stateDropdown");

    private By exploreHeading =
            By.xpath("//h3[normalize-space()="
                    + "'Explore Knowledge Resources for']");

    private By contributeButton =
            By.cssSelector("button.upload-resource-btn");

    private By uploadModal =
            By.id("uploadResourceModal");

    private By counterTiles =
            By.xpath("//div[contains(@class,'counter-number')]"
                    + "[not(ancestor::template)]"
                    + "/div[contains(@class,'flex-column')]");

    private By subNavLinks =
            By.cssSelector("a.sub-header[redirect]");

    private By subNavByTarget(String target) {
        return By.cssSelector("a.sub-header[redirect='" + target + "']");
    }

    private By bestPracticeCount =
            By.id("bp_count");

    private By policyCount =
            By.id("policy_count");

    // =====================================================
    // Helpers
    // =====================================================

    private WebElement visible(By locator) {

        WebElement element =
                WaitUtils.waitForFirstVisible(driver, locator);

        ScrollUtils.scrollToElement(driver, element);

        return element;
    }

    private boolean isDisplayed(By locator) {
        return visible(locator).isDisplayed();
    }

    private boolean isPresent(By locator) {
        return !driver.findElements(locator).isEmpty();
    }

    private void clickThrough(By locator) {

        WebElement element = visible(locator);

        ActionUtils.safeClick(driver,
                WaitUtils.waitForClickable(driver, element));
    }

    private List<WebElement> allVisible(By locator) {

        List<WebElement> result = new ArrayList<>();

        for (WebElement element : driver.findElements(locator)) {

            if (element.isDisplayed()) {

                result.add(element);
            }
        }

        return result;
    }

    private static String normalise(String value) {

        if (value == null) {

            return "";
        }

        return value
                .replace('\u00A0', ' ')
                .replace('\u200B', ' ')
                .replaceAll("\\s+", " ")
                .trim();
    }

    private static String digitsOnly(String value) {
        return normalise(value).replaceAll("[^0-9]", "");
    }

    // =====================================================
    // Navbar menu
    // =====================================================

    public boolean isStatesMenuDisplayed() {
        return isDisplayed(statesMenu);
    }

    /**
     * Opens the States menu and waits for its entries to arrive.
     *
     * The dropdown container appears before it has been filled, so
     * waiting for the container alone leaves the list empty for a moment.
     * Reading during that moment returned nothing for most states and the
     * right answer for a handful, which looked like a locator that worked
     * for five entries and failed for thirty one. Waiting for the entry
     * count to settle removes the race.
     */
    public void openStatesMenu() {

        clickThrough(statesMenu);

        WaitUtils.waitForFirstVisible(driver, statesDropdown);

        waitForStateLinks(EXPECTED_ENTRIES, 30);
    }

    /**
     * Waits for the dropdown to hold at least the number of entries
     * expected, then for that number to stop changing.
     */
    public boolean waitForStateLinks(int expected, int seconds) {

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(seconds))
                    .until(d -> {

                        int first = countStateLinksInDom();

                        if (first < expected) {

                            return false;
                        }

                        try {
                            Thread.sleep(200);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                        }

                        return countStateLinksInDom() == first;
                    });

            return true;

        } catch (org.openqa.selenium.TimeoutException e) {

            return false;
        }
    }

    /**
     * Counts real state links straight from the document.
     *
     * Reading through the DOM rather than through visibility matters
     * here. A Bootstrap dropdown keeps its contents in the page whether
     * it is open or shut, so filtering on visibility reports an empty
     * list the moment the panel closes, which is not the same thing as
     * the links being absent.
     */
    public int countStateLinksInDom() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll("
                        + "  'a[href^=\"./my_state#?state=\"]')]"
                        + ".filter(a => (a.getAttribute('href') || '')"
                        + "    .indexOf('<%') < 0).length;");

        return raw == null ? 0 : ((Number) raw).intValue();
    }

    public boolean isDropdownOpen() {

        List<WebElement> panels = driver.findElements(statesDropdown);

        return !panels.isEmpty() && panels.get(0).isDisplayed();
    }

    public boolean isDropdownHeadingDisplayed() {
        return isDisplayed(dropdownHeading);
    }

    public String getDropdownHeading() {
        return normalise(visible(dropdownHeading).getText());
    }

    // =====================================================
    // Dropdown entries
    // =====================================================

    public int getStateLinkCount() {
        return countStateLinksInDom();
    }

    /**
     * Entry labels read from the document rather than by visibility, so a
     * panel that has closed does not read as an empty menu.
     */
    @SuppressWarnings("unchecked")
    public List<String> getStateLinkNames() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll("
                        + "  'a[href^=\"./my_state#?state=\"]')]"
                        + ".filter(a => (a.getAttribute('href') || '')"
                        + "    .indexOf('<%') < 0)"
                        + ".map(a => (a.textContent || '').trim())"
                        + ".filter(t => t.length > 0);");

        return raw == null ? new ArrayList<String>() : (List<String>) raw;
    }

    /**
     * Names within one of the two column blocks. Index 1 is the states
     * block, index 2 the union territories.
     */
    /**
     * Names within one of the two column blocks, read from the document.
     * Index 1 is the states block, index 2 the union territories.
     *
     * The blocks are found from the dropdown heading rather than from a
     * page wide class, because column-wrapper is used by other menus too.
     */
    @SuppressWarnings("unchecked")
    public List<String> getNamesInColumn(int index) {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const headings = [...document.querySelectorAll('h2')]"
                        + "  .filter(h => (h.textContent || '')"
                        + "      .indexOf('Explore by States') >= 0);"
                        + "if (!headings.length) return [];"
                        + "const panel = headings[0]"
                        + "  .closest('.dropdown-container');"
                        + "if (!panel) return [];"
                        + "const columns = [...panel.querySelectorAll("
                        + "  '.column-wrapper')];"
                        + "const wanted = columns[arguments[0] - 1];"
                        + "if (!wanted) return [];"
                        + "return [...wanted.querySelectorAll("
                        + "  'a[href^=\"./my_state#?state=\"]')]"
                        + ".filter(a => (a.getAttribute('href') || '')"
                        + "    .indexOf('<%') < 0)"
                        + ".map(a => (a.textContent || '').trim())"
                        + ".filter(t => t.length > 0);",
                index);

        return raw == null ? new ArrayList<String>() : (List<String>) raw;
    }

    /**
     * How many column blocks the dropdown actually has, so a split that
     * changed shape reports the real number rather than an empty list.
     */
    public int getColumnCount() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const headings = [...document.querySelectorAll('h2')]"
                        + "  .filter(h => (h.textContent || '')"
                        + "      .indexOf('Explore by States') >= 0);"
                        + "if (!headings.length) return 0;"
                        + "const panel = headings[0]"
                        + "  .closest('.dropdown-container');"
                        + "if (!panel) return 0;"
                        + "return panel.querySelectorAll('.column-wrapper').length;");

        return raw == null ? 0 : ((Number) raw).intValue();
    }

    public List<String> getStateNames() {
        return getNamesInColumn(1);
    }

    public List<String> getUtNames() {
        return getNamesInColumn(2);
    }

    public boolean isStateLinkPresent(String name) {
        return isPresent(stateLink(name));
    }

    /**
     * The href for a named entry, matched on the label the page renders.
     * Read from the document so a closed panel does not look like a
     * missing entry.
     */
    public String getStateHref(String name) {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const wanted = arguments[0];"
                        + "const link = [...document.querySelectorAll("
                        + "  'a[href^=\"./my_state#?state=\"]')]"
                        + ".find(a => (a.textContent || '').trim() === wanted);"
                        + "return link ? link.getAttribute('href') : null;",
                name);

        return raw == null ? null : raw.toString();
    }

    public void clickState(String name) {
        clickThrough(stateLink(name));
    }

    /**
     * Any entry whose href still carries an unrendered template
     * expression. These should never reach the page.
     */
    @SuppressWarnings("unchecked")
    public List<String> getUnrenderedTemplateLinks() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll("
                        + "  'a[href*=\"my_state\"]')]"
                        + ".map(a => a.getAttribute('href') || '')"
                        + ".filter(h => h.indexOf('<%') >= 0);");

        return raw == null ? new ArrayList<String>() : (List<String>) raw;
    }

    /**
     * State names travel in the hash as URL-encoded values, so
     * "Tamil Nadu" appears as "Tamil%20Nadu".
     */
    public String encodeStateName(String name) {
        return name.replace(" ", "%20");
    }

    // =====================================================
    // my_state page
    // =====================================================

    public boolean isStatePageLoaded() {
        return isPresent(stateNameHeading);
    }

    public void waitForStatePage() {
        WaitUtils.waitForFirstVisible(driver, stateNameHeading);
    }

    public String getStatePageName() {
        return normalise(visible(stateNameHeading).getText());
    }

    public boolean isExploreHeadingDisplayed() {
        return isDisplayed(exploreHeading);
    }

    public boolean isContributeButtonDisplayed() {
        return isDisplayed(contributeButton);
    }

    public void clickContribute() {
        clickThrough(contributeButton);
    }

    public boolean isUploadModalPresent() {
        return isPresent(uploadModal);
    }

    public boolean isUploadModalVisible() {

        List<WebElement> modals = driver.findElements(uploadModal);

        return !modals.isEmpty() && modals.get(0).isDisplayed();
    }

    public int getCounterTileCount() {
        return allVisible(counterTiles).size();
    }

    /**
     * The counters are filled in by script after the page reports itself
     * loaded, so they need waiting for rather than reading immediately.
     */
    public boolean waitForCounters(int expected, int seconds) {

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(seconds))
                    .until(d -> getCounterLabels().size() >= expected);

            return true;

        } catch (org.openqa.selenium.TimeoutException e) {

            return false;
        }
    }

    @SuppressWarnings("unchecked")
    public List<String> getCounterLabels() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll("
                        + "  'div.counter-number p')]"
                        + ".map(p => (p.textContent || '').trim())"
                        + ".filter(t => t.length > 0);");

        return raw == null ? new ArrayList<String>() : (List<String>) raw;
    }

    public String getBestPracticeCount() {
        return digitsOnly(visible(bestPracticeCount).getText());
    }

    public String getPolicyCount() {
        return digitsOnly(visible(policyCount).getText());
    }

    // =====================================================
    // my_state sub navigation
    // =====================================================
    //
    // Note the attribute is redirect, not data-redirect as on the Best
    // Practices landing page.

    public int getSubNavCount() {
        return allVisible(subNavLinks).size();
    }

    public List<String> getSubNavTargets() {

        List<String> targets = new ArrayList<>();

        for (WebElement link : allVisible(subNavLinks)) {

            targets.add(link.getDomAttribute("redirect"));
        }

        return targets;
    }

    public boolean isSubNavDisplayed(String target) {
        return isDisplayed(subNavByTarget(target));
    }

    public String getSubNavText(String target) {
        return normalise(visible(subNavByTarget(target)).getText());
    }

    public void clickSubNav(String target) {
        clickThrough(subNavByTarget(target));
    }

    public boolean sectionExists(String sectionId) {

        Object result = ((JavascriptExecutor) driver).executeScript(
                "return document.getElementById(arguments[0]) !== null;",
                sectionId);

        return Boolean.TRUE.equals(result);
    }

    public boolean isSectionInViewport(String sectionId) {

        Object result = ((JavascriptExecutor) driver).executeScript(
                "const el = document.getElementById(arguments[0]);"
                        + "if (!el) return false;"
                        + "const r = el.getBoundingClientRect();"
                        + "return r.top < window.innerHeight && r.bottom > 0;",
                sectionId);

        return Boolean.TRUE.equals(result);
    }

    public long getScrollPosition() {

        Object result = ((JavascriptExecutor) driver).executeScript(
                "return Math.round(window.scrollY);");

        return result == null ? 0 : ((Number) result).longValue();
    }

    public void waitForScrollToStop() {

        new org.openqa.selenium.support.ui.WebDriverWait(
                driver, java.time.Duration.ofSeconds(15))
                .until(d -> {

                    long first = getScrollPosition();

                    try {
                        Thread.sleep(250);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }

                    return getScrollPosition() == first;
                });
    }
}