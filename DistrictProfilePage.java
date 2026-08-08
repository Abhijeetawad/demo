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
 * Page object for the District Profile page at
 * ./district_scorecard_profile, reached from Data Profiles on the data
 * landing page.
 *
 * This page sits between the Sector and State profiles. It has two
 * selectors rather than one, since a district only makes sense within a
 * state, and the district list is repopulated whenever the state
 * changes. It carries four theme pills rather than ten sectors or two
 * themes, and unlike the State Profile it does include the PARAKH
 * learning outcome indicators under education.
 *
 * The pills here have no sub tabs, so nothing looks for them.
 */
public class DistrictProfilePage {

    WebDriver driver;

    public DistrictProfilePage(WebDriver driver) {
        this.driver = driver;
    }

    // =====================================================
    // Theme keys
    // =====================================================

    public static final String THEME_HEALTH      = "health_nutrition";
    public static final String THEME_EDUCATION   = "education";
    public static final String THEME_AGRICULTURE = "agriculture_allied";
    public static final String THEME_INFRA       = "basic_infrastructure";

    public static final String[] THEME_KEYS = {
            THEME_HEALTH,
            THEME_EDUCATION,
            THEME_AGRICULTURE,
            THEME_INFRA
    };

    // =====================================================
    // Locators : breadcrumb and selectors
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

    private By districtDropdownButton =
            By.id("districtDropDown");

    private By districtSearchBox =
            By.cssSelector("input[data-list='district_sel']");

    private By districtOptions =
            By.cssSelector("li.district_sel");

    private By districtOption(String label) {
        return By.cssSelector("li.district_sel[data-label=\"" + label + "\"]");
    }

    // =====================================================
    // Locators : map
    // =====================================================

    private By mapWrapper =
            By.id("map_wrp");

    private By mapContainer =
            By.id("map_div");

    private By mapSvg =
            By.cssSelector("#map_div svg");

    private By mapPaths =
            By.cssSelector("#map_div svg path");

    private By mapPointer =
            By.id("pointer");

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
    // Locators : theme pills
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

    // =====================================================
    // Locators : cards and modal
    // =====================================================

    private By indicatorCards =
            By.cssSelector(".card-header[data-bs-original-title]");

    private By apiBadges =
            By.cssSelector("span.api-badge");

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
     * Waits for the selector to show a chosen state, treating a stale
     * read as not ready yet rather than letting it escape the wait.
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
    // District selector
    // =====================================================

    public boolean isDistrictSelectorDisplayed() {
        return isDisplayed(districtDropdownButton);
    }

    public String getSelectedDistrict() {
        return normalise(visible(districtDropdownButton).getText());
    }

    public void openDistrictDropdown() {

        clickThrough(districtDropdownButton);

        WaitUtils.waitForFirstVisible(driver, districtOptions);
    }

    public int getDistrictOptionCount() {
        return allVisible(districtOptions).size();
    }

    public List<String> getDistrictOptionLabels() {

        List<String> labels = new ArrayList<>();

        for (WebElement option : allVisible(districtOptions)) {

            labels.add(option.getDomAttribute("data-label"));
        }

        return labels;
    }

