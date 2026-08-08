package pom;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import utilities.ActionUtils;
import utilities.ScrollUtils;
import utilities.WaitUtils;

/**
 * Page object for the NITI for States homepage.
 *
 * Every locator here was checked against the rendered page rather than
 * inferred from the source, because the source misleads in two ways.
 *
 * The page carries EJS blocks inside script type="text/html" elements
 * holding a second copy of the sectors markup, including another sector
 * dropdown, another state dropdown and another sunburst link. A browser
 * never turns script contents into elements, so only one of each reaches
 * the DOM. An earlier version read those copies as a desktop and mobile
 * pair and scoped its locators to tell them apart, which sent several
 * tests hunting for a state dropdown inside the Explore by State section.
 * There is no dropdown there. Both selectors live in
 * section#sector-section and there is exactly one of each.
 *
 * Several links appear more than once. Workshops, Trainings and Workspace
 * are also in the navbar and the Area Development Strategy link appears
 * four times, so the promo card locators are scoped to .comp-card rather
 * than matching on href alone.
 *
 * The donut, the dropdown options and the card counts are all filled in
 * after the document reports itself loaded. waitForHomePageReady covers
 * that, and every test calls it before reading anything.
 */
public class HomePage {

    WebDriver driver;

    private String parentWindow;

    public HomePage(WebDriver driver) {
        this.driver = driver;
    }

    // =====================================================
    // Quantities confirmed against the rendered page
    // =====================================================

    public static final int SECTOR_OPTIONS = 11;
    public static final int STATE_OPTIONS  = 37;
    public static final int DONUT_SEGMENTS = 10;
    public static final int ENGAGE_CARDS   = 4;
    public static final int SECTOR_CARDS   = 4;
    public static final int STATE_CARDS    = 4;

    // =====================================================
    // Stat card keys
    // =====================================================

    public static final String BEST_PRACTICES = "bp";
    public static final String DATASETS       = "ds";
    public static final String POLICIES       = "pl";
    public static final String STARTER_KITS   = "sk";

    // =====================================================
    // Engage card keys
    // =====================================================

    public static final String CARD_WORKSHOPS = "workshops";
    public static final String CARD_ADS       = "ads";
    public static final String CARD_TRAININGS = "trainings";
    public static final String CARD_WORKSPACE = "workspace";

    // =====================================================
    // Knowledge tab keys
    // =====================================================

    public static final String TAB_BEST_PRACTICES = "best-practices-tab";
    public static final String TAB_POLICY         = "policies-tab";
    public static final String TAB_DATA           = "data-tab";

    public static final String PANE_BEST_PRACTICES = "best-practices-tab-pane";
    public static final String PANE_POLICY         = "policies-tab-pane";

    public static final String OPTGROUP_STATES = "States";
    public static final String OPTGROUP_UTS    = "UTs";

    // =====================================================
    // Locators : Engage section
    // =====================================================

    private By engageHeading =
            By.xpath("//h3[normalize-space()='Engage with NITI for States']");

    private By engageCards =
            By.cssSelector(".comp-list .comp-card");

    private By engageCard(String key) {
        return By.cssSelector(".comp-card." + key);
    }

    /**
     * Scoped to the promo card, because these routes are also in the
     * navbar and matching on href alone finds more than one element.
     */
    private By engageLink(String key) {
        return By.cssSelector(".comp-card." + key + " a[href]");
    }

    private By engageTitle(String key) {
        return By.cssSelector(".comp-card." + key + " h4 span");
    }

    // =====================================================
    // Locators : Search section
    // =====================================================

    private By searchSection =
            By.cssSelector(".search-section");

    private By searchHeading =
            By.xpath("//h3[normalize-space()='Search for Knowledge Resources']");

    private By searchSubHeading =
            By.xpath("//h5[normalize-space()='from the entire platform']");

    private By searchCategoryDropdown =
            By.id("home_global_search_page");

    private By searchInput =
            By.id("home_global_search_input");

    private By searchButton =
            By.cssSelector("button.home_global_search");

    private By searchHelperText =
            By.xpath("//p[contains(normalize-space(),"
                    + "'Search for Best Practices')]");

    // =====================================================
    // Locators : Explore by Sectors
    // =====================================================

    private By sectorsHeading =
            By.xpath("//section[@id='sector-section']"
                    + "//h2[normalize-space()='Explore by Sectors']");

