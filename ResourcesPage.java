package pom;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import utilities.ActionUtils;
import utilities.ScrollUtils;
import utilities.WaitUtils;

/**
 * Page object for the Tools menu and the NITI for States Resources page
 * at ./resources.
 *
 * The Tools toggle carries id="navbar_prog", the same id used by the
 * Programmes menu, so the menu is found by its label rather than by id.
 *
 * One of the five menu entries, News and Updates, sits in a list item
 * marked d-none and points at a bare hash. Five entries exist in the
 * markup but only four are offered to a visitor.
 *
 * Resource cards open in a new tab, so anything that opens one has to
 * close it and switch back.
 */
public class ResourcesPage {

    WebDriver driver;

    private String parentWindow;

    public ResourcesPage(WebDriver driver) {
        this.driver = driver;
    }

    // =====================================================
    // Tab keys
    // =====================================================

    public static final String TAB_USE_CASES  = "tab-use-cases";
    public static final String TAB_NITI_TALKS = "tab-niti-talks";
    public static final String TAB_NITI_TARA  = "tab-niti-tara";

    public static final String PANE_USE_CASES  = "useCases";
    public static final String PANE_NITI_TALKS = "nitiTalks";
    public static final String PANE_NITI_TARA  = "nitiTara";

    // =====================================================
    // Locators : Tools menu
    // =====================================================

    private By toolsMenu =
            By.xpath("//nav//a[.//span[normalize-space()='Tools']]");

    private By toolsDropdown =
            By.xpath("//nav//a[.//span[normalize-space()='Tools']]"
                    + "/following-sibling::div[contains(@class,'dropdown-container')]");

    private By toolsItems =
            By.xpath("//nav//a[.//span[normalize-space()='Tools']]"
                    + "/following-sibling::div//li[contains(@class,'tools-link')]");

    private By toolsLinks =
            By.xpath("//nav//a[.//span[normalize-space()='Tools']]"
                    + "/following-sibling::div//li[contains(@class,'tools-link')]//a");

    private By toolsLinkByHref(String href) {
        return By.xpath("//nav//a[.//span[normalize-space()='Tools']]"
                + "/following-sibling::div//a[@href='" + href + "']");
    }

    // =====================================================
    // Locators : resources banner
    // =====================================================

    private By bannerHeading =
            By.xpath("//h1[normalize-space()='NITI for States Resources']");

    private By bannerDescription =
            By.xpath("//p[contains(normalize-space(),"
                    + "'Access and share the knowledge resources')]");

    private By useCaseCount =
            By.id("use-case_count");

    private By nitiTalkCount =
            By.id("niti-talk_count");

    private By nitiTaraCount =
            By.id("niti-tara_count");

    private By bannerCards =
            By.cssSelector(".banner-content .col-md-4 h3");

    // =====================================================
    // Locators : tabs
    // =====================================================

    private By tabButtons =
            By.cssSelector("button.tabList");

    private By tabButton(String id) {
        return By.id(id);
    }

    private By tabPane(String id) {
        return By.id(id);
    }

    private By activeTab =
            By.cssSelector("button.tabList.active");

    // =====================================================
    // Locators : filters and search
    // =====================================================

    private By searchBox =
            By.cssSelector("input.search_resources_home");

    private By stateFilter =
            By.id("state_filter");

    private By districtFilter =
            By.id("district_filter");

    private By sectorFilter =
            By.id("sector_filter");

    private By sortSelect =
            By.id("sort_use_cases");

    private By resultsContainer =
            By.id("resource-data");

    private By resultCountText =
            By.xpath("//div[@id='resource-data']//p[contains(.,'Results')]");

    private By loadingIcon =
            By.cssSelector(".loading-icon-div");

    // =====================================================
    // Locators : cards
    // =====================================================

    private By resourceCards =
            By.cssSelector("#resource-data a.hover-card[href]");

    private By cardImages =
            By.cssSelector("#resource-data a.hover-card img.card-img-top");

    private By cardTitles =
            By.cssSelector("#resource-data a.hover-card h3");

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
    // Tools menu
    // =====================================================

    public boolean isToolsMenuDisplayed() {
        return isDisplayed(toolsMenu);
    }

    public void openToolsMenu() {

        clickThrough(toolsMenu);

        WaitUtils.waitForFirstVisible(driver, toolsDropdown);
    }

    public boolean isToolsDropdownOpen() {

        List<WebElement> panels = driver.findElements(toolsDropdown);

        return !panels.isEmpty() && panels.get(0).isDisplayed();
    }

