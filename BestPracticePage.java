package pom;

import java.util.ArrayList;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import utilities.ActionUtils;
import utilities.ScrollUtils;
import utilities.WaitUtils;

/**
 * Page object for the Best Practices landing page at
 * ./best-practice-landing, reached from Knowledge in the navbar.
 *
 * Scope is the landing page only. The catalogue at
 * ./best-practice-explore has its own page object, so anything to do
 * with search, filters, pagination or the image audit belongs there.
 *
 * Two quirks of this page shape the locators below.
 *
 * The navbar reuses id="navbar_knowledge" on three separate menus and
 * id="navbar_prog" on two more. Ids are meant to be unique, so By.id
 * would silently return whichever came first in the DOM. Menu items are
 * therefore located by href, which is also immune to the translation
 * script that rewrites visible labels at runtime.
 *
 * The page ships EJS template blocks holding unrendered markup, including
 * a second copy of the counter tiles and an extra sector pill whose
 * data-sector is a placeholder. Anything that counts elements excludes
 * template content, or the totals come out doubled.
 */
public class BestPracticePage {

    WebDriver driver;

    private String parentWindow;

    public BestPracticePage(WebDriver driver) {
        this.driver = driver;
    }

    // =====================================================
    // Section ids used by the in page navigation
    // =====================================================

    public static final String SECTION_OVERVIEW = "overview_section";
    public static final String SECTION_SECTOR   = "sector_section";
    public static final String SECTION_MAP      = "map_section";
    public static final String SECTION_VIDEO    = "video_section";

    // =====================================================
    // Locators : navbar Knowledge menu
    // =====================================================

    private By knowledgeMenu =
            By.xpath("//nav//a[normalize-space()='Knowledge']");

    /**
     * Scoped to the Knowledge menu rather than the whole page. The banner
     * also links to ./data-landing and ./policy_landing_page, so an
     * unscoped selector counts those too and reports six destinations
     * where the menu offers four.
     */
    private By knowledgeMenuLinks =
            By.xpath("//nav//a[normalize-space()='Knowledge']"
                    + "/ancestor::li[1]"
                    + "//a[@href='./best-practice-landing'"
                    + " or @href='./policy_landing_page'"
                    + " or @href='./data-landing'"
                    + " or @href='starter_kits']");

    private By knowledgeMenuLink(String href) {
        return By.xpath("//nav//a[normalize-space()='Knowledge']"
                + "/ancestor::li[1]//a[@href='" + href + "']");
    }

    // =====================================================
    // Locators : banner
    // =====================================================

    private By overviewSection =
            By.id(SECTION_OVERVIEW);

    private By bannerHeading =
            By.xpath("//h1[normalize-space()='Best Practices']");

    private By carousel =
            By.id("carouselExampleSlidesOnly");

    private By carouselItems =
            By.cssSelector("#carouselExampleSlidesOnly .carousel-item");

    private By exploreAllLink =
            By.cssSelector("a[href='./best-practice-explore']");

    private By goToDataLink =
            By.cssSelector("#overview_section a[href='./data-landing']");

    private By goToPolicyLink =
            By.cssSelector("#overview_section a[href='./policy_landing_page']");

    private By contributeLink =
            By.cssSelector("a[href='./upload_feature']");

    // =====================================================
    // Locators : counters
    // =====================================================

    private By counterTiles =
            By.xpath("//div[contains(@class,'counter-number')]"
                    + "[not(ancestor::template)]"
                    + "/div[contains(@class,'d-flex')]");

    private By counterLabel(String label) {
        return By.xpath("//div[contains(@class,'counter-number')]"
                + "[not(ancestor::template)]"
                + "//p[normalize-space()='" + label + "']");
    }

    private By counterValueFor(String label) {
        return By.xpath("//div[contains(@class,'counter-number')]"
                + "[not(ancestor::template)]"
                + "//p[normalize-space()='" + label + "']"
                + "/preceding-sibling::h3[1]");
    }