    private By sectorDropdown =
            By.cssSelector("select.sectorDropDown");

    private By stateDropdown =
            By.cssSelector("select.stateDropdown");

    private By sectorCardLinks =
            By.cssSelector("a[id^='sunburst_'][id$='_link']");

    private By sectorCardLink(String key) {
        return By.id("sunburst_" + key + "_link");
    }

    private By sectorCardCount(String key) {
        return By.id("sunburst_" + key + "_count");
    }

    private By sectorCardContainer(String key) {
        return By.xpath("//a[@id='sunburst_" + key + "_link']"
                + "/ancestor::div[contains(@class,'theme-card')][1]");
    }

    private By sectorCardTitle(String key) {
        return By.xpath("//a[@id='sunburst_" + key + "_link']"
                + "/ancestor::div[contains(@class,'theme-card')][1]//h4");
    }

    private By sectorCardLabel(String key) {
        return By.xpath("//a[@id='sunburst_" + key + "_link']"
                + "/ancestor::div[contains(@class,'theme-card')][1]//h6");
    }

    // =====================================================
    // Locators : donut
    // =====================================================

    private By donutSegmentByName(String sector) {
        return By.cssSelector("path.donutPath[path-text=\"" + sector + "\"]");
    }

    private By donutSegmentByIndex(String index) {
        return By.cssSelector("path.donutPath[path-index=\"" + index + "\"]");
    }

    // =====================================================
    // Locators : Explore by State
    // =====================================================

    private By stateHeading =
            By.xpath("//h2[normalize-space()='Explore by State']");

    private By stateCardLinks =
            By.cssSelector("a.map_bp_link, a.map_ds_link,"
                    + " a.map_pl_link, a.map_sk_link");

    private By stateCardLink(String key) {
        return By.cssSelector("a.map_" + key + "_link");
    }

    private By stateCardContainer(String key) {
        return By.xpath("//a[contains(@class,'map_" + key + "_link')]"
                + "/ancestor::div[contains(@class,'theme-card')][1]");
    }

    private By stateCardTitle(String key) {
        return By.xpath("//a[contains(@class,'map_" + key + "_link')]//h4");
    }

    private By stateCardLabel(String key) {
        return By.xpath("//a[contains(@class,'map_" + key + "_link')]"
                + "/ancestor::div[contains(@class,'theme-card')][1]//h6");
    }

    private By stateCardCount(String key) {
        return By.xpath("//a[contains(@class,'map_" + key + "_link')]"
                + "/ancestor::div[contains(@class,'theme-card')][1]"
                + "//div[contains(@class,'score')]");
    }

    // =====================================================
    // Locators : Knowledge tabs
    // =====================================================

    private By knowledgeHeading =
            By.xpath("//h3[contains(normalize-space(),"
                    + "'Number of Knowledge Resources contributed')]");

    private By knowledgeTabList =
            By.id("knowledgeAssetsTab");

    private By knowledgeTabItems =
            By.cssSelector("#knowledgeAssetsTab li.nav-item");

    private By knowledgeTabButtons =
            By.cssSelector("#knowledgeAssetsTab button.nav-link");

    private By knowledgeActiveTab =
            By.cssSelector("#knowledgeAssetsTab button.nav-link.active");

    private By knowledgeTabButton(String id) {
        return By.id(id);
    }

    private By knowledgeTabItem(String id) {
        return By.xpath("//button[@id='" + id + "']/parent::li");
    }

    private By knowledgeTabPane(String id) {
        return By.id(id);
    }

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

    private String textOf(By locator) {
        return normalise(visible(locator).getText());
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

    private int countInDom(String cssSelector) {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return document.querySelectorAll(arguments[0]).length;",
                cssSelector);

        return raw == null ? 0 : ((Number) raw).intValue();
    }

    // =====================================================
    // Readiness
    // =====================================================

    /**
     * Waits until everything that arrives after load is present.
     *
     * The dropdowns are filled from data, the donut is drawn by script,
     * and the cards get their counts separately. Reading any of them too
     * early gives an answer that is right sometimes and empty the rest of
     * the time, which is what made this suite pass and fail on alternate
     * runs against an unchanged page.
     */
    public void waitForHomePageReady() {

        new org.openqa.selenium.support.ui.WebDriverWait(
                driver, java.time.Duration.ofSeconds(60))
                .until(d -> countInDom("select.sectorDropDown option")
                                >= SECTOR_OPTIONS
                        && countInDom("select.stateDropdown option")
                                >= STATE_OPTIONS
                        && countInDom("path.donutPath") >= DONUT_SEGMENTS
                        && countInDom("a[id^='sunburst_'][id$='_link']")
                                >= SECTOR_CARDS);
    }

