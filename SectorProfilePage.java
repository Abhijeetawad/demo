package pom;

import java.util.ArrayList;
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
 * Page object for the Sector Profile page at ./sector_scorecard_profile,
 * reached from Data Profiles on the data landing page.
 *
 * The page carries a state selector, a multi select sector filter, an
 * India map, ten sector pill tabs each with their own sub tabs, and
 * around 250 indicator cards including the PARAKH learning outcome set.
 *
 * Two things shape the locators. The state and sector selectors are not
 * native selects but Bootstrap dropdowns built from list items, so they
 * need opening before their entries can be read. And the page is heavy
 * enough that indicator cards arrive well after load, so counts have to
 * be waited for rather than read immediately.
 */
public class SectorProfilePage {

    WebDriver driver;

    public SectorProfilePage(WebDriver driver) {
        this.driver = driver;
    }

    // =====================================================
    // Sector keys
    // =====================================================
    //
    // The value on each sector checkbox, which is also the fragment used
    // in the matching pill tab id.

    public static final String[] SECTOR_KEYS = {
            "education",
            "health_nutrition",
            "agriculture_allied",
            "livelihood",
            "industry_infrastructure",
            "msme",
            "water_sanitation",
            "tourism",
            "energy",
            "urbanization"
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

    private By sectorDropdownButton =
            By.id("sectorDropdown");

    private By sectorSearchBox =
            By.id("searchState");

    private By sectorSelectAll =
            By.id("selectAll");

    private By sectorCheckboxes =
            By.cssSelector("input.sector_checks:not(.sector_checks_all)");

    private By sectorCheckbox(String key) {
        return By.id("sector_" + key);
    }

    private By sectorOptionRows =
            By.cssSelector("li.sector-sel");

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
            By.cssSelector("#map_div svg path[id]");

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
    // Locators : sector pills and sub tabs
    // =====================================================

    private By pillTabs =
            By.cssSelector("button[id^='pills-'][id$='-tab']");

    private By pillTab(String key) {
        return By.id("pills-" + key + "-tab");
    }

    private By activePillTab =
            By.cssSelector("button[id^='pills-'][id$='-tab'].active");

    private By themeCards =
            By.id("themes_cards");

    private By subTabsFor(String key) {
        return By.cssSelector("button[id^='" + key + "-'][id$='-tab']");
    }

    // =====================================================
    // Locators : indicator cards
    // =====================================================

    private By indicatorCards =
            By.cssSelector("div.card .card-header[data-bs-original-title]");

    private By visibleIndicatorCards =
            By.xpath("//div[contains(@class,'card')]"
                    + "//div[contains(@class,'card-header')]"
                    + "[@data-bs-original-title]"
                    + "[not(ancestor::script)]");

    private By apiBadges =
            By.cssSelector("span.api-badge");

    // =====================================================
    // Locators : chart modal
    // =====================================================

    private By chartModal =
            By.id("chartModalGlobal");

    private By chartModalImage =
            By.id("chart-full-global");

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
     * The page assembles its charts and cards well after the document
     * reports itself loaded, so waiting for the spinner to clear and for
     * cards to appear is what makes the rest of this reliable.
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
    // Sector selector
    // =====================================================

    public boolean isSectorSelectorDisplayed() {
        return isDisplayed(sectorDropdownButton);
    }

    public String getSelectedSectorLabel() {
        return normalise(visible(sectorDropdownButton).getText());
    }

    public void openSectorDropdown() {

        clickThrough(sectorDropdownButton);

        WaitUtils.waitForFirstVisible(driver, sectorOptionRows);
    }

    public int getSectorOptionCount() {
        return driver.findElements(sectorCheckboxes).size();
    }

    public List<String> getSectorLabels() {

        List<String> labels = new ArrayList<>();

        for (WebElement box : driver.findElements(sectorCheckboxes)) {

            labels.add(box.getDomAttribute("data-label"));
        }

        return labels;
    }

    public boolean isSectorChecked(String key) {

        List<WebElement> boxes = driver.findElements(sectorCheckbox(key));

        return !boxes.isEmpty() && boxes.get(0).isSelected();
    }

    public boolean isSelectAllChecked() {

        List<WebElement> boxes = driver.findElements(sectorSelectAll);

        return !boxes.isEmpty() && boxes.get(0).isSelected();
    }

    public void toggleSector(String key) {
        clickThrough(sectorCheckbox(key));
    }

    public void toggleSelectAll() {
        clickThrough(sectorSelectAll);
    }

    public int getCheckedSectorCount() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return document.querySelectorAll("
                        + "  'input.sector_checks:not(.sector_checks_all)"
                        + "   :checked').length;");

        return raw == null ? 0 : ((Number) raw).intValue();
    }