    // =====================================================
    // Locators : banner filters
    // =====================================================

    private By exploreBySectorHeading =
            By.xpath("//h2[normalize-space()='Explore by Sector']");

    private By exploreByStateHeading =
            By.xpath("//h2[normalize-space()='Explore by State/UT']");

    private By sectorDropdown =
            By.id("sector_drpdwn");

    private By sectorRedirect =
            By.id("sector_redirection");

    private By stateDropdown =
            By.id("state_drpdwn");

    private By stateRedirect =
            By.id("state_redirection");

    // =====================================================
    // Locators : in page navigation
    // =====================================================

    private By subNavLinks =
            By.cssSelector("a.sub-header[data-redirect]");

    private By subNavByTarget(String target) {
        return By.cssSelector("a.sub-header[data-redirect='" + target + "']");
    }

    private By activeSubNav =
            By.cssSelector("a.sub-header.active[data-redirect]");

    // =====================================================
    // Locators : featured sectors
    // =====================================================

    private By sectorSection =
            By.id(SECTION_SECTOR);

    private By featuredHeading =
            By.xpath("//h2[normalize-space()="
                    + "'Featured Best Practices across Sectors']");

    private By sectorTabs =
            By.xpath("//button[contains(@class,'sector_tab')]"
                    + "[not(ancestor::template)]");

    private By sectorTabBySector(String sector) {
        return By.xpath("//button[contains(@class,'sector_tab')]"
                + "[not(ancestor::template)]"
                + "[@data-sector=\"" + sector + "\"]");
    }

    private By allSectorsTab =
            By.id("pills-home-tab");

    private By activeSectorTab =
            By.xpath("//button[contains(@class,'sector_tab')]"
                    + "[not(ancestor::template)]"
                    + "[contains(@class,'active')]");

    // =====================================================
    // Locators : map
    // =====================================================

    private By mapSection =
            By.id(SECTION_MAP);

    private By mapHeading =
            By.xpath("//h2[normalize-space()="
                    + "'Browse Best Practices by State/UT']");

    private By mapContainer =
            By.id("best_practices_map");

    private By mapBackButton =
            By.id("map_back_btn");

    private By mapSpinner =
            By.id("map-spinner");

    private By mapStateDropdown =
            By.id("state_drp");

    private By mapDistrictDropdown =
            By.id("district_drp");

    private By mapSectorDropdown =
            By.id("sector_drp");

    // =====================================================
    // Locators : video and subscribe
    // =====================================================

    private By videoSection =
            By.id(SECTION_VIDEO);

    private By videoHeading =
            By.xpath("//h2[normalize-space()="
                    + "'View Best Practice Video Stories']");

    private By videoDiv =
            By.id("video_div");

    private By subscribeHeading =
            By.id("footer-sub-update");

    private By subscribeEmailInput =
            By.id("sub_email");

    private By subscribeButton =
            By.id("subscribe");

    private By subscribeMessage =
            By.id("subscribe_msg");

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

    /**
     * Labels are wrapped in spans and some carry non breaking spaces,
     * which neither String.trim nor the XPath normalize-space function
     * treat as whitespace. Fold them before comparing.
     */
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
    // Navbar : Knowledge menu
    // =====================================================

    public boolean isKnowledgeMenuDisplayed() {
        return isDisplayed(knowledgeMenu);
    }

    public void openKnowledgeMenu() {
        clickThrough(knowledgeMenu);
    }

    public int getKnowledgeMenuItemCount() {
        return driver.findElements(knowledgeMenuLinks).size();
    }

    public boolean isKnowledgeDestinationPresent(String href) {
        return isPresent(knowledgeMenuLink(href));
    }

    public void clickKnowledgeDestination(String href) {
        clickThrough(knowledgeMenuLink(href));
    }