    /**
     * The donut alone, waiting for its count to settle rather than only
     * to be reached, since it is drawn in more than one pass.
     */
    public void waitForDonutReady() {

        new org.openqa.selenium.support.ui.WebDriverWait(
                driver, java.time.Duration.ofSeconds(45))
                .until(d -> {

                    int first = countInDom("path.donutPath");

                    if (first < DONUT_SEGMENTS) {

                        return false;
                    }

                    try {
                        Thread.sleep(200);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }

                    return countInDom("path.donutPath") == first;
                });
    }

    // =====================================================
    // Engage section
    // =====================================================

    public boolean isEngageHeadingDisplayed() {
        return isDisplayed(engageHeading);
    }

    public int getEngageCardCount() {
        return allVisible(engageCards).size();
    }

    public boolean isEngageCardDisplayed(String key) {
        return isDisplayed(engageCard(key));
    }

    public String getEngageTitle(String key) {
        return textOf(engageTitle(key));
    }

    public String getEngageHref(String key) {

        String href = visible(engageLink(key)).getDomAttribute("href");

        return href == null ? "" : href;
    }

    public String getEngageTarget(String key) {

        String target = visible(engageLink(key)).getDomAttribute("target");

        return target == null ? "" : target;
    }

    public void clickEngageCard(String key) {

        parentWindow = driver.getWindowHandle();

        clickThrough(engageLink(key));
    }

    // =====================================================
    // New tab handling
    // =====================================================

    public void switchToNewTab() {

        WaitUtils.waitForNumberOfWindows(driver, 2);

        Set<String> handles = driver.getWindowHandles();

        for (String handle : handles) {

            if (!handle.equals(parentWindow)) {

                driver.switchTo().window(handle);

                break;
            }
        }
    }

    public void closeTabAndSwitchBack() {

        driver.close();

        driver.switchTo().window(parentWindow);
    }

    public int getWindowCount() {
        return driver.getWindowHandles().size();
    }

    // =====================================================
    // Search section
    // =====================================================

    public boolean isSearchSectionDisplayed() {
        return isDisplayed(searchSection);
    }

    public boolean isSearchHeadingDisplayed() {
        return isDisplayed(searchHeading);
    }

    public boolean isSearchSubHeadingDisplayed() {
        return isDisplayed(searchSubHeading);
    }

    public boolean isSearchDropdownDisplayed() {
        return isDisplayed(searchCategoryDropdown);
    }

    public boolean isSearchInputDisplayed() {
        return isDisplayed(searchInput);
    }

    public boolean isSearchButtonDisplayed() {
        return isDisplayed(searchButton);
    }

    public boolean isSearchHelperTextDisplayed() {
        return isDisplayed(searchHelperText);
    }

    public boolean isSearchDropdownEnabled() {
        return visible(searchCategoryDropdown).isEnabled();
    }

    public boolean isSearchInputEnabled() {
        return visible(searchInput).isEnabled();
    }

    public boolean isSearchButtonEnabled() {
        return visible(searchButton).isEnabled();
    }

    private Select searchCategorySelect() {
        return new Select(visible(searchCategoryDropdown));
    }

    public int getSearchCategoryOptionCount() {
        return searchCategorySelect().getOptions().size();
    }

    public String getSelectedSearchCategory() {

        return normalise(searchCategorySelect()
                .getFirstSelectedOption().getText());
    }

    public void selectSearchCategoryByValue(String value) {
        searchCategorySelect().selectByValue(value);
    }

    public void enterSearchKeyword(String keyword) {

        WebElement input = visible(searchInput);

        input.clear();

        input.sendKeys(keyword);
    }

    public String getSearchInputValue() {
        return visible(searchInput).getDomProperty("value");
    }

    public void clickSearchButton() {
        clickThrough(searchButton);
    }

    // =====================================================
    // Sector dropdown
    // =====================================================

    public boolean isSectorsHeadingDisplayed() {
        return isDisplayed(sectorsHeading);
    }

    public boolean isSectorDropdownDisplayed() {
        return isDisplayed(sectorDropdown);
    }

