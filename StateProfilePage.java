package pom;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import utilities.ActionUtils;
import utilities.ScrollUtils;
import utilities.WaitUtils;

/**
 * Page object for the State Profile page at ./state_scorecard_profile,
 * reached from Data Profiles on the data landing page.
 *
 * This page is a smaller relative of the Sector Profile. It shares the
 * state selector, the map, the download and share controls and the chart
 * modal, but it carries no sector filter, only two theme pills instead of
 * ten, and around two dozen indicator cards rather than two hundred and
 * fifty. There are no PARAKH indicators here either, since those belong
 * to the education sector on the Sector Profile.
 *
 * Both the summary cards and the map are delivered through script
 * templates holding EJS expressions, so anything that counts has to stay
 * out of script elements or it reads the template as though it were the
 * rendered page.
 */
public class StateProfilePage {

    WebDriver driver;

    public StateProfilePage(WebDriver driver) {
        this.driver = driver;
    }

    // =====================================================
    // Theme keys
    // =====================================================

    public static final String THEME_DEMOGRAPHY = "overview_state_demography";
    public static final String THEME_MACRO      = "macro_indicators";

    public static final String[] THEME_KEYS = {
            THEME_DEMOGRAPHY,
            THEME_MACRO
    };

    // =====================================================
    // Locators : breadcrumb and state selector
    // =====================================================

    private By breadcrumb =
            By.cssSelector("ol.breadcrumb");

    private By breadcrumbDataLink =
            By.cssSelector("ol.breadcrumb a[href='./data-landing']");

    private By stateDropdownButton =
            By.id("stateDropdown");

    private By stateSearchBox =
            By.cssSelector("input[data-list='state-sel']");

    private By stateOptions =
            By.cssSelector("li.state-sel");

    private By stateOption(String label) {
        return By.cssSelector("li.state-sel[data-label=\"" + label + "\"]");
    }

    // =====================================================
    // Locators : summary cards
    // =====================================================
    //
    // Population, Area, Aspirational Districts and Aspirational Blocks.
    // The template copy of this block lives in a script element, so the
    // rendered one is found by staying outside script.

    private By summaryCards =
            By.xpath("//div[contains(@class,'card')]"
                    + "[not(ancestor::script)]"
                    + "[.//h6 and .//p]");

    // =====================================================
    // Locators : map
    // =====================================================

    private By mapWrapper =
            By.id("map_wrp");

    private By mapContainer =
            By.id("st_map");

    private By mapSvg =
            By.cssSelector("#st_map svg");

    private By mapPaths =
            By.cssSelector("#st_map svg path");

    private By mapTooltip =
            By.cssSelector(".home_profile_map_tooltip");

    private By loadingIcon =
            By.cssSelector(".loading-icon");

    // =====================================================
    // Locators : download and share
    // =====================================================

    private By downloadButton =
            By.cssSelector("button.pdfDownload");

    private By shareButton =
            By.cssSelector("button.share-btn");

    private By shareOptions =
            By.cssSelector(".share-content .share-option");

    private By shareMailLink =
            By.cssSelector(".share-option a[href^='mailto:']");

    // =====================================================
    // Locators : theme pills and sub tabs
    // =====================================================

    private By pillTabs =
            By.xpath("//button[starts-with(@id,'pills-')]"
                    + "[substring(@id, string-length(@id) - 3) = '-tab']"
                    + "[not(ancestor::script)]");

    private By pillTab(String key) {
        return By.id("pills-" + key + "-tab");
    }

    private By themeCards =
            By.id("themes_cards");

    private By subTabsFor(String key) {
        return By.cssSelector("button[id^='" + key + "-'][id$='-tab']");
    }

    private By navigatePanel(String key) {
        return By.id("navigate-" + key + "-tab");
    }

    // =====================================================
    // Locators : indicator cards and modal
    // =====================================================

    private By indicatorCards =
            By.cssSelector(".card-header[data-bs-original-title]");