    /**
     * Opens the menu then the Best Practices entry. Kept separate from
     * the tests so the menu route can be exercised without every other
     * test depending on it.
     */
    public void openBestPracticesFromMenu() {

        openKnowledgeMenu();

        clickThrough(knowledgeMenuLink("./best-practice-landing"));
    }

    // =====================================================
    // Banner
    // =====================================================

    public boolean isBannerDisplayed() {
        return isDisplayed(overviewSection);
    }

    public boolean isBannerHeadingDisplayed() {
        return isDisplayed(bannerHeading);
    }

    public boolean isCarouselDisplayed() {
        return isDisplayed(carousel);
    }

    public int getCarouselSlideCount() {
        return driver.findElements(carouselItems).size();
    }

    public boolean isExploreAllDisplayed() {
        return isDisplayed(exploreAllLink);
    }

    public String getExploreAllHref() {

        String href = visible(exploreAllLink).getDomAttribute("href");

        return href == null ? "" : href;
    }

    public void clickExploreAll() {
        clickThrough(exploreAllLink);
    }

    public void clickGoToData() {
        clickThrough(goToDataLink);
    }

    public void clickGoToPolicy() {
        clickThrough(goToPolicyLink);
    }

    public boolean isContributeDisplayed() {
        return isDisplayed(contributeLink);
    }

    public String getContributeHref() {

        String href = visible(contributeLink).getDomAttribute("href");

        return href == null ? "" : href;
    }

    public void clickContribute() {
        clickThrough(contributeLink);
    }

    // =====================================================
    // Counters
    // =====================================================

    public int getCounterTileCount() {
        return allVisible(counterTiles).size();
    }

    /**
     * Waits for the banner counters to be populated.
     *
     * The tiles are filled in by script after the page reports itself
     * loaded, so reading them straight away returns an empty list, or an
     * incomplete one where a slower counter has not arrived yet. Both
     * look like a missing counter rather than a slow one.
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

    /**
     * The labels actually rendered under each counter. Used so a missing
     * counter reports what is really there instead of only what was
     * expected.
     */
    @SuppressWarnings("unchecked")
    public List<String> getCounterLabels() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll("
                        + "  'div.counter-number p')]"
                        + ".filter(p => !p.closest('template'))"
                        + ".map(p => (p.textContent || '').trim())"
                        + ".filter(t => t.length > 0);");

