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
 * Page object for ./best-practice-explore, the catalogue reached from the
 * Explore All Best Practices button on the landing page.
 *
 * Roughly 8,025 practices are listed 16 to a page, which is about 500
 * pages. Opening every detail page would mean thousands of page loads, so
 * image health is instead read straight from the DOM of each listing
 * page. A browser reports naturalWidth of zero for an image that finished
 * loading but failed, which is the same signal a person gets from seeing
 * a broken placeholder, and one script call covers all sixteen cards.
 */
public class BestPracticeExplorePage {

    WebDriver driver;

    public BestPracticeExplorePage(WebDriver driver) {
        this.driver = driver;
    }

    // =====================================================
    // Locators
    // =====================================================

    private By searchInput =
            By.id("main_search");

    private By resultCountText =
            By.xpath("//span[contains(normalize-space(),'Showing')"
                    + " and contains(normalize-space(),'Best practices')]");

    private By resultCards =
            By.cssSelector("div[bp-id]");

    private By cardLinks =
            By.cssSelector("div[bp-id] a[href*='best-practice-detail']");

    private By cardImages =
            By.cssSelector("div[bp-id] img.card-img-top");

    private By clearFiltersButton =
            By.id("clear_filters");

    private By noResultBlock =
            By.cssSelector(".no-result, #no-result");

    private By pagination =
            By.cssSelector("ul.pagination");

    private By prevButton =
            By.id("prev");

    private By nextButton =
            By.id("next");

    private By activePageButton =
            By.cssSelector("ul.pagination li.page-item.active button.page-link");