    /**
     * District labels read without opening the dropdown, so a list can be
     * compared before and after a state change without the panel being
     * on screen.
     */
    @SuppressWarnings("unchecked")
    public List<String> getDistrictLabelsFromDom() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('li.district_sel')]"
                        + ".map(li => li.getAttribute('data-label') || '')"
                        + ".filter(v => v.length > 0);");

        return raw == null ? new ArrayList<String>() : (List<String>) raw;
    }

    public void searchDistrict(String keyword) {

        WebElement box = visible(districtSearchBox);

        box.clear();

        box.sendKeys(keyword);
    }

    public void selectDistrict(String label) {
        clickThrough(districtOption(label));
    }

    /**
     * Waits for the district list to be replaced after a state change.
     * The district only makes sense within its state, so the list is
     * rebuilt rather than filtered.
     */
    public void waitForDistrictsToChange(List<String> previous) {

        new org.openqa.selenium.support.ui.WebDriverWait(
                driver, java.time.Duration.ofSeconds(45))
                .until(d -> {

                    List<String> now = getDistrictLabelsFromDom();

                    return !now.isEmpty() && !now.equals(previous);
                });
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

    @SuppressWarnings("unchecked")
    public List<String> getMapBoundaryIds() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('#map_div svg g[id]')]"
                        + ".map(g => g.id)"
                        + ".filter(id => id && id.length > 0);");

        return raw == null ? new ArrayList<String>() : (List<String>) raw;
    }

    public int getFilledMapPathCount() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('#map_div svg path')]"
                        + ".filter(p => {"
                        + "  const f = p.getAttribute('fill');"
                        + "  return f && f !== 'none' && f !== 'transparent';"
                        + "}).length;");

        return raw == null ? 0 : ((Number) raw).intValue();
    }

    /**
     * The marker the map places on the selected district.
     */
    public boolean isMapPointerPresent() {
        return isPresent(mapPointer);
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
    // Theme pills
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

    /**
     * Whether a theme's panel is showing content. The pills carry no
     * active class, so the panel is the thing worth checking.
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
    // Indicator cards
    // =====================================================

    public int getIndicatorCardCount() {
        return driver.findElements(indicatorCards).size();
    }

    public int getApiBadgeCount() {
        return driver.findElements(apiBadges).size();
    }

    /**
     * PARAKH cards read together with the API Integrated Data badge that
     * should sit on each of them. The badge is a sibling of the card
     * header rather than part of it, so it is found from the card.
     *
     * Cards are matched on their icon path rather than their titles,
     * since titles run through the translation script at runtime.
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getParakhCardsWithBadge() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll("
                        + "  '.card-header[data-bs-original-title]')]"
                        + ".filter(h => {"
                        + "  const img = h.querySelector('img');"
                        + "  const src = img ? (img.getAttribute('src') || '') : '';"
                        + "  return src.toLowerCase().indexOf('/parakh/') >= 0;"
                        + "})"
                        + ".map(h => {"
                        + "  const card = h.closest('.card');"
                        + "  const badge = card ?"
                        + "    card.querySelector('.api-badge') : null;"
                        + "  const body = card ?"
                        + "    card.querySelector('.card-body') : null;"
                        + "  const img = h.querySelector('img');"
                        + "  return {"
                        + "    title: h.getAttribute('data-bs-original-title')"
                        + "           || '',"
                        + "    icon: img ? (img.getAttribute('src') || '') : '',"
                        + "    iconBroken: img ? (img.complete"
                        + "                && img.naturalWidth === 0) : false,"
                        + "    hasBadge: badge !== null,"
                        + "    badgeText: badge ?"
                        + "      (badge.textContent || '').trim() : '',"
                        + "    hasBody: body ?"
                        + "      (body.textContent || '').trim().length > 0 : false"
                        + "  };"
                        + "});");

        return raw == null
                ? new ArrayList<Map<String, Object>>()
                : (List<Map<String, Object>>) raw;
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
                        + "  brokenImages: brokenImages,"
                        + "  badgeCount: [...document.querySelectorAll("
                        + "    '.api-badge')].filter(onScreen).length"
                        + "};");

        return raw == null
                ? new LinkedHashMap<String, Object>()
                : (Map<String, Object>) raw;
    }

    /**
     * Scrolls from top to bottom in steps, so anything that loads only
     * when it comes into view has been asked to load before a sweep
     * reads it.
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

    public boolean hasUnrenderedTemplatePlaceholder() {

        Object result = ((JavascriptExecutor) driver).executeScript(
                "const text = document.body.innerText || '';"
                        + "return text.includes('<%') || text.includes('%>');");

        return Boolean.TRUE.equals(result);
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