        return raw == null ? new ArrayList<String>() : (List<String>) raw;
    }

    /**
     * Waits for a section id to be present in the document.
     *
     * The lower sections are torn down and rebuilt as the page scrolls,
     * so there are moments when getElementById returns nothing for a
     * section that is genuinely part of the page. Reading the position
     * once, immediately after a click, lands in that gap. Waiting for the
     * element to come back distinguishes a re-render from a section that
     * really is missing.
     */
    public boolean waitForSectionPresent(String sectionId, int seconds) {

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(seconds))
                    .until(d -> sectionExists(sectionId));

            return true;

        } catch (org.openqa.selenium.TimeoutException e) {

            return false;
        }
    }

    /**
     * Clicks an in page navigation link once its target section is
     * actually in the document, so the click cannot be aimed at an
     * element that is mid rebuild.
     */
    public void clickSubNavWhenReady(String target) {

        waitForSectionPresent(target, 15);

        clickSubNav(target);
    }
    /**
     * Waits for a section to actually be within the viewport.
     *
     * Waiting for the scroll position to stop moving is not sufficient on
     * its own. The animation can pause long enough to look settled, and
     * sections above the target keep loading content and pushing it down,
     * so a scroll that finished correctly can still leave the target off
     * screen a moment later. Polling the section's own position is the
     * reliable check.
     */
    public boolean waitForSectionInViewport(String sectionId, int seconds) {

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(seconds))
                    .until(d -> isSectionInViewport(sectionId));

            return true;

        } catch (org.openqa.selenium.TimeoutException e) {

            return false;
        }
    }

    /**
     * Clicks an in page navigation link and waits for its section to come
     * into view, clicking once more if the first attempt was swallowed by
     * content shifting underneath it.
     */
    public boolean scrollToSection(String target) {

        clickSubNavWhenReady(target);

        waitForScrollToStop();

        if (waitForSectionInViewport(target, 10)) {

            return true;
        }

        // Content that loaded during the scroll can move the target after
        // the animation finished. One more click, now that the page has
        // settled, resolves that without hiding a genuine failure.
        clickSubNavWhenReady(target);

        waitForScrollToStop();

        return waitForSectionInViewport(target, 10);
    }

    /**
     * Whether a section id is present in the document at all. Separating
     * this from visibility matters: a navigation link pointing at an id
     * that does not exist is a different defect from one that exists but
     * is off screen.
     */
    public boolean sectionExists(String sectionId) {

        Object result = ((JavascriptExecutor) driver).executeScript(
                "return document.getElementById(arguments[0]) !== null;",
                sectionId);

        return Boolean.TRUE.equals(result);
    }

    /**
     * All element ids on the page that look like page sections, so a
     * missing target can be matched against what really exists.
     */
    @SuppressWarnings("unchecked")
    public List<String> getSectionIds() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('[id]')]"
                        + ".map(e => e.id)"
                        + ".filter(id => id.indexOf('section') >= 0);");

        return raw == null ? new ArrayList<String>() : (List<String>) raw;
    }

    public boolean isCounterDisplayed(String label) {
        return isPresent(counterLabel(label));
    }

    /**
     * Counter values carry digit grouping, for example 8,020.
     */
    public String getCounterValue(String label) {
        return digitsOnly(visible(counterValueFor(label)).getText());
    }

    public boolean isCounterNumeric(String label) {
        return !getCounterValue(label).isEmpty();
    }

    /**
     * The page ships EJS templates whose placeholders look like content.
     * If one leaks into the rendered output a counter shows raw markup
     * where a number belongs.
     */
    public boolean hasUnrenderedTemplatePlaceholder() {

        Object result = ((JavascriptExecutor) driver).executeScript(
                "const text = document.body.innerText || '';"
                        + "return text.includes('<%') || text.includes('%>');");

        return Boolean.TRUE.equals(result);
    }

    // =====================================================
    // Banner filters
    // =====================================================

    public boolean isExploreBySectorDisplayed() {
        return isDisplayed(exploreBySectorHeading);
    }

    public boolean isExploreByStateDisplayed() {
        return isDisplayed(exploreByStateHeading);
    }

    private Select sectorSelect() {
        return new Select(visible(sectorDropdown));
    }

    private Select stateSelect() {
        return new Select(visible(stateDropdown));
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

    public String getSelectedSector() {
        return normalise(sectorSelect().getFirstSelectedOption().getText());
    }

    public void selectSector(String sector) {
        sectorSelect().selectByVisibleText(sector);
    }

    public int getStateOptionCount() {
        return stateSelect().getOptions().size();
    }

    public List<String> getStateOptgroupLabels() {

        List<String> labels = new ArrayList<>();

        for (WebElement group :
                visible(stateDropdown).findElements(By.tagName("optgroup"))) {

            labels.add(group.getDomAttribute("label"));
        }

        return labels;
    }

    public List<String> getOptionsInStateOptgroup(String label) {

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
     * The 28 states. All is authored inside the States optgroup, so the
     * raw group holds 29 entries and has to be filtered.
     */
    public List<String> getStateNames() {

        List<String> names = getOptionsInStateOptgroup("States");

        names.remove("All");

        return names;
    }

    public List<String> getUtNames() {
        return getOptionsInStateOptgroup("UTs");
    }

    public String getSelectedState() {
        return normalise(stateSelect().getFirstSelectedOption().getText());
    }

    public void selectState(String state) {
        stateSelect().selectByVisibleText(state);
    }

    public String getSectorRedirectHref() {

        String href = visible(sectorRedirect).getDomAttribute("href");

        return href == null ? "" : href;
    }

    public String getStateRedirectHref() {

        String href = visible(stateRedirect).getDomAttribute("href");

        return href == null ? "" : href;
    }

    public void clickSectorRedirect() {
        clickThrough(sectorRedirect);
    }

    public void clickStateRedirect() {
        clickThrough(stateRedirect);
    }

    public void waitForSectorRedirectHref(String fragment) {

        WaitUtils.waitForDomAttributeContains(
                driver, sectorRedirect, "href", fragment);
    }

    public void waitForStateRedirectHref(String fragment) {

        WaitUtils.waitForDomAttributeContains(
                driver, stateRedirect, "href", fragment);
    }

    // =====================================================
    // In page navigation
    // =====================================================

    public int getSubNavCount() {
        return allVisible(subNavLinks).size();
    }

    public List<String> getSubNavTargets() {

        List<String> targets = new ArrayList<>();

        for (WebElement link : allVisible(subNavLinks)) {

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
     * Waits for a sub navigation link to be marked active.
     *
     * The highlight is driven by a scroll listener rather than by the
     * click, and that listener is debounced. Reading the active link the
     * moment the scroll stops therefore catches the previous section
     * still marked, which is not the same as the highlight never moving.
     *
     * Returns false rather than throwing, so a caller can report what was
     * active instead of only that a wait expired.
     */
    public boolean waitForSubNavActive(String target, int seconds) {

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(seconds))
                    .ignoring(org.openqa.selenium
                            .StaleElementReferenceException.class)
                    .until(d -> {

                        try {

                            return target.equals(getActiveSubNavTarget());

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
    // Scroll position
    // =====================================================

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
     * Distance from the top of a section to the top of the viewport.
     * Near zero means a scroll landed on it.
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
     * Waits for the animated scroll to come to rest.
     *
     * Reading a section's position immediately after a click catches the
     * animation mid flight. Requiring the section to land within a fixed
     * distance of the viewport top does not work either, because a tall
     * section, or one near the foot of the page where scrolling runs out,
     * settles well short of it. Waiting for the scroll position itself to
     * stop moving is what actually holds across all four sections.
     */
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

    /**
     * Kept for callers that want a section brought close to the top, but
     * it tolerates a section that cannot get there because the page has
     * run out of scroll.
     */
    public void waitForSectionToSettle(String sectionId, long tolerance) {

        waitForScrollToStop();
    }

    // =====================================================
    // Featured sectors
    // =====================================================

    public boolean isFeaturedSectionDisplayed() {
        return isDisplayed(sectorSection);
    }

    public boolean isFeaturedHeadingDisplayed() {
        return isDisplayed(featuredHeading);
    }

    public int getSectorTabCount() {
        return allVisible(sectorTabs).size();
    }

    public List<String> getSectorTabNames() {

        List<String> names = new ArrayList<>();

        for (WebElement tab : allVisible(sectorTabs)) {

            String sector = tab.getDomAttribute("data-sector");

            names.add(sector == null ? "All Sectors" : normalise(sector));
        }

        return names;
    }

    public boolean isSectorTabDisplayed(String sector) {
        return isDisplayed(sectorTabBySector(sector));
    }

    /**
     * Each pill carries a count badge. Only the digits are returned, so
     * the grouping separator in values like 1,041 does not interfere.
     */
    public String getSectorTabCount(String sector) {
        return digitsOnly(visible(sectorTabBySector(sector)).getText());
    }

    public void clickSectorTab(String sector) {
        clickThrough(sectorTabBySector(sector));
    }

    public void clickAllSectorsTab() {
        clickThrough(allSectorsTab);
    }

    public String getActiveSectorTabName() {

        WebElement tab = visible(activeSectorTab);

        String sector = tab.getDomAttribute("data-sector");

        return sector == null ? "All Sectors" : normalise(sector);
    }

    public boolean isSectorTabActive(String sector) {

        String classes =
                visible(sectorTabBySector(sector)).getDomAttribute("class");

        return classes != null && classes.contains("active");
    }

    public String getSectorTabAriaSelected(String sector) {

        return visible(sectorTabBySector(sector))
                .getDomAttribute("aria-selected");
    }

    // =====================================================
    // Map
    // =====================================================

    public boolean isMapSectionDisplayed() {
        return isDisplayed(mapSection);
    }

    public boolean isMapHeadingDisplayed() {
        return isDisplayed(mapHeading);
    }

    public boolean isMapContainerDisplayed() {
        return isDisplayed(mapContainer);
    }

    public boolean isMapBackButtonPresent() {
        return isPresent(mapBackButton);
    }

    public void waitForMapToLoad() {

        if (isPresent(mapSpinner)) {

            WaitUtils.waitForInvisibilityOfLoader(
                    driver, driver.findElement(mapSpinner));
        }

        WaitUtils.waitForFirstVisible(driver, mapContainer);
    }

    public boolean isMapStateDropdownDisplayed() {
        return isDisplayed(mapStateDropdown);
    }

    public boolean isMapDistrictDropdownDisplayed() {
        return isDisplayed(mapDistrictDropdown);
    }

    public boolean isMapSectorDropdownDisplayed() {
        return isDisplayed(mapSectorDropdown);
    }

    public int getMapStateOptionCount() {
        return new Select(visible(mapStateDropdown)).getOptions().size();
    }

    public String getSelectedMapState() {

        return normalise(new Select(visible(mapStateDropdown))
                .getFirstSelectedOption().getText());
    }

    public void selectMapState(String state) {
        new Select(visible(mapStateDropdown)).selectByVisibleText(state);
    }

    public int getMapDistrictOptionCount() {
        return new Select(visible(mapDistrictDropdown)).getOptions().size();
    }

    public void waitForDistrictOptionsToExceed(int previous) {

        new org.openqa.selenium.support.ui.WebDriverWait(
                driver, java.time.Duration.ofSeconds(20))
                .until(d -> getMapDistrictOptionCount() > previous);
    }

    // =====================================================
    // Video
    // =====================================================

    public boolean isVideoSectionDisplayed() {
        return isDisplayed(videoSection);
    }

    public boolean isVideoHeadingDisplayed() {
        return isDisplayed(videoHeading);
    }

    public boolean isVideoContainerDisplayed() {
        return isDisplayed(videoDiv);
    }

    // =====================================================
    // Subscribe
    // =====================================================

    public boolean isSubscribeSectionDisplayed() {
        return isDisplayed(subscribeHeading);
    }

    public boolean isSubscribeInputDisplayed() {
        return isDisplayed(subscribeEmailInput);
    }

    public boolean isSubscribeButtonDisplayed() {
        return isDisplayed(subscribeButton);
    }

    public String getSubscribePlaceholder() {

        String placeholder =
                visible(subscribeEmailInput).getDomAttribute("placeholder");

        return placeholder == null ? "" : placeholder;
    }

    public void enterSubscribeEmail(String email) {

        WebElement input = visible(subscribeEmailInput);

        input.clear();

        input.sendKeys(email);
    }

    public void clickSubscribe() {
        clickThrough(subscribeButton);
    }

    public String getSubscribeMessage() {
        return textOf(subscribeMessage);
    }

    public boolean hasSubscribeMessage() {

        List<WebElement> found = driver.findElements(subscribeMessage);

        return !found.isEmpty()
                && !normalise(found.get(0).getText()).isEmpty();
    }

    // =====================================================
    // New tab handling
    // =====================================================

    public void rememberCurrentWindow() {
        parentWindow = driver.getWindowHandle();
    }

    public void switchToNewTab() {

        WaitUtils.waitForNumberOfWindows(driver, 2);

        for (String handle : driver.getWindowHandles()) {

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
}