    /**
     * Every entry in the markup, including the hidden one.
     */
    public int getToolsItemCountInDom() {
        return driver.findElements(toolsItems).size();
    }

    public int getVisibleToolsLinkCount() {
        return allVisible(toolsLinks).size();
    }

    public List<String> getVisibleToolsLabels() {

        List<String> labels = new ArrayList<>();

        for (WebElement link : allVisible(toolsLinks)) {

            labels.add(normalise(link.getText()));
        }

        return labels;
    }

    /**
     * Label, href and target for every entry, hidden ones included.
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getAllToolsEntries() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const toggle = [...document.querySelectorAll('nav a')]"
                        + "  .find(a => a.textContent.trim() === 'Tools');"
                        + "if (!toggle) return [];"
                        + "const panel = toggle.parentElement"
                        + "  .querySelector('.dropdown-container');"
                        + "if (!panel) return [];"
                        + "return [...panel.querySelectorAll('li')].map(li => {"
                        + "  const a = li.querySelector('a');"
                        + "  return {"
                        + "    label: a ? (a.textContent || '').trim() : '',"
                        + "    href: a ? (a.getAttribute('href') || '') : '',"
                        + "    target: a ? (a.getAttribute('target') || '') : '',"
                        + "    hidden: li.className.indexOf('d-none') >= 0"
                        + "  };"
                        + "});");

        return raw == null
                ? new ArrayList<Map<String, Object>>()
                : (List<Map<String, Object>>) raw;
    }

    public boolean isToolsLinkPresent(String href) {
        return isPresent(toolsLinkByHref(href));
    }

    public void clickToolsLink(String href) {
        clickThrough(toolsLinkByHref(href));
    }

    // =====================================================
    // Resources banner
    // =====================================================

    public boolean isBannerHeadingDisplayed() {
        return isDisplayed(bannerHeading);
    }

    public boolean isBannerDescriptionDisplayed() {
        return isDisplayed(bannerDescription);
    }

    public String getUseCaseCount() {
        return digitsOnly(visible(useCaseCount).getText());
    }

    public String getNitiTalkCount() {
        return digitsOnly(visible(nitiTalkCount).getText());
    }

    public String getNitiTaraCount() {
        return digitsOnly(visible(nitiTaraCount).getText());
    }

    /**
     * The banner counters are filled in by script after load, so they
     * need waiting for rather than reading straight away.
     */
    public boolean waitForBannerCounters(int seconds) {

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(seconds))
                    .until(d -> !getUseCaseCount().isEmpty()
                            && !getNitiTalkCount().isEmpty()
                            && !getNitiTaraCount().isEmpty());