    public boolean isSectorDropdownEnabled() {
        return visible(sectorDropdown).isEnabled();
    }

    private Select sectorSelect() {
        return new Select(visible(sectorDropdown));
    }

    public int getSectorOptionCount() {
        return sectorSelect().getOptions().size();
    }

    public List<String> getSectorOptionTexts() {

        List<String> texts = new ArrayList<>();

        for (WebElement option : sectorSelect().getOptions()) {

            texts.add(normalise(option.getText()));
        }

        return texts;
    }

    public List<String> getSectorNamesExcludingAll() {

        List<String> texts = getSectorOptionTexts();

        texts.remove("All");

        return texts;
    }

    public String getSelectedSector() {

        return normalise(sectorSelect()
                .getFirstSelectedOption().getText());
    }

    public void selectSector(String sector) {
        sectorSelect().selectByVisibleText(sector);
    }

    public String getDataIndexForSector(String sector) {

        for (WebElement option : sectorSelect().getOptions()) {

            if (normalise(option.getText()).equals(sector)) {

                return option.getDomAttribute("data-index");
            }
        }

        return null;
    }

    public boolean waitForSelectedSector(String sector, int seconds) {

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(seconds))
                    .until(d -> getSelectedSector().equals(sector));

            return true;

        } catch (org.openqa.selenium.TimeoutException e) {

            return false;
        }
    }

    // =====================================================
    // State dropdown
    // =====================================================
    //
    // There is one state dropdown on the page and it sits in the sectors
    // section. The Explore by State section has cards but no selector.

    public boolean isStateDropdownDisplayed() {
        return isDisplayed(stateDropdown);
    }

    public boolean isStateDropdownEnabled() {
        return visible(stateDropdown).isEnabled();
    }

    private Select stateSelect() {
        return new Select(visible(stateDropdown));
    }

    public int getStateOptionCount() {
        return stateSelect().getOptions().size();
    }

    public List<String> getOptgroupLabels() {

        List<String> labels = new ArrayList<>();

        for (WebElement group :
                visible(stateDropdown).findElements(By.tagName("optgroup"))) {

            labels.add(group.getDomAttribute("label"));
        }

        return labels;
    }

    public List<String> getOptionsInOptgroup(String label) {

        List<String> names = new ArrayList<>();

        List<WebElement> groups = visible(stateDropdown).findElements(
                By.cssSelector("optgroup[label='" + label + "']"));

        if (groups.isEmpty()) {

            return names;
        }

        for (WebElement option :
                groups.get(0).findElements(By.tagName("option"))) {

            names.add(normalise(option.getText()));
        }

        return names;
    }

    /**
     * The 28 states. All is authored inside the States optgroup, so that
     * group holds 29 entries and has to be filtered.
     */
    public List<String> getStateNames() {

        List<String> names = getOptionsInOptgroup(OPTGROUP_STATES);

        names.remove("All");

        return names;
    }

    public List<String> getUtNames() {
        return getOptionsInOptgroup(OPTGROUP_UTS);
    }

    public String getSelectedState() {

        return normalise(stateSelect()
                .getFirstSelectedOption().getText());
    }

    public void selectState(String state) {
        stateSelect().selectByVisibleText(state);
    }

    public boolean waitForSelectedState(String state, int seconds) {

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(seconds))
                    .until(d -> getSelectedState().equals(state));

            return true;

        } catch (org.openqa.selenium.TimeoutException e) {

            return false;
        }
    }

    /**
     * Which optgroup an entry sits under, so a name can be checked
     * against its classification rather than only for being present.
     */
    public String getOptgroupForOption(String name) {

        for (WebElement group :
                visible(stateDropdown).findElements(By.tagName("optgroup"))) {

            for (WebElement option : group.findElements(By.tagName("option"))) {

                if (normalise(option.getText()).equals(name)) {

                    return group.getDomAttribute("label");
                }
            }
        }

        return null;
    }

    // =====================================================
    // Donut
    // =====================================================

    public int getDonutSegmentCount() {
        return countInDom("path.donutPath");
    }

    /**
     * Every segment in one call, as name and index pairs.
     *
     * The index is what the chart shares with the dropdown, so it is the
     * dependable join between them. The labels differ: the chart spells
     * out "and" where the dropdown uses an ampersand, so matching on text
     * across the two would fail on four sectors.
     */
    @SuppressWarnings("unchecked")
    public List<List<String>> getDonutSegments() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('path.donutPath')]"
                        + ".map(p => [p.getAttribute('path-text') || '',"
                        + "           p.getAttribute('path-index') || '']);");

        return raw == null
                ? new ArrayList<List<String>>()
                : (List<List<String>>) raw;
    }

    public List<String> getDonutIndexes() {

        List<String> indexes = new ArrayList<>();

        for (List<String> segment : getDonutSegments()) {

            indexes.add(segment.get(1));
        }

        return indexes;
    }

    public String getDonutNameForIndex(String index) {

        for (List<String> segment : getDonutSegments()) {

            if (index.equals(segment.get(1))) {

                return segment.get(0);
            }
        }

        return null;
    }

    /**
     * A fingerprint of the chart, used to prove it reacted to something
     * without needing to know which attribute marks a selection.
     */
    public String getDonutSignature() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('path.donutPath')]"
                        + ".map(p => (p.getAttribute('path-text') || '')"
                        + "  + '|' + (p.getAttribute('class') || '')"
                        + "  + '|' + (p.getAttribute('fill') || ''))"
                        + ".join(';');");

        return raw == null ? "" : raw.toString();
    }

    /**
     * Donut wedges are curved, so the centre of the bounding box often
     * falls in the hole or over a neighbouring wedge. Fall back to
     * dispatching the click on the element itself.
     */
    public void clickDonutSegmentByIndex(String index) {

        WebElement segment = visible(donutSegmentByIndex(index));

        try {

            segment.click();

        } catch (Exception e) {

            ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].dispatchEvent(new MouseEvent('click',"
                            + " {bubbles:true, cancelable:true, view:window}));",
                    segment);
        }
    }

    public boolean isDonutSegmentPresent(String sector) {
        return isPresent(donutSegmentByName(sector));
    }

    // =====================================================
    // Sector stat cards
    // =====================================================

    public int getSectorCardCount() {
        return allVisible(sectorCardLinks).size();
    }

    public boolean isSectorCardDisplayed(String key) {
        return isDisplayed(sectorCardContainer(key));
    }

    public String getSectorCardTitle(String key) {
        return textOf(sectorCardTitle(key));
    }

    public String getSectorCardLabel(String key) {
        return textOf(sectorCardLabel(key));
    }

    public String getSectorCardScore(String key) {
        return digitsOnly(visible(sectorCardCount(key)).getText());
    }

    public String getSectorCardHref(String key) {

        String href = visible(sectorCardLink(key)).getDomAttribute("href");

        return href == null ? "" : href;
    }

    public void clickSectorCard(String key) {
        clickThrough(sectorCardLink(key));
    }

    /**
     * Sectors travel in the query string encoded, so an ampersand sector
     * arrives as %26 and spaces as %20.
     */
    public String encodeSector(String sector) {
        return sector.replace("&", "%26").replace(" ", "%20");
    }

    public boolean waitForSectorCardHref(String key, String sector,
                                         int seconds) {

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(seconds))
                    .until(d -> getSectorCardHref(key)
                            .contains(encodeSector(sector)));

            return true;

        } catch (org.openqa.selenium.TimeoutException e) {

            return false;
        }
    }

    // =====================================================
    // State stat cards
    // =====================================================

    public boolean isStateHeadingDisplayed() {
        return isDisplayed(stateHeading);
    }

    public int getStateCardCount() {
        return allVisible(stateCardLinks).size();
    }

    public boolean isStateCardDisplayed(String key) {
        return isDisplayed(stateCardContainer(key));
    }

    public String getStateCardTitle(String key) {
        return textOf(stateCardTitle(key));
    }

    public String getStateCardLabel(String key) {
        return textOf(stateCardLabel(key));
    }

    public String getStateCardScore(String key) {
        return digitsOnly(visible(stateCardCount(key)).getText());
    }

    public String getStateCardHref(String key) {

        String href = visible(stateCardLink(key)).getDomAttribute("href");

        return href == null ? "" : href;
    }

    public void clickStateCard(String key) {
        clickThrough(stateCardLink(key));
    }

    /**
     * State names appear unencoded in these links, unlike the sector
     * ones, so both forms are accepted.
     */
    public boolean waitForStateCardHref(String key, String state,
                                        int seconds) {

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(seconds))
                    .until(d -> {

                        String href = getStateCardHref(key);

                        return href.contains(state)
                                || href.contains(state.replace(" ", "%20"));
                    });

            return true;

        } catch (org.openqa.selenium.TimeoutException e) {

            return false;
        }
    }

    // =====================================================
    // Knowledge tabs
    // =====================================================

    public boolean isKnowledgeHeadingDisplayed() {
        return isDisplayed(knowledgeHeading);
    }

    public boolean isKnowledgeTabListDisplayed() {
        return isDisplayed(knowledgeTabList);
    }

    public int getKnowledgeTabCountInDom() {
        return driver.findElements(knowledgeTabItems).size();
    }

    public int getVisibleKnowledgeTabCount() {
        return allVisible(knowledgeTabButtons).size();
    }

    public List<String> getVisibleKnowledgeTabNames() {

        List<String> names = new ArrayList<>();

        for (WebElement tab : allVisible(knowledgeTabButtons)) {

            names.add(normalise(tab.getText()));
        }

        return names;
    }

    public boolean isKnowledgeTabHidden(String id) {

        List<WebElement> items = driver.findElements(knowledgeTabItem(id));

        if (items.isEmpty()) {

            return true;
        }

        String classes = items.get(0).getDomAttribute("class");

        return classes != null && classes.contains("d-none");
    }

    public String getActiveKnowledgeTabName() {
        return textOf(knowledgeActiveTab);
    }

    public boolean isKnowledgeTabActive(String id) {

        String classes =
                visible(knowledgeTabButton(id)).getDomAttribute("class");

        return classes != null && classes.contains("active");
    }

    public String getKnowledgeTabAriaSelected(String id) {

        return visible(knowledgeTabButton(id))
                .getDomAttribute("aria-selected");
    }

    public void clickKnowledgeTab(String id) {
        clickThrough(knowledgeTabButton(id));
    }

    public boolean isKnowledgeTabPaneDisplayed(String id) {

        List<WebElement> panes = driver.findElements(knowledgeTabPane(id));

        return !panes.isEmpty() && panes.get(0).isDisplayed();
    }

    /**
     * Waits for a pane to show, re-finding it on every poll because the
     * pane is rebuilt as its content loads and a held handle goes stale.
     */
    public boolean waitForKnowledgeTabPane(String id, int seconds) {

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(seconds))
                    .until(d -> {

                        try {

                            List<WebElement> panes =
                                    d.findElements(knowledgeTabPane(id));

                            return !panes.isEmpty()
                                    && panes.get(0).isDisplayed();

                        } catch (org.openqa.selenium
                                .StaleElementReferenceException e) {

                            return false;
                        }
                    });

            return true;

        } catch (org.openqa.selenium.TimeoutException e) {

            return false;
        }
    }

    // =====================================================
    // Page wide checks
    // =====================================================

    public boolean hasUnrenderedTemplatePlaceholder() {

        Object result = ((JavascriptExecutor) driver).executeScript(
                "const text = document.body.innerText || '';"
                        + "return text.includes('<%') || text.includes('%>');");

        return Boolean.TRUE.equals(result);
    }

    @SuppressWarnings("unchecked")
    public List<String> getBrokenImages() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('img')]"
                        + ".filter(i => i.complete && i.naturalWidth === 0"
                        + "        && (i.getAttribute('src') || '') !== '')"
                        + ".map(i => i.getAttribute('src'));");

        return raw == null ? new ArrayList<String>() : (List<String>) raw;
    }

    public void waitForImagesToSettle() {

        new org.openqa.selenium.support.ui.WebDriverWait(
                driver, java.time.Duration.ofSeconds(30))
                .until(d -> {

                    Object pending = ((JavascriptExecutor) d).executeScript(
                            "return [...document.querySelectorAll('img')]"
                                    + ".filter(i => !i.complete).length;");

                    return pending != null
                            && ((Number) pending).intValue() == 0;
                });
    }

    public void scrollThroughPage() {

        Object heightRaw = ((JavascriptExecutor) driver).executeScript(
                "return document.body.scrollHeight;");

        long height = heightRaw == null
                ? 0
                : ((Number) heightRaw).longValue();

        for (long position = 0; position < height; position += 600) {

            ((JavascriptExecutor) driver).executeScript(
                    "window.scrollTo(0, arguments[0]);", position);

            try {
                Thread.sleep(120);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();

                return;
            }
        }

        ((JavascriptExecutor) driver).executeScript("window.scrollTo(0, 0);");
    }
}