    private By chartModal =
            By.id("chartModalGlobal");

    private By chartModalDownload =
            By.id("downloadChartGlobal");

    private By chartModalClose =
            By.cssSelector(".chart-modal-close");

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

    // =====================================================
    // Page readiness
    // =====================================================

    /**
     * The page assembles its cards and charts after the document reports
     * itself loaded, so waiting for the spinner to clear and for cards to
     * appear is what makes the rest of this reliable.
     */
    public void waitForProfileToLoad() {

        List<WebElement> loaders = driver.findElements(loadingIcon);

        if (!loaders.isEmpty()) {

            WaitUtils.waitForInvisibilityOfLoader(driver, loaders.get(0));
        }

        new org.openqa.selenium.support.ui.WebDriverWait(
                driver, java.time.Duration.ofSeconds(60))
                .until(d -> !d.findElements(indicatorCards).isEmpty());
    }

    public boolean isBreadcrumbDisplayed() {
        return isDisplayed(breadcrumb);
    }

    public void clickBreadcrumbData() {
        clickThrough(breadcrumbDataLink);
    }

    // =====================================================
    // State selector
    // =====================================================

    public boolean isStateSelectorDisplayed() {
        return isDisplayed(stateDropdownButton);
    }

    public String getSelectedState() {
        return normalise(visible(stateDropdownButton).getText());
    }

    public void openStateDropdown() {

        clickThrough(stateDropdownButton);

        WaitUtils.waitForFirstVisible(driver, stateOptions);
    }

    public int getStateOptionCount() {
        return allVisible(stateOptions).size();
    }

    public List<String> getStateOptionLabels() {

        List<String> labels = new ArrayList<>();

        for (WebElement option : allVisible(stateOptions)) {

            labels.add(option.getDomAttribute("data-label"));
        }

        return labels;
    }

    public void searchState(String keyword) {

        WebElement box = visible(stateSearchBox);

        box.clear();

        box.sendKeys(keyword);
    }

    public void selectState(String label) {
        clickThrough(stateOption(label));
    }

    /**
     * Waits for the selector to show a chosen state.
     *
     * Reading the label can catch the control mid rebuild, which throws a
     * stale reference from inside the wait rather than simply failing the
     * poll. Treating that as not ready yet lets the next poll re-find the
     * element, which is what makes this reliable while the profile is
     * still assembling.
     */
    public void waitForSelectedState(String label) {

        new org.openqa.selenium.support.ui.WebDriverWait(
                driver, java.time.Duration.ofSeconds(45))
                .ignoring(org.openqa.selenium
                        .StaleElementReferenceException.class)
                .until(d -> {

                    try {

                        return getSelectedState().equals(label);

                    } catch (org.openqa.selenium
                            .StaleElementReferenceException e) {

                        return false;
                    }
                });
    }

    // =====================================================
    // Summary cards
    // =====================================================