            return true;

        } catch (org.openqa.selenium.TimeoutException e) {

            return false;
        }
    }

    public List<String> getBannerCardTitles() {

        List<String> titles = new ArrayList<>();

        for (WebElement card : allVisible(bannerCards)) {

            titles.add(normalise(card.getText()));
        }

        return titles;
    }

    // =====================================================
    // Tabs
    // =====================================================

    public int getTabCount() {
        return allVisible(tabButtons).size();
    }

    public List<String> getTabLabels() {

        List<String> labels = new ArrayList<>();

        for (WebElement tab : allVisible(tabButtons)) {

            labels.add(normalise(tab.getText()));
        }

        return labels;
    }

    public void clickTab(String tabId) {
        clickThrough(tabButton(tabId));
    }

    public boolean isTabActive(String tabId) {

        String classes = visible(tabButton(tabId)).getDomAttribute("class");

        return classes != null && classes.contains("active");
    }

    public String getActiveTabLabel() {

        List<WebElement> active = driver.findElements(activeTab);

        return active.isEmpty() ? null : normalise(active.get(0).getText());
    }

    public boolean isPaneVisible(String paneId) {

        List<WebElement> panes = driver.findElements(tabPane(paneId));

        return !panes.isEmpty() && panes.get(0).isDisplayed();
    }

    /**
     * Waits for a tab pane to be visible, tolerating the re-render that
     * happens as its content loads. Holding an element handle across that
     * rebuild throws a stale reference, so the check re-finds each time.
     */
    public void waitForPane(String paneId) {

        new org.openqa.selenium.support.ui.WebDriverWait(
                driver, java.time.Duration.ofSeconds(30))
                .until(d -> {

                    try {

                        List<WebElement> panes =
                                d.findElements(tabPane(paneId));

                        return !panes.isEmpty()
                                && panes.get(0).isDisplayed();

                    } catch (org.openqa.selenium
                            .StaleElementReferenceException e) {

                        return false;
                    }
                });
    }

    /**
     * Whether the page currently in focus belongs to this application.
     *
     * NITI Talks cards link straight to YouTube, so an opened tab is
     * often somebody else's page. Third party pages cannot be audited the
     * way ours can: a video platform renders its text through script long
     * after load, and its imagery is not ours to judge.
     */
    public boolean isSameOrigin() {

        Object result = ((JavascriptExecutor) driver).executeScript(
                "try {"
                        + "  return location.hostname === arguments[0];"
                        + "} catch (e) { return false; }",
                getApplicationHost());

        return Boolean.TRUE.equals(result);
    }

    private String applicationHost;

    /**
     * Remembers the application's own hostname, taken from whichever page
     * was open when this was first called.
     */
    public String getApplicationHost() {

        if (applicationHost == null) {

            Object raw = ((JavascriptExecutor) driver)
                    .executeScript("return location.hostname;");

            applicationHost = raw == null ? "" : raw.toString();
        }

        return applicationHost;
    }

    public void rememberApplicationHost() {

        applicationHost = null;

        getApplicationHost();
    }

    public String getCurrentHost() {

        Object raw = ((JavascriptExecutor) driver)
                .executeScript("return location.hostname;");

        return raw == null ? "" : raw.toString();
    }

    // =====================================================
    // Search, filters and sort
    // =====================================================

    public boolean isSearchDisplayed() {
        return isDisplayed(searchBox);
    }

    public String getSearchPlaceholder() {

        String placeholder =
                visible(searchBox).getDomAttribute("placeholder");

        return placeholder == null ? "" : placeholder;
    }

    public void enterSearch(String keyword) {

        WebElement input = visible(searchBox);

        input.clear();

        input.sendKeys(keyword);
    }

    public void submitSearch(String keyword) {

        enterSearch(keyword);

        visible(searchBox).sendKeys(org.openqa.selenium.Keys.ENTER);
    }

    public boolean isStateFilterDisplayed() {
        return isDisplayed(stateFilter);
    }

    public boolean isDistrictFilterDisplayed() {
        return isPresent(districtFilter);
    }

    public boolean isSectorFilterDisplayed() {
        return isDisplayed(sectorFilter);
    }

    public boolean isSortDisplayed() {
        return isDisplayed(sortSelect);
    }

    public int getStateFilterOptionCount() {
        return new Select(visible(stateFilter)).getOptions().size();
    }

    public int getSectorFilterOptionCount() {
        return new Select(visible(sectorFilter)).getOptions().size();
    }

    public int getSortOptionCount() {
        return new Select(visible(sortSelect)).getOptions().size();
    }

    public String getSelectedState() {

        return normalise(new Select(visible(stateFilter))
                .getFirstSelectedOption().getText());
    }

    public String getSelectedSector() {

        return normalise(new Select(visible(sectorFilter))
                .getFirstSelectedOption().getText());
    }

    public String getSelectedSort() {

        return normalise(new Select(visible(sortSelect))
                .getFirstSelectedOption().getText());
    }

    public void selectState(String state) {
        new Select(visible(stateFilter)).selectByVisibleText(state);
    }

    public void selectSector(String sector) {
        new Select(visible(sectorFilter)).selectByVisibleText(sector);
    }

    public void selectSort(String label) {
        new Select(visible(sortSelect)).selectByVisibleText(label);
    }

    // =====================================================
    // Results
    // =====================================================

    public void waitForResultsToLoad() {

        List<WebElement> loaders = driver.findElements(loadingIcon);

        if (!loaders.isEmpty()) {

            WaitUtils.waitForInvisibilityOfLoader(driver, loaders.get(0));
        }

        WaitUtils.waitForFirstVisible(driver, resultsContainer);
    }

    public boolean isResultCountDisplayed() {
        return isPresent(resultCountText);
    }

    public String getResultCountText() {
        return normalise(visible(resultCountText).getText());
    }

    /**
     * The number from a "Showing 18 Results" strip.
     *
     * The listing is split into sections, each with its own heading and
     * its own strip, so a single strip describes one section rather than
     * the whole page. Use getTotalResultCount when comparing against the
     * cards on screen.
     */
    public int getResultCount() {

        String digits = digitsOnly(getResultCountText());

        return digits.isEmpty() ? -1 : Integer.parseInt(digits);
    }

    /**
     * Every result strip on the page, one per section.
     */
    @SuppressWarnings("unchecked")
    public List<Integer> getSectionResultCounts() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll("
                        + "  '#resource-data p')]"
                        + ".filter(p => (p.textContent || '')"
                        + "    .indexOf('Results') >= 0)"
                        + ".map(p => {"
                        + "  const m = (p.textContent || '').match(/\\d+/);"
                        + "  return m ? parseInt(m[0], 10) : 0;"
                        + "});");

        List<Integer> counts = new ArrayList<>();

        if (raw == null) {

            return counts;
        }

        for (Object value : (List<Object>) raw) {

            counts.add(((Number) value).intValue());
        }

        return counts;
    }

    /**
     * The counts from every section added together, which is what should
     * match the number of cards rendered.
     */
    public int getTotalResultCount() {

        int total = 0;

        for (Integer count : getSectionResultCounts()) {

            total += count;
        }

        return total;
    }

    /**
     * Section headings, so a count mismatch can name the sections it was
     * spread across.
     */
    @SuppressWarnings("unchecked")
    public List<String> getSectionHeadings() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll("
                        + "  '#resource-data .heading_text1')]"
                        + ".map(s => (s.textContent || '').trim());");

        return raw == null ? new ArrayList<String>() : (List<String>) raw;
    }

    public void waitForResultCountToChange(String previous) {

        new org.openqa.selenium.support.ui.WebDriverWait(
                driver, java.time.Duration.ofSeconds(30))
                .until(d -> {

                    List<WebElement> strip =
                            d.findElements(resultCountText);

                    return !strip.isEmpty()
                            && !normalise(strip.get(0).getText())
                                    .equals(previous);
                });
    }

    public int getCardCount() {
        return driver.findElements(resourceCards).size();
    }

    public List<String> getCardTitles() {

        List<String> titles = new ArrayList<>();

        for (WebElement title : driver.findElements(cardTitles)) {

            titles.add(normalise(title.getText()));
        }

        return titles;
    }

    /**
     * Label, link, target and image for every card currently listed.
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getCardDetails() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll("
                        + "  '#resource-data a.hover-card[href]')]"
                        + ".map(a => {"
                        + "  const h = a.querySelector('h3');"
                        + "  const img = a.querySelector('img.card-img-top');"
                        + "  return {"
                        + "    title: h ? (h.textContent || '').trim() : '',"
                        + "    href: a.getAttribute('href') || '',"
                        + "    target: a.getAttribute('target') || '',"
                        + "    img: img ? (img.getAttribute('src') || '') : ''"
                        + "  };"
                        + "});");

        return raw == null
                ? new ArrayList<Map<String, Object>>()
                : (List<Map<String, Object>>) raw;
    }

    public boolean allCardsOpenInNewTab() {

        for (Map<String, Object> card : getCardDetails()) {

            if (!"_blank".equals(String.valueOf(card.get("target")))) {

                return false;
            }
        }

        return true;
    }

    // =====================================================
    // Image health
    // =====================================================

    /**
     * Card images that failed to load, read the way the browser sees
     * them. A naturalWidth of zero on an image that finished loading is
     * the broken placeholder a visitor would see.
     */
    @SuppressWarnings("unchecked")
    public List<String> getBrokenCardImages() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll("
                        + "  '#resource-data img.card-img-top')]"
                        + ".filter(i => i.complete && i.naturalWidth === 0)"
                        + ".map(i => i.getAttribute('src') || '');");

        return raw == null ? new ArrayList<String>() : (List<String>) raw;
    }

    public void waitForImagesToSettle() {

        new org.openqa.selenium.support.ui.WebDriverWait(
                driver, java.time.Duration.ofSeconds(20))
                .until(d -> {

                    Object pending = ((JavascriptExecutor) d).executeScript(
                            "return [...document.querySelectorAll("
                                    + "  '#resource-data img.card-img-top')]"
                                    + ".filter(i => !i.complete).length;");

                    return pending != null
                            && ((Number) pending).intValue() == 0;
                });
    }

    public int getCardImageCount() {
        return driver.findElements(cardImages).size();
    }

    // =====================================================
    // Opening cards in their new tab
    // =====================================================

    public String openCard(int index) {

        parentWindow = driver.getWindowHandle();

        List<WebElement> cards = driver.findElements(resourceCards);

        WebElement card = cards.get(index);

        ScrollUtils.scrollToElement(driver, card);

        ActionUtils.safeClick(driver,
                WaitUtils.waitForClickable(driver, card));

        WaitUtils.waitForNumberOfWindows(driver, 2);

        for (String handle : driver.getWindowHandles()) {

            if (!handle.equals(parentWindow)) {

                driver.switchTo().window(handle);

                break;
            }
        }

        return parentWindow;
    }

    public void closeCardAndReturn(String parentHandle) {

        driver.close();

        driver.switchTo().window(parentHandle);
    }

    public int getWindowCount() {
        return driver.getWindowHandles().size();
    }

    /**
     * What a detail page is actually showing : whether real content
     * rendered, whether it embeds a document, and any broken images.
     */
    public Map<String, Object> inspectOpenDetailPage() {

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("url", driver.getCurrentUrl());

        result.put("title", driver.getTitle());

        result.put("host", getCurrentHost());

        // A card can lead somewhere we do not own, so say which. A third
        // party page renders on its own schedule and its imagery is not
        // ours to judge, so the caller should check far less on those.
        result.put("external", !isSameOrigin());

        Object hasContent = ((JavascriptExecutor) driver).executeScript(
                "return (document.body.innerText || '').trim().length > 100;");

        result.put("hasContent", Boolean.TRUE.equals(hasContent));

        // A document may be embedded, linked, or rendered in a viewer, so
        // look for all three rather than assuming one shape.
        Object document = ((JavascriptExecutor) driver).executeScript(
                "const embedded = document.querySelector("
                        + "  'iframe[src*=\".pdf\"], embed[src*=\".pdf\"],"
                        + "   object[data*=\".pdf\"], canvas.pdf-canvas');"
                        + "const linked = [...document.querySelectorAll('a[href]')]"
                        + "  .filter(a => (a.getAttribute('href') || '')"
                        + "    .toLowerCase().indexOf('.pdf') >= 0);"
                        + "return {"
                        + "  embedded: embedded !== null,"
                        + "  linkCount: linked.length,"
                        + "  firstLink: linked.length ?"
                        + "    linked[0].getAttribute('href') : ''"
                        + "};");

        result.put("document", document);

        Object broken = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('img')]"
                        + ".filter(i => i.complete && i.naturalWidth === 0"
                        + "        && (i.getAttribute('src') || '') !== '')"
                        + ".map(i => i.getAttribute('src'));");

        result.put("brokenImages", broken);

        return result;
    }

    /**
     * Loads URLs in the browser and reports which fail. Kept to a small
     * number of parallel requests, because firing many at once makes the
     * server drop connections and a dropped request is indistinguishable
     * from a missing file.
     */
    @SuppressWarnings("unchecked")
    public List<String> probeUrls(List<String> urls, int concurrency) {

        List<String> failed = new ArrayList<>();

        if (urls.isEmpty()) {

            return failed;
        }

        driver.manage().timeouts()
                .scriptTimeout(java.time.Duration.ofSeconds(180));

        String script =
                "const done = arguments[arguments.length - 1];"
                        + "const urls = arguments[0];"
                        + "const limit = arguments[1];"
                        + "const load = (u) => new Promise(res => {"
                        + "  if (!u) { res({u: u, ok: false}); return; }"
                        + "  const img = new Image();"
                        + "  const t = setTimeout("
                        + "    () => res({u: u, ok: false}), 20000);"
                        + "  img.onload = () => {"
                        + "    clearTimeout(t);"
                        + "    res({u: u, ok: img.naturalWidth > 0});"
                        + "  };"
                        + "  img.onerror = () => {"
                        + "    clearTimeout(t); res({u: u, ok: false});"
                        + "  };"
                        + "  img.src = u;"
                        + "});"
                        + "(async () => {"
                        + "  const out = [];"
                        + "  for (let i = 0; i < urls.length; i += limit) {"
                        + "    const wave = urls.slice(i, i + limit);"
                        + "    out.push(...await Promise.all(wave.map(load)));"
                        + "    await new Promise(r => setTimeout(r, 120));"
                        + "  }"
                        + "  done(out);"
                        + "})();";

        Object raw = ((JavascriptExecutor) driver)
                .executeAsyncScript(script, urls, concurrency);

        if (raw == null) {

            return failed;
        }

        for (Map<String, Object> row : (List<Map<String, Object>>) raw) {

            if (!Boolean.TRUE.equals(row.get("ok"))) {

                failed.add(String.valueOf(row.get("u")));
            }
        }

        return failed;
    }

    public String toAbsolute(String href) {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return new URL(arguments[0], document.baseURI).href;", href);

        return raw == null ? href : raw.toString();
    }
}