    public void searchSector(String keyword) {

        WebElement box = visible(sectorSearchBox);

        box.clear();

        box.sendKeys(keyword);
    }

    public int getVisibleSectorRowCount() {
        return allVisible(sectorOptionRows).size();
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

    /**
     * Number of shapes the map drew. India has 36 states and union
     * territories, but the map is drawn at district level, so this runs
     * to several hundred rather than 36.
     */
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
     * the map is drawing has actually changed, otherwise the old map gets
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
     * Every checkbox inside the sector dropdown, with the details needed
     * to work out why a click did or did not register.
     *
     * A count of zero checked boxes tells you nothing about whether the
     * selector was wrong, the click missed, or the application tracks its
     * selection somewhere other than the checkbox. This returns enough to
     * tell those apart.
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getSectorCheckboxDetails() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const panel = document.getElementById('sectorDropdown')"
                        + "  ? document.getElementById('sectorDropdown')"
                        + "      .parentElement : document;"
                        + "return [...panel.querySelectorAll("
                        + "  'input[type=checkbox]')]"
                        + ".map(c => ({"
                        + "  id: c.id || '',"
                        + "  cls: c.className || '',"
                        + "  value: c.getAttribute('value') || '',"
                        + "  label: c.getAttribute('data-label') || '',"
                        + "  checked: c.checked,"
                        + "  visible: c.offsetParent !== null"
                        + "}));");