    private By pageButton(int page) {
        return By.cssSelector(
                "ul.pagination button.page-link[data-page='" + page + "']");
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
    // Page state
    // =====================================================

    public boolean isSearchInputDisplayed() {
        return isDisplayed(searchInput);
    }

    public String getSearchPlaceholder() {

        String placeholder =
                visible(searchInput).getDomAttribute("placeholder");

        return placeholder == null ? "" : placeholder;
    }

    public boolean isResultCountDisplayed() {
        return isPresent(resultCountText);
    }

    public String getResultCountText() {
        return normalise(visible(resultCountText).getText());
    }

    /**
     * The total from the "Showing 1 to 16 out of 8,025 Best practices"
     * strip. Digit grouping is stripped so the value can be compared.
     */
    public int getTotalResultCount() {

        String text = getResultCountText().replace(",", "");

        java.util.regex.Matcher matcher =
                java.util.regex.Pattern
                        .compile("out of\\s*(\\d+)")
                        .matcher(text);

        return matcher.find() ? Integer.parseInt(matcher.group(1)) : -1;
    }

    public int getCardCount() {
        return driver.findElements(resultCards).size();
    }

    public boolean hasResults() {
        return getCardCount() > 0;
    }

    public boolean isNoResultShown() {

        List<WebElement> found = driver.findElements(noResultBlock);

        return !found.isEmpty() && found.get(0).isDisplayed();
    }

    public boolean isClearFiltersDisplayed() {
        return isPresent(clearFiltersButton);
    }

    public void clickClearFilters() {
        clickThrough(clearFiltersButton);
    }

    // =====================================================
    // Search
    // =====================================================

    public void enterSearch(String keyword) {

        WebElement input = visible(searchInput);

        input.clear();

        input.sendKeys(keyword);
    }

    public void submitSearch(String keyword) {

        enterSearch(keyword);

        visible(searchInput).sendKeys(org.openqa.selenium.Keys.ENTER);
    }

    public String getSearchValue() {
        return visible(searchInput).getDomProperty("value");
    }

    /**
     * Search is asynchronous, so wait for the result strip to stop
     * reporting the previous total before reading anything.
     */
    public void waitForResultsToChange(String previousCountText) {

        new org.openqa.selenium.support.ui.WebDriverWait(
                driver, java.time.Duration.ofSeconds(30))
                .until(d -> {

                    List<WebElement> strip =
                            d.findElements(resultCountText);

                    if (strip.isEmpty()) {

                        return false;
                    }

                    return !normalise(strip.get(0).getText())
                            .equals(previousCountText);
                });
    }

    public List<String> getCardTitles() {

        List<String> titles = new ArrayList<>();

        for (WebElement card : driver.findElements(
                By.cssSelector("div[bp-id] h5"))) {

            titles.add(normalise(card.getText()));
        }

        return titles;
    }

    // =====================================================
    // Pagination
    // =====================================================

    public boolean isPaginationDisplayed() {
        return isDisplayed(pagination);
    }

    public int getCurrentPage() {

        List<WebElement> active = driver.findElements(activePageButton);

        if (active.isEmpty()) {

            return -1;
        }

        String label = normalise(active.get(0).getText());

        return label.isEmpty() ? -1 : Integer.parseInt(label);
    }

    /**
     * Total pages implied by the result total. The listing shows 16 cards
     * per page, so this is used to bound a full sweep.
     */
    public int getTotalPages(int pageSize) {

        int total = getTotalResultCount();

        if (total <= 0) {

            return 0;
        }

        return (total + pageSize - 1) / pageSize;
    }

    public boolean isPrevEnabled() {
        return isPresent(prevButton)
                && driver.findElement(prevButton).isEnabled();
    }

    public boolean isNextEnabled() {
        return isPresent(nextButton)
                && driver.findElement(nextButton).isEnabled();
    }

    public boolean isPrevDisabledOnFirstPage() {

        List<WebElement> items = driver.findElements(
                By.xpath("//button[@id='prev']/parent::li"));

        if (items.isEmpty()) {

            return false;
        }

        String classes = items.get(0).getDomAttribute("class");

        return classes != null && classes.contains("disabled");
    }

    public void clickNext() {
        clickThrough(nextButton);
    }

    public void clickPrev() {
        clickThrough(prevButton);
    }

    public void goToPage(int page) {
        clickThrough(pageButton(page));
    }

    /**
     * Jumps straight to a page rather than walking to it.
     *
     * The listing keeps its state in the URL hash, so setting the page
     * there and letting the application re-read it is far cheaper than
     * pressing Next five hundred times. Returns false if the jump does
     * not land, so a caller can fall back to walking.
     */
    public boolean jumpToPage(int target) {

        String current = driver.getCurrentUrl();

        String base = current.contains("#")
                ? current.substring(0, current.indexOf('#'))
                : current;

        driver.get(base + "#?page=" + target);

        // A hash change does not reload the document, so nudge the
        // application to re-read it.
        ((JavascriptExecutor) driver).executeScript(
                "window.dispatchEvent(new HashChangeEvent('hashchange'));");

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(20))
                    .until(d -> getCurrentPage() == target);

            return true;

        } catch (org.openqa.selenium.TimeoutException e) {

            return false;
        }
    }

    /**
     * Reaches the last page, preferring a direct jump and falling back to
     * pressing Next when the application ignores the hash.
     */
    public boolean goToLastPage(int lastPage) {

        if (jumpToPage(lastPage)) {

            return true;
        }

        System.out.println("   page jump not supported, walking to page "
                + lastPage);

        int guard = 0;

        while (getCurrentPage() < lastPage && guard < lastPage + 5) {

            if (!goToNextPageSafely()) {

                break;
            }

            guard++;
        }

        return getCurrentPage() == lastPage;
    }

    /**
     * Card ids on the current page. Comparing these across a page change
     * proves the listing actually refreshed, which a page number alone
     * does not.
     */
    public List<String> getCardIds() {

        List<String> ids = new ArrayList<>();

        for (WebElement card : driver.findElements(resultCards)) {

            ids.add(card.getDomAttribute("bp-id"));
        }

        return ids;
    }

    public void waitForCardsToChange(List<String> previousIds) {

        new org.openqa.selenium.support.ui.WebDriverWait(
                driver, java.time.Duration.ofSeconds(30))
                .until(d -> {

                    List<WebElement> cards = d.findElements(resultCards);

                    if (cards.isEmpty()) {

                        return false;
                    }

                    List<String> current = new ArrayList<>();

                    for (WebElement card : cards) {

                        current.add(card.getDomAttribute("bp-id"));
                    }

                    return !current.equals(previousIds);
                });
    }

    // =====================================================
    // Image health
    // =====================================================
    //
    // A browser sets naturalWidth to zero on an image that finished
    // loading but failed, which is exactly the broken placeholder a user
    // would see. Reading every card image in one script call keeps a full
    // sweep of the catalogue practical.

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getBrokenImagesOnPage() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll("
                        + "  'div[bp-id] img.card-img-top')]"
                        + ".filter(img => img.complete && img.naturalWidth === 0)"
                        + ".map(img => ({"
                        + "  id: img.closest('div[bp-id]')"
                        + "          .getAttribute('bp-id'),"
                        + "  src: img.getAttribute('src') || '',"
                        + "  title: (img.closest('div[bp-id]')"
                        + "             .querySelector('h5') || {}).textContent || ''"
                        + "}));");

        return raw == null
                ? new ArrayList<>()
                : (List<Map<String, Object>>) raw;
    }

    public int getCardImageCount() {
        return driver.findElements(cardImages).size();
    }

    /**
     * Images still in flight. A sweep should settle these before judging
     * anything broken, or a slow network reads as a defect.
     */
    public int getPendingImageCount() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll("
                        + "  'div[bp-id] img.card-img-top')]"
                        + ".filter(img => !img.complete).length;");

        return raw == null ? 0 : ((Number) raw).intValue();
    }

    public void waitForImagesToSettle() {

        new org.openqa.selenium.support.ui.WebDriverWait(
                driver, java.time.Duration.ofSeconds(20))
                .until(d -> getPendingImageCount() == 0);
    }

    /**
     * Walks the catalogue from the current page and collects every broken
     * card image found, keyed by practice id.
     *
     * maxPages bounds the sweep. The full catalogue is around 500 pages,
     * so an unbounded run is a long job rather than a quick check, and a
     * caller should choose the depth deliberately.
     */
    public Map<String, String> sweepForBrokenImages(int maxPages) {

        Map<String, String> broken = new LinkedHashMap<>();

        for (int page = 1; page <= maxPages; page++) {

            waitForImagesToSettle();

            for (Map<String, Object> image : getBrokenImagesOnPage()) {

                broken.put(
                        String.valueOf(image.get("id")),
                        "page " + getCurrentPage()
                                + " | " + normalise(
                                        String.valueOf(image.get("title")))
                                + " | src " + image.get("src"));
            }

            if (page == maxPages || !isNextEnabled()) {

                break;
            }

            List<String> before = getCardIds();

            clickNext();

            waitForCardsToChange(before);
        }

        return broken;
    }

    // =====================================================
    // Filter panel
    // =====================================================
    //
    // Six accordion sections. Each is keyed here by a short name, with
    // the collapse id, the search box id, the class on each parent row,
    // and the id prefixes for parent and child checkboxes.
    //
    //   loi     Level of Implementation   (no children)
    //   state   States / Districts        (districts as children)
    //   sector  Sectors / Sub Sectors     (sub sectors as children)
    //   cct     Cross-cutting Themes      (no children)
    //   content Content Type              (no children)
    //   cst     Case Study Type           (no children, no search box)

    public static final String F_LOI     = "loi";
    public static final String F_STATE   = "state";
    public static final String F_SECTOR  = "sector";
    public static final String F_CCT     = "cct";
    public static final String F_CONTENT = "content";
    public static final String F_CST     = "cst";

    private static final Map<String, String[]> FILTERS = new LinkedHashMap<>();

    static {
        // { collapse id, search input id, parent row class, parent input prefix }
        FILTERS.put(F_LOI, new String[] {
                "collapseloi", "searchFilter_loi",
                "loi_parent", "loi_inputs_flexCheckDefault_" });

        FILTERS.put(F_STATE, new String[] {
                "collapseOne", "searchFilter_state",
                "state_parents", "state_inputs_flexCheckDefault_" });

        FILTERS.put(F_SECTOR, new String[] {
                "collapseSector", "searchFilter_sector",
                "sector_parents", "sector_inputs_flexCheckDefault_" });

        FILTERS.put(F_CCT, new String[] {
                "collapsecct", "searchFilter_cct",
                "cct_parent", "cct_inputs_flexCheckDefault_" });

        FILTERS.put(F_CONTENT, new String[] {
                "collapsecontent", "searchFilter_format",
                "format_parent", "content_inputs_flexCheckDefault_" });

        FILTERS.put(F_CST, new String[] {
                "collapsecst", null,
                "case_study_parent", "case_study_inputs_flexCheckDefault" });
    }

    private String collapseId(String filter) {
        return FILTERS.get(filter)[0];
    }

    private String searchId(String filter) {
        return FILTERS.get(filter)[1];
    }

    private String parentRowClass(String filter) {
        return FILTERS.get(filter)[2];
    }

    private By filterToggle(String filter) {
        return By.cssSelector(
                "button[data-bs-target='#" + collapseId(filter) + "']");
    }

    private By filterBody(String filter) {
        return By.id(collapseId(filter));
    }

    private By filterSearchBox(String filter) {
        return By.id(searchId(filter));
    }

    private By filterNoResult(String filter) {
        return By.cssSelector("." + parentRowClass(filter) + "-no-result");
    }

    private By parentRows(String filter) {
        return By.cssSelector("div." + parentRowClass(filter));
    }

    private By parentCheckboxes(String filter) {
        return By.cssSelector(
                "div." + parentRowClass(filter) + " > input[type='checkbox']");
    }

    private By parentCheckbox(String filter, String value) {
        return By.cssSelector("div." + parentRowClass(filter)
                + " > input[type='checkbox'][value=\"" + value + "\"]");
    }

    private By childCheckbox(String value) {
        return By.cssSelector("input[type='checkbox'][value=\"" + value + "\"]"
                + "[data-parent-state], input[type='checkbox']"
                + "[value=\"" + value + "\"][data-id]");
    }

    public boolean hasFilterSearchBox(String filter) {
        return searchId(filter) != null;
    }

    // =====================================================
    // Filter panel : accordion
    // =====================================================

    public boolean isFilterPanelDisplayed() {
        return isPresent(clearFiltersButton);
    }

    public boolean isFilterSectionExpanded(String filter) {

        List<WebElement> bodies = driver.findElements(filterBody(filter));

        if (bodies.isEmpty()) {

            return false;
        }

        String classes = bodies.get(0).getDomAttribute("class");

        return classes != null && classes.contains("show");
    }

    public void expandFilterSection(String filter) {

        if (!isFilterSectionExpanded(filter)) {

            clickThrough(filterToggle(filter));

            WaitUtils.waitForFirstVisible(driver, filterBody(filter));
        }
    }

    public void collapseFilterSection(String filter) {

        if (isFilterSectionExpanded(filter)) {

            clickThrough(filterToggle(filter));
        }
    }

    public boolean isFilterSectionPresent(String filter) {
        return isPresent(filterToggle(filter));
    }

    // =====================================================
    // Filter panel : per section search
    // =====================================================

    public int getVisibleParentOptionCount(String filter) {
        return allVisible(parentRows(filter)).size();
    }

    public List<String> getVisibleParentOptionValues(String filter) {

        List<String> values = new ArrayList<>();

        for (WebElement row : allVisible(parentRows(filter))) {

            String value = row.getDomAttribute("value");

            values.add(value == null ? normalise(row.getText()) : value);
        }

        return values;
    }

    public void searchWithinFilter(String filter, String keyword) {

        WebElement box = visible(filterSearchBox(filter));

        box.clear();

        box.sendKeys(keyword);
    }

    public void clearFilterSearch(String filter) {

        WebElement box = visible(filterSearchBox(filter));

        box.clear();

        box.sendKeys(org.openqa.selenium.Keys.BACK_SPACE);
    }

    public String getFilterSearchPlaceholder(String filter) {

        String placeholder =
                visible(filterSearchBox(filter)).getDomAttribute("placeholder");

        return placeholder == null ? "" : placeholder;
    }

    public boolean isFilterNoResultShown(String filter) {

        List<WebElement> found = driver.findElements(filterNoResult(filter));

        return !found.isEmpty() && found.get(0).isDisplayed();
    }

    public void waitForParentOptionCountToChange(String filter, int previous) {

        new org.openqa.selenium.support.ui.WebDriverWait(
                driver, java.time.Duration.ofSeconds(15))
                .until(d -> getVisibleParentOptionCount(filter) != previous);
    }

    // =====================================================
    // Filter panel : checkboxes
    // =====================================================

    public int getParentCheckboxCount(String filter) {
        return driver.findElements(parentCheckboxes(filter)).size();
    }

    public boolean isParentChecked(String filter, String value) {

        List<WebElement> found =
                driver.findElements(parentCheckbox(filter, value));

        return !found.isEmpty() && found.get(0).isSelected();
    }

    /**
     * Checkboxes are styled, so the real input can be overlapped by its
     * label. safeClick falls back to a scripted click, which reaches the
     * input itself rather than whatever is painted on top of it.
     */
    public void checkParent(String filter, String value) {

        if (!isParentChecked(filter, value)) {

            clickThrough(parentCheckbox(filter, value));
        }
    }

    public void uncheckParent(String filter, String value) {

        if (isParentChecked(filter, value)) {

            clickThrough(parentCheckbox(filter, value));
        }
    }

    public void toggleParent(String filter, String value) {
        clickThrough(parentCheckbox(filter, value));
    }

    public boolean isChildChecked(String value) {

        List<WebElement> found = driver.findElements(childCheckbox(value));

        return !found.isEmpty() && found.get(0).isSelected();
    }

    public void checkChild(String value) {

        if (!isChildChecked(value)) {

            clickThrough(childCheckbox(value));
        }
    }

    public void uncheckChild(String value) {

        if (isChildChecked(value)) {

            clickThrough(childCheckbox(value));
        }
    }

    /**
     * Opens the child list under a parent. The label carries the collapse
     * toggle, not the checkbox, so expanding must not click the input or
     * the filter would be applied as a side effect.
     */
    public void expandParent(String filter, String parentValue) {

        WebElement label = visible(By.xpath(
                "//div[contains(@class,'" + parentRowClass(filter) + "')]"
                        + "[@value=\"" + parentValue + "\"]//label"));

        ActionUtils.safeClick(driver,
                WaitUtils.waitForClickable(driver, label));
    }

    public int getCheckedCount() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return document.querySelectorAll("
                        + "  '.filter-section input[type=checkbox]:checked').length;");

        return raw == null ? 0 : ((Number) raw).intValue();
    }

    @SuppressWarnings("unchecked")
    public List<String> getCheckedValues() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll("
                        + "  '.filter-section input[type=checkbox]:checked')]"
                        + ".map(c => c.getAttribute('value') || '');");

        return raw == null ? new ArrayList<>() : (List<String>) raw;
    }

    public void waitForCheckedCountToBe(int expected) {

        new org.openqa.selenium.support.ui.WebDriverWait(
                driver, java.time.Duration.ofSeconds(15))
                .until(d -> getCheckedCount() == expected);
    }

    // =====================================================
    // Filter panel : clear all
    // =====================================================

    public void clearAllFilters() {

        clickThrough(clearFiltersButton);
    }

    public String getClearAllLabel() {
        return normalise(visible(clearFiltersButton).getText());
    }

    // =====================================================
    // Result cards : field values
    // =====================================================
    //
    // Each card names its state and district in spans keyed by practice
    // id, so a filtered result set can be checked against what was ticked
    // rather than only against a changed total.

    @SuppressWarnings("unchecked")
    public List<String> getCardStates() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('div[bp-id]')]"
                        + ".map(c => {"
                        + "  const s = c.querySelector("
                        + "    'span[translate-tag-bp$=\"_state\"]');"
                        + "  return s ? s.textContent.trim() : '';"
                        + "});");

        return raw == null ? new ArrayList<>() : (List<String>) raw;
    }

    @SuppressWarnings("unchecked")
    public List<String> getCardDistricts() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('div[bp-id]')]"
                        + ".map(c => {"
                        + "  const s = c.querySelector("
                        + "    'span[translate-tag-bp$=\"_district\"]');"
                        + "  return s ? s.textContent.trim() : '';"
                        + "});");

        return raw == null ? new ArrayList<>() : (List<String>) raw;
    }

    @SuppressWarnings("unchecked")
    public List<String> getCardSectors() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('div[bp-id]')]"
                        + ".map(c => {"
                        + "  const s = c.querySelector('.card-body span');"
                        + "  return s ? s.textContent.trim() : '';"
                        + "});");

        return raw == null ? new ArrayList<>() : (List<String>) raw;
    }

    // =====================================================
    // Fast catalogue sweep
    // =====================================================
    //
    // Opening each practice in its own tab means roughly 8,000 page loads
    // and several hours. Two cheaper steps replace it:
    //
    //   1. Walk the listing pages and read every card's id, name, detail
    //      link and image source straight out of the DOM.
    //   2. Ask the browser to load those image URLs in parallel through
    //      the Image constructor, which reports success or failure per
    //      URL without rendering a page.
    //
    // The second step is what a broken image actually is, so the answer
    // is the same as opening every card, and a full catalogue sweep drops
    // from hours to minutes.

    /**
     * One card as read from a listing page.
     */
    public static class CardInfo {

        public final String id;
        public final String name;
        public final String detailHref;
        public final String imageSrc;
        public final int page;

        CardInfo(String id, String name,
                 String detailHref, String imageSrc, int page) {

            this.id = id;
            this.name = name;
            this.detailHref = detailHref;
            this.imageSrc = imageSrc;
            this.page = page;
        }

        @Override
        public String toString() {
            return "id " + id + " | " + name + " | " + imageSrc;
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> readCardsOnPage() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('div[bp-id]')]"
                        + ".map(c => {"
                        + "  const img = c.querySelector('img.card-img-top');"
                        + "  const h = c.querySelector('h5');"
                        + "  const a = c.querySelector('a[href]');"
                        + "  return {"
                        + "    id: c.getAttribute('bp-id') || '',"
                        + "    name: h ? (h.getAttribute('title')"
                        + "               || h.textContent || '').trim() : '',"
                        + "    href: a ? a.getAttribute('href') : '',"
                        + "    src: img ? (img.getAttribute('src') || '') : ''"
                        + "  };"
                        + "});");

        return raw == null
                ? new ArrayList<>()
                : (List<Map<String, Object>>) raw;
    }

    /**
     * Advances one listing page.
     *
     * The click and the wait have to be separated. An earlier version
     * retried the whole operation when the listing re-rendered mid check,
     * which re-clicked a Next that had already worked and skipped pages,
     * so a single call could jump from page one to page four. The page
     * number is therefore read first, the click is issued once, and the
     * only thing retried is reading the result.
     */
    /**
     * Why the last page advance stopped, so a sweep that ends early can
     * say what happened rather than looking like it reached the end.
     */
    private String lastStopReason = "";

    public String getLastStopReason() {
        return lastStopReason;
    }

    /**
     * Advances one listing page.
     *
     * Progress is judged by the cards changing, not only by the page
     * number. On a catalogue of several hundred pages the numbered
     * control shows a shifting window rather than every page, and the
     * active indicator does not always track in a way a wait can follow.
     * A sweep that watched only that number stopped after fourteen pages
     * on a 476 page catalogue and reported no error, because the wait
     * expired and the loop read that as the end of the listing.
     *
     * The card ids are the honest signal: if they changed, the listing
     * moved, whatever the pagination widget says about itself.
     */
    public boolean goToNextPageSafely() {

        int pageBefore = getCurrentPage();

        List<String> idsBefore = getCardIds();

        List<WebElement> buttons = driver.findElements(nextButton);

        if (buttons.isEmpty()) {

            lastStopReason = "Next button is not present";

            return false;
        }

        if (!buttons.get(0).isEnabled()) {

            lastStopReason = "Next button is disabled, page "
                    + pageBefore;

            return false;
        }

        try {

            WebElement button = buttons.get(0);

            ScrollUtils.scrollToElement(driver, button);

            ActionUtils.safeClick(driver, button);

        } catch (org.openqa.selenium.StaleElementReferenceException e) {

            // The control went stale as the listing re-rendered. Nothing
            // has advanced yet, so re-find and click once.
            List<WebElement> retry = driver.findElements(nextButton);

            if (retry.isEmpty() || !retry.get(0).isEnabled()) {

                lastStopReason = "Next button vanished while clicking it";

                return false;
            }

            ActionUtils.safeClick(driver, retry.get(0));
        }

        boolean moved = waitForListingToAdvance(idsBefore, pageBefore);

        if (!moved) {

            lastStopReason = "Listing did not change within 45s of"
                    + " clicking Next on page " + pageBefore
                    + " (page indicator now " + getCurrentPage() + ")";
        }

        return moved;
    }

    /**
     * Waits for either the cards or the page number to change.
     *
     * Either is enough. The cards changing proves the listing moved even
     * if the pagination widget reports itself oddly, and the number
     * changing covers the case where a page happens to repeat a card.
     */
    private boolean waitForListingToAdvance(List<String> idsBefore,
                                            int pageBefore) {

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(45))
                    .ignoring(org.openqa.selenium
                            .StaleElementReferenceException.class)
                    .until(d -> {

                        try {

                            List<String> now = getCardIds();

                            if (!now.isEmpty() && !now.equals(idsBefore)) {

                                return true;
                            }

                            int page = getCurrentPage();

                            return page > 0 && page != pageBefore;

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

    /**
     * Walks listing pages collecting every card. maxPages of zero or less
     * means walk to the end.
     */
    /**
     * Walks listing pages collecting every card.
     *
     * maxPages of zero or less means walk until Next stops working, which
     * is how a full catalogue sweep is requested. The walk is capped at
     * safetyCap pages regardless, so a pagination control that never
     * disables cannot spin forever.
     *
     * Progress is printed every ten pages. A full sweep is a long job and
     * a silent console is indistinguishable from a hung one.
     */
    public List<CardInfo> collectAllCards(int maxPages, int safetyCap) {

        List<CardInfo> collected = new ArrayList<>();

        // The Next button is not disabled on the final page, so clicking
        // it advances the counter to a page that does not exist and the
        // sweep then waits out a full timeout for content that never
        // arrives. Work out the last real page from the result total and
        // stop there instead of relying on the control to say so.
        int lastPage = getTotalPages(16);

        int walked = 0;

        int lastPageSeen = -1;

        while (true) {

            WaitUtils.waitForFirstVisible(driver, resultCards);

            // Prefer what the control reports, but fall back to the
            // number of pages walked when the indicator cannot be read,
            // so collected cards are still labelled with something
            // meaningful.
            int reported = getCurrentPage();

            int actualPage = reported > 0 ? reported : walked + 1;

            for (Map<String, Object> row : readCardsOnPage()) {

                collected.add(new CardInfo(
                        String.valueOf(row.get("id")),
                        normalise(String.valueOf(row.get("name"))),
                        String.valueOf(row.get("href")),
                        String.valueOf(row.get("src")),
                        actualPage));
            }

            walked++;

            if (walked % 10 == 0) {

                System.out.println("   swept " + walked + " pages, page "
                        + actualPage + ", " + collected.size() + " cards");
            }

            if (maxPages > 0 && walked >= maxPages) {

                break;
            }

            if (walked >= safetyCap) {

                System.out.println("   stopping at the safety cap of "
                        + safetyCap + " pages");

                break;
            }

            // Reached the last page the result total allows for. Do not
            // click Next again, since the control would let us.
            if (lastPage > 0 && actualPage >= lastPage) {

                System.out.println("   reached the final page, " + lastPage);

                break;
            }

            // A page number that refuses to move can mean the control is
            // no longer advancing, but on a long catalogue the indicator
            // is not always reliable, so this only stops the walk when
            // the cards also failed to change.
            if (actualPage > 0 && actualPage == lastPageSeen) {

                lastStopReason = "Page indicator stuck at " + actualPage;

                break;
            }

            lastPageSeen = actualPage;

            if (!goToNextPageSafely()) {

                System.out.println("   sweep stopped after " + walked
                        + " pages : " + lastStopReason);

                break;
            }
        }

        return collected;
    }

    public List<CardInfo> collectAllCards(int maxPages) {
        return collectAllCards(maxPages, 2000);
    }

    /**
     * How many listing pages the sweep actually read, derived from the
     * distinct page numbers in the collected cards. A gap between this
     * and the catalogue size means pages were skipped or the walk
     * stopped early.
     */
    public int countDistinctPages(List<CardInfo> cards) {

        java.util.Set<Integer> seen = new java.util.HashSet<>();

        for (CardInfo card : cards) {

            seen.add(card.page);
        }

        return seen.size();
    }

    /**
     * Distinct practice ids among the collected cards. Comparing this
     * with the catalogue total is what proves a sweep was complete.
     */
    public int countDistinctIds(List<CardInfo> cards) {

        java.util.Set<String> seen = new java.util.HashSet<>();

        for (CardInfo card : cards) {

            seen.add(card.id);
        }

        return seen.size();
    }

    /**
     * Loads image URLs in the browser and reports which fail.
     *
     * Concurrency matters more than it looks. Firing a hundred and fifty
     * image loads at once makes the server drop connections, and a
     * dropped request fires onerror exactly like a missing file, so an
     * over eager probe reports most of a healthy catalogue as broken.
     * Requests are therefore issued in small waves.
     *
     * Anything that fails here is a candidate only. Call reverify on the
     * results before reporting them.
     */
    @SuppressWarnings("unchecked")
    public List<String> probeImageUrls(List<String> urls,
                                       int batchSize,
                                       int concurrency) {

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
                        + "const timeoutMs = arguments[2];"
                        + "const load = (u) => new Promise(res => {"
                        + "  if (!u) { res({u: u, ok: false, why: 'empty'}); return; }"
                        + "  const img = new Image();"
                        + "  const timer = setTimeout(() => {"
                        + "    img.src = '';"
                        + "    res({u: u, ok: false, why: 'timeout'});"
                        + "  }, timeoutMs);"
                        + "  img.onload = () => {"
                        + "    clearTimeout(timer);"
                        + "    res({u: u, ok: img.naturalWidth > 0,"
                        + "         why: img.naturalWidth > 0 ? '' : 'zero-width'});"
                        + "  };"
                        + "  img.onerror = () => {"
                        + "    clearTimeout(timer);"
                        + "    res({u: u, ok: false, why: 'error'});"
                        + "  };"
                        + "  img.src = u;"
                        + "});"
                        + "(async () => {"
                        + "  const out = [];"
                        + "  for (let i = 0; i < urls.length; i += limit) {"
                        + "    const wave = urls.slice(i, i + limit);"
                        + "    const res = await Promise.all(wave.map(load));"
                        + "    out.push(...res);"
                        + "    await new Promise(r => setTimeout(r, 120));"
                        + "  }"
                        + "  done(out);"
                        + "})();";

        for (int start = 0; start < urls.size(); start += batchSize) {

            List<String> batch = urls.subList(
                    start, Math.min(start + batchSize, urls.size()));

            Object raw = ((JavascriptExecutor) driver).executeAsyncScript(
                    script, batch, concurrency, 20000);

            if (raw == null) {

                continue;
            }

            for (Map<String, Object> row : (List<Map<String, Object>>) raw) {

                if (!Boolean.TRUE.equals(row.get("ok"))) {

                    failed.add(String.valueOf(row.get("u")));
                }
            }
        }

        return failed;
    }

    /**
     * Re-checks candidate failures one at a time.
     *
     * A single sequential retry with a cache defeating query string
     * separates a genuinely missing image from one that lost a race
     * during the bulk pass. Each URL gets several attempts, and only a
     * URL that fails every one is reported as broken. The value in the
     * returned map is the reason the last attempt gave.
     */
    @SuppressWarnings("unchecked")
    public Map<String, String> reverifyBrokenUrls(List<String> candidates,
                                                  int attempts) {

        Map<String, String> confirmed = new LinkedHashMap<>();

        if (candidates.isEmpty()) {

            return confirmed;
        }

        driver.manage().timeouts()
                .scriptTimeout(java.time.Duration.ofSeconds(120));

        String script =
                "const done = arguments[arguments.length - 1];"
                        + "const url = arguments[0];"
                        + "const tries = arguments[1];"
                        + "const load = (u) => new Promise(res => {"
                        + "  const img = new Image();"
                        + "  const timer = setTimeout("
                        + "    () => res({ok: false, why: 'timeout'}), 25000);"
                        + "  img.onload = () => {"
                        + "    clearTimeout(timer);"
                        + "    res({ok: img.naturalWidth > 0,"
                        + "         why: img.naturalWidth > 0 ? '' : 'zero-width'});"
                        + "  };"
                        + "  img.onerror = () => {"
                        + "    clearTimeout(timer);"
                        + "    res({ok: false, why: 'error'});"
                        + "  };"
                        + "  img.src = u;"
                        + "});"
                        + "(async () => {"
                        + "  let last = 'error';"
                        + "  for (let i = 0; i < tries; i++) {"
                        + "    const bust = url + (url.indexOf('?') < 0 ? '?' : '&')"
                        + "               + 'retry=' + Date.now() + '_' + i;"
                        + "    const r = await load(bust);"
                        + "    if (r.ok) { done({ok: true, why: ''}); return; }"
                        + "    last = r.why;"
                        + "    await new Promise(x => setTimeout(x, 400));"
                        + "  }"
                        + "  done({ok: false, why: last});"
                        + "})();";

        for (String url : candidates) {

            Object raw = ((JavascriptExecutor) driver)
                    .executeAsyncScript(script, url, attempts);

            if (raw == null) {

                continue;
            }

            Map<String, Object> result = (Map<String, Object>) raw;

            if (!Boolean.TRUE.equals(result.get("ok"))) {

                confirmed.put(url,
                        "failed " + attempts + " attempts ("
                                + result.get("why") + ")");
            }
        }

        return confirmed;
    }

    /**
     * Convenience wrapper, kept so existing callers still compile. Probes
     * then re-verifies, returning only confirmed failures.
     */
    public List<String> findBrokenImageUrls(List<String> urls, int batchSize) {

        List<String> candidates = probeImageUrls(urls, batchSize, 12);

        return new ArrayList<>(reverifyBrokenUrls(candidates, 3).keySet());
    }

    /**
     * Reads the images a detail page would show, without navigating to
     * it. The detail pages are served from the same origin, so the
     * browser can fetch and parse them directly.
     *
     * If a detail page builds its imagery in script rather than in the
     * served markup this returns nothing for that page, which is why the
     * caller should treat an empty result as unknown rather than clean.
     */
    @SuppressWarnings("unchecked")
    public Map<String, List<String>> scanDetailPagesForImages(
            List<String> detailUrls, int batchSize) {

        Map<String, List<String>> found = new LinkedHashMap<>();

        if (detailUrls.isEmpty()) {

            return found;
        }

        driver.manage().timeouts()
                .scriptTimeout(java.time.Duration.ofSeconds(180));

        String script =
                "const done = arguments[arguments.length - 1];"
                        + "const urls = arguments[0];"
                        + "(async () => {"
                        + "  const out = [];"
                        + "  for (const u of urls) {"
                        + "    try {"
                        + "      const r = await fetch(u, "
                        + "        {credentials: 'same-origin'});"
                        + "      const t = await r.text();"
                        + "      const d = new DOMParser()"
                        + "        .parseFromString(t, 'text/html');"
                        + "      const imgs = [...d.querySelectorAll('img')]"
                        + "        .map(i => i.getAttribute('src'))"
                        + "        .filter(s => s && !s.startsWith('data:'));"
                        + "      out.push({u: u, imgs: imgs});"
                        + "    } catch (e) {"
                        + "      out.push({u: u, imgs: [], err: String(e)});"
                        + "    }"
                        + "  }"
                        + "  done(out);"
                        + "})();";

        for (int start = 0; start < detailUrls.size(); start += batchSize) {

            List<String> batch = detailUrls.subList(
                    start, Math.min(start + batchSize, detailUrls.size()));

            Object raw = ((JavascriptExecutor) driver)
                    .executeAsyncScript(script, batch);

            if (raw == null) {

                continue;
            }

            for (Map<String, Object> row : (List<Map<String, Object>>) raw) {

                found.put(String.valueOf(row.get("u")),
                        (List<String>) row.get("imgs"));
            }
        }

        return found;
    }

    /**
     * Resolves a possibly relative href against the current page, so the
     * collected links can be fetched or reported unambiguously.
     */
    public String toAbsolute(String href) {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return new URL(arguments[0], document.baseURI).href;", href);

        return raw == null ? href : raw.toString();
    }

    // =====================================================
    // Landing page : sub navigation and contribute
    // =====================================================
    //
    // These elements live on ./best-practice-landing rather than on the
    // explore page, but the same test class already visits the landing
    // page for its banner links, so they are kept together.

    private By contributeLink =
            By.cssSelector("a[href='./upload_feature']");

    private By subNavList =
            By.cssSelector("a.sub-header[data-redirect]");

    private By subNavByTarget(String target) {
        return By.cssSelector("a.sub-header[data-redirect='" + target + "']");
    }

    private By activeSubNav =
            By.cssSelector("a.sub-header.active[data-redirect]");

    public boolean isContributeLinkDisplayed() {
        return isDisplayed(contributeLink);
    }

    public String getContributeHref() {

        String href = visible(contributeLink).getDomAttribute("href");

        return href == null ? "" : href;
    }

    public void clickContribute() {
        clickThrough(contributeLink);
    }

    public int getSubNavCount() {
        return allVisible(subNavList).size();
    }

    public List<String> getSubNavTargets() {

        List<String> targets = new ArrayList<>();

        for (WebElement link : allVisible(subNavList)) {

            targets.add(link.getDomAttribute("data-redirect"));
        }

        return targets;
    }

    public boolean isSubNavDisplayed(String target) {
        return isDisplayed(subNavByTarget(target));
    }

    public String getSubNavText(String target) {
        return normalise(visible(subNavByTarget(target)).getText());
    }

    public String getSubNavOffset(String target) {
        return visible(subNavByTarget(target)).getDomAttribute("data-offset");
    }

    public void clickSubNav(String target) {
        clickThrough(subNavByTarget(target));
    }

    public String getActiveSubNavTarget() {

        List<WebElement> active = driver.findElements(activeSubNav);

        return active.isEmpty()
                ? null
                : active.get(0).getDomAttribute("data-redirect");
    }

    public boolean isSubNavActive(String target) {

        String classes =
                visible(subNavByTarget(target)).getDomAttribute("class");

        return classes != null && classes.contains("active");
    }

    /**
     * Whether a section is currently within the viewport. Scrolling is
     * animated, so the caller should wait for this rather than reading it
     * immediately after the click.
     */
    public boolean isSectionInViewport(String sectionId) {

        Object result = ((JavascriptExecutor) driver).executeScript(
                "const el = document.getElementById(arguments[0]);"
                        + "if (!el) return false;"
                        + "const r = el.getBoundingClientRect();"
                        + "return r.top < window.innerHeight && r.bottom > 0;",
                sectionId);

        return Boolean.TRUE.equals(result);
    }

    /**
     * How far the top of a section sits from the top of the viewport.
     * Near zero means the scroll landed on it.
     */
    public long getSectionOffsetFromTop(String sectionId) {

        Object result = ((JavascriptExecutor) driver).executeScript(
                "const el = document.getElementById(arguments[0]);"
                        + "if (!el) return 99999;"
                        + "return Math.round(el.getBoundingClientRect().top);",
                sectionId);

        return result == null ? 99999 : ((Number) result).longValue();
    }

    public long getScrollPosition() {

        Object result = ((JavascriptExecutor) driver).executeScript(
                "return Math.round(window.scrollY);");

        return result == null ? 0 : ((Number) result).longValue();
    }

    /**
     * Waits for the animated scroll to bring a section to rest near the
     * top of the viewport.
     */
    public void waitForSectionToSettle(String sectionId, long tolerance) {

        new org.openqa.selenium.support.ui.WebDriverWait(
                driver, java.time.Duration.ofSeconds(15))
                .until(d -> {

                    long top = getSectionOffsetFromTop(sectionId);

                    return top > -tolerance && top < tolerance;
                });
    }

    // =====================================================
    // Detail pages
    // =====================================================
    //
    // Cards open in a new tab, so opening one has to be paired with
    // closing it and switching back.

    public String getCardDetailHref(int index) {

        List<WebElement> links = driver.findElements(cardLinks);

        if (index >= links.size()) {

            return null;
        }

        return links.get(index).getDomAttribute("href");
    }

    public List<String> getAllDetailHrefs() {

        List<String> hrefs = new ArrayList<>();

        for (WebElement link : driver.findElements(cardLinks)) {

            hrefs.add(link.getDomAttribute("href"));
        }

        return hrefs;
    }

    public boolean allCardsOpenInNewTab() {

        for (WebElement link : driver.findElements(cardLinks)) {

            if (!"_blank".equals(link.getDomAttribute("target"))) {

                return false;
            }
        }

        return true;
    }

    /**
     * Opens a card in its new tab and returns the parent handle so the
     * caller can come back.
     */
    public String openCard(int index) {

        String parent = driver.getWindowHandle();

        List<WebElement> links = driver.findElements(cardLinks);

        WebElement link = links.get(index);

        ScrollUtils.scrollToElement(driver, link);

        ActionUtils.safeClick(driver,
                WaitUtils.waitForClickable(driver, link));

        WaitUtils.waitForNumberOfWindows(driver, 2);

        for (String handle : driver.getWindowHandles()) {

            if (!handle.equals(parent)) {

                driver.switchTo().window(handle);

                break;
            }
        }

        return parent;
    }

    public void closeCardAndReturn(String parentHandle) {

        driver.close();

        driver.switchTo().window(parentHandle);
    }

    /**
     * Broken images anywhere on the currently focused page, used once a
     * detail page has been opened.
     */
    @SuppressWarnings("unchecked")
    public List<String> getBrokenImagesOnCurrentPage() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('img')]"
                        + ".filter(img => img.complete"
                        + "        && img.naturalWidth === 0"
                        + "        && (img.getAttribute('src') || '') !== '')"
                        + ".map(img => img.getAttribute('src'));");

        return raw == null ? new ArrayList<>() : (List<String>) raw;
    }

    public boolean detailPageHasContent() {

        Object result = ((JavascriptExecutor) driver).executeScript(
                "return (document.body.innerText || '').trim().length > 100;");

        return Boolean.TRUE.equals(result);
    }
}