    /**
     * Population, Area, Aspirational Districts and Aspirational Blocks,
     * read as label and value pairs. The template copy is skipped.
     */
    @SuppressWarnings("unchecked")
    public Map<String, String> getSummaryValues() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const out = {};"
                        + "document.querySelectorAll('.card').forEach(c => {"
                        + "  if (c.closest('script')) return;"
                        + "  const h = c.querySelector('h6');"
                        + "  const p = c.querySelector('p');"
                        + "  if (h && p) {"
                        + "    const label = (p.textContent || '').trim();"
                        + "    if (label) out[label] = (h.textContent || '').trim();"
                        + "  }"
                        + "});"
                        + "return out;");

        return raw == null
                ? new LinkedHashMap<String, String>()
                : (Map<String, String>) raw;
    }

    public int getSummaryCardCount() {
        return allVisible(summaryCards).size();
    }

    /**
     * Whether any raw template expression has leaked into the rendered
     * page, which would show a visitor markup where a value belongs.
     */
    public boolean hasUnrenderedTemplatePlaceholder() {

        Object result = ((JavascriptExecutor) driver).executeScript(
                "const text = document.body.innerText || '';"
                        + "return text.includes('<%') || text.includes('%>');");

        return Boolean.TRUE.equals(result);
    }

    // =====================================================
    // Map
    // =====================================================

    public boolean isMapDisplayed() {
        return isDisplayed(mapContainer);
    }

    public boolean isMapSvgRendered() {
        return isPresent(mapSvg);
    }

    public int getMapPathCount() {
        return driver.findElements(mapPaths).size();
    }

    public void waitForMapToRender() {

        new org.openqa.selenium.support.ui.WebDriverWait(
                driver, java.time.Duration.ofSeconds(60))
                .until(d -> d.findElements(mapPaths).size() > 0);
    }

    /**
     * Waits for the map to be redrawn for a different place.
     *
     * Waiting for shapes to exist is not enough after a state change,
     * because the previous state's map is still on screen and satisfies
     * that condition immediately. The check has to be that the boundary
     * the map is drawing has actually changed, otherwise the old map is
     * read and reported as a failure to redraw.
     */
    public boolean waitForMapBoundariesToChange(List<String> previous,
                                                int seconds) {

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(seconds))
                    .until(d -> {

                        List<String> now = getMapBoundaryIds();

                        return !now.isEmpty() && !now.equals(previous);
                    });

            return true;

        } catch (org.openqa.selenium.TimeoutException e) {

            return false;
        }
    }

    /**
     * The boundary group the map drew. This page shows one state at a
     * time, so this is how the map says which state it is displaying.
     */
    @SuppressWarnings("unchecked")
    public List<String> getMapBoundaryIds() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('#st_map svg g[id]')]"
                        + ".map(g => g.id)"
                        + ".filter(id => id && id.length > 0);");

        return raw == null ? new ArrayList<String>() : (List<String>) raw;
    }

    /**
     * Shapes carrying a real fill. A map that draws outlines but fills
     * nothing looks blank to a visitor while still passing a presence
     * check.
     */
    public int getFilledMapPathCount() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('#st_map svg path')]"
                        + ".filter(p => {"
                        + "  const f = p.getAttribute('fill');"
                        + "  return f && f !== 'none' && f !== 'transparent';"
                        + "}).length;");

        return raw == null ? 0 : ((Number) raw).intValue();
    }

    public boolean isMapTooltipPresent() {
        return isPresent(mapTooltip);
    }

    public String getMapTooltipText() {

        List<WebElement> tips = driver.findElements(mapTooltip);

        return tips.isEmpty() ? "" : normalise(tips.get(0).getText());
    }

    // =====================================================
    // Download and share
    // =====================================================

    public boolean isDownloadButtonDisplayed() {
        return isDisplayed(downloadButton);
    }

    public void clickDownload() {
        clickThrough(downloadButton);
    }

    public boolean isShareButtonDisplayed() {
        return isDisplayed(shareButton);
    }

    public void clickShare() {
        clickThrough(shareButton);
    }

    public int getShareOptionCount() {
        return driver.findElements(shareOptions).size();
    }

    public String getShareMailHref() {

        List<WebElement> links = driver.findElements(shareMailLink);

        return links.isEmpty()
                ? null
                : links.get(0).getDomAttribute("href");
    }

    // =====================================================
    // Theme pills and sub tabs
    // =====================================================

    public int getPillTabCount() {
        return driver.findElements(pillTabs).size();
    }

    public List<String> getPillTabLabels() {

        List<String> labels = new ArrayList<>();

        for (WebElement tab : driver.findElements(pillTabs)) {

            labels.add(normalise(tab.getText()));
        }

        return labels;
    }

    public boolean isPillTabPresent(String key) {
        return isPresent(pillTab(key));
    }

    public void clickPillTab(String key) {
        clickThrough(pillTab(key));
    }

    public boolean areThemeCardsDisplayed() {
        return isPresent(themeCards);
    }

    public int getSubTabCount(String key) {
        return driver.findElements(subTabsFor(key)).size();
    }

    public List<String> getSubTabLabels(String key) {

        List<String> labels = new ArrayList<>();

        for (WebElement tab : driver.findElements(subTabsFor(key))) {

            labels.add(normalise(tab.getText()));
        }

        return labels;
    }

    /**
     * Whether a theme's panel is actually showing content. The pills do
     * not carry an active class the way a Bootstrap tab would, so the
     * panel is the thing worth checking.
     */
    public boolean isThemePanelShowing(String key) {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const tab = document.getElementById("
                        + "  'navigate-' + arguments[0] + '-tab');"
                        + "if (!tab) return false;"
                        + "return tab.offsetParent !== null"
                        + "  && (tab.textContent || '').trim().length > 0;",
                key);

        return Boolean.TRUE.equals(raw);
    }

    // =====================================================
    // Indicator cards and charts
    // =====================================================

    public int getIndicatorCardCount() {
        return driver.findElements(indicatorCards).size();
    }

    /**
     * A snapshot of everything on screen for the theme currently open,
     * gathered in one round trip so a sweep stays quick.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> collectThemeAssets() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const onScreen = el => el.offsetParent !== null;"
                        + "const cards = [...document.querySelectorAll("
                        + "  '.card-header[data-bs-original-title]')]"
                        + "  .filter(onScreen);"
                        + "const emptyCards = cards.filter(h => {"
                        + "  const card = h.closest('.card');"
                        + "  const body = card ?"
                        + "    card.querySelector('.card-body') : null;"
                        + "  return !body"
                        + "    || (body.textContent || '').trim().length === 0;"
                        + "}).map(h => h.getAttribute('data-bs-original-title'));"
                        + "const charts = [...document.querySelectorAll("
                        + "  '[id^=\"chart_\"]')].filter(onScreen);"
                        + "const emptyCharts = charts.filter(c =>"
                        + "  !c.querySelector('canvas, svg, img')"
                        + "  && (c.textContent || '').trim() === '')"
                        + "  .map(c => c.id);"
                        + "const images = [...document.querySelectorAll('img')]"
                        + "  .filter(onScreen);"
                        + "const brokenImages = images"
                        + "  .filter(i => i.complete && i.naturalWidth === 0"
                        + "          && (i.getAttribute('src') || '') !== '')"
                        + "  .map(i => i.getAttribute('src'));"
                        + "return {"
                        + "  cardCount: cards.length,"
                        + "  emptyCards: emptyCards,"
                        + "  chartCount: charts.length,"
                        + "  emptyCharts: emptyCharts,"
                        + "  imageCount: images.length,"
                        + "  brokenImages: brokenImages"
                        + "};");

        return raw == null
                ? new LinkedHashMap<String, Object>()
                : (Map<String, Object>) raw;
    }

    /**
     * Scrolls from top to bottom in steps, so anything that loads only
     * when it comes into view has been asked to load before a sweep reads
     * it.
     */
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

    @SuppressWarnings("unchecked")
    public List<String> getBrokenImages() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('img')]"
                        + ".filter(i => i.complete && i.naturalWidth === 0"
                        + "        && (i.getAttribute('src') || '') !== '')"
                        + ".map(i => i.getAttribute('src'));");

        return raw == null ? new ArrayList<String>() : (List<String>) raw;
    }

    // =====================================================
    // Chart modal
    // =====================================================

    public boolean isChartModalPresent() {
        return isPresent(chartModal);
    }

    public boolean isChartModalVisible() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const m = document.getElementById('chartModalGlobal');"
                        + "if (!m) return false;"
                        + "return window.getComputedStyle(m).display"
                        + "       !== 'none';");

        return Boolean.TRUE.equals(raw);
    }

    public boolean isChartModalDownloadPresent() {
        return isPresent(chartModalDownload);
    }

    public void closeChartModal() {

        if (isChartModalVisible()) {

            clickThrough(chartModalClose);
        }
    }
}