        return raw == null
                ? new ArrayList<Map<String, Object>>()
                : (List<Map<String, Object>>) raw;
    }

    /**
     * Ticks a sector by clicking its input directly through script.
     *
     * These checkboxes are styled, so the real input is often covered by
     * its own label and a normal click lands on the decoration instead.
     * Dispatching the click on the input itself reaches the element that
     * carries the state, and the change event tells the application to
     * react.
     */
    public void toggleSectorByScript(String key) {

        ((JavascriptExecutor) driver).executeScript(
                "const box = document.getElementById('sector_' + arguments[0]);"
                        + "if (!box) return;"
                        + "box.click();"
                        + "box.dispatchEvent(new Event('change',"
                        + "  {bubbles: true}));",
                key);
    }

    /**
     * Distinct state or territory names the map exposes, taken from the
     * boundary ids it draws. Ids look like ANDAMAN_NICOBAR_DISTRICT_BDY.
     */
    @SuppressWarnings("unchecked")
    public List<String> getMapBoundaryIds() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('#map_div svg g[id]')]"
                        + ".map(g => g.id)"
                        + ".filter(id => id && id.length > 0);");

        return raw == null ? new ArrayList<String>() : (List<String>) raw;
    }

    /**
     * Whether the map drew anything with a fill, which separates a map
     * that rendered from an empty frame.
     */
    public int getFilledMapPathCount() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('#map_div svg path')]"
                        + ".filter(p => {"
                        + "  const f = p.getAttribute('fill');"
                        + "  return f && f !== 'none' && f !== 'transparent';"
                        + "}).length;");

        return raw == null ? 0 : ((Number) raw).intValue();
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
    // Sector pills and sub tabs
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

    public boolean isPillTabActive(String key) {

        List<WebElement> tabs = driver.findElements(pillTab(key));

        if (tabs.isEmpty()) {

            return false;
        }

        String classes = tabs.get(0).getDomAttribute("class");

        return classes != null && classes.contains("active");
    }

    public String getActivePillKey() {

        List<WebElement> active = driver.findElements(activePillTab);

        if (active.isEmpty()) {

            return null;
        }

        String id = active.get(0).getDomAttribute("id");

        return id == null
                ? null
                : id.replace("pills-", "").replace("-tab", "");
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

    // =====================================================
    // Indicator cards
    // =====================================================

    public int getIndicatorCardCount() {
        return driver.findElements(indicatorCards).size();
    }

    public int getVisibleIndicatorCardCount() {
        return allVisible(visibleIndicatorCards).size();
    }

    /**
     * Title, icon and whether a value rendered, for every indicator card
     * currently in the document.
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getIndicatorCards() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll("
                        + "  '.card-header[data-bs-original-title]')]"
                        + ".map(h => {"
                        + "  const card = h.closest('.card');"
                        + "  const img = h.querySelector('img');"
                        + "  const body = card ?"
                        + "    card.querySelector('.card-body') : null;"
                        + "  return {"
                        + "    title: h.getAttribute('data-bs-original-title')"
                        + "           || '',"
                        + "    icon: img ? (img.getAttribute('src') || '') : '',"
                        + "    iconBroken: img ? (img.complete"
                        + "                && img.naturalWidth === 0) : false,"
                        + "    hasBody: body ?"
                        + "      (body.textContent || '').trim().length > 0 : false"
                        + "  };"
                        + "});");

        return raw == null
                ? new ArrayList<Map<String, Object>>()
                : (List<Map<String, Object>>) raw;
    }

    /**
     * Indicator cards belonging to the PARAKH learning outcome set,
     * identified by the icon path rather than the wording of the title.
     */
    public List<Map<String, Object>> getParakhCards() {

        List<Map<String, Object>> parakh = new ArrayList<>();

        for (Map<String, Object> card : getIndicatorCards()) {

            String icon = String.valueOf(card.get("icon")).toLowerCase();

            if (icon.contains("/parakh/")) {

                parakh.add(card);
            }
        }

        return parakh;
    }

    /**
     * PARAKH cards read together with the API Integrated Data badge that
     * should sit on each of them.
     *
     * The badge is a sibling of the card header rather than part of it,
     * so it has to be found from the card rather than from the header.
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
     * A snapshot of everything on screen for the sector currently open,
     * gathered in one round trip so a sweep across all ten sectors stays
     * quick.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> collectSectorAssets() {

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
                ? new java.util.LinkedHashMap<String, Object>()
                : (Map<String, Object>) raw;
    }

    /**
     * Scrolls the page from top to bottom in steps, so anything that
     * loads only when it comes into view has been asked to load before a
     * sweep reads it.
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

        ((JavascriptExecutor) driver).executeScript(
                "window.scrollTo(0, 0);");
    }

    /**
     * Whether a sector's panel actually shows content after its pill is
     * clicked. The pill does not carry an active class the way a
     * Bootstrap tab would, so the panel is the thing worth checking.
     */
    public boolean isSectorPanelShowing(String key) {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const tab = document.getElementById("
                        + "  'navigate-' + arguments[0] + '-tab');"
                        + "if (!tab) return false;"
                        + "return tab.offsetParent !== null"
                        + "  && (tab.textContent || '').trim().length > 0;",
                key);

        return Boolean.TRUE.equals(raw);
    }

    public int getApiBadgeCount() {
        return driver.findElements(apiBadges).size();
    }

    /**
     * Every image that failed to load, read the way the browser sees it.
     */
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

    // =====================================================
    // Charts
    // =====================================================

    /**
     * Chart containers, which the page numbers as chart_N_left and
     * chart_N_right.
     */
    public int getChartContainerCount() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return document.querySelectorAll("
                        + "  '[id^=\"chart_\"]').length;");

        return raw == null ? 0 : ((Number) raw).intValue();
    }

    /**
     * Chart containers that drew nothing. A container with no canvas, no
     * svg and no text is an empty slot where a chart should be.
     */
    @SuppressWarnings("unchecked")
    public List<String> getEmptyChartContainers() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('[id^=\"chart_\"]')]"
                        + ".filter(c => c.offsetParent !== null)"
                        + ".filter(c => !c.querySelector('canvas, svg, img')"
                        + "        && (c.textContent || '').trim() === '')"
                        + ".map(c => c.id);");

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

    public String getChartModalDownloadHref() {

        List<WebElement> links = driver.findElements(chartModalDownload);

        return links.isEmpty()
                ? null
                : links.get(0).getDomAttribute("href");
    }

    public void closeChartModal() {

        if (isChartModalVisible()) {

            clickThrough(chartModalClose);
        }
    }
}