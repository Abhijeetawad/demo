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
 * Page object for the Data landing page at ./data-landing, reached from
 * Data in the Knowledge menu.
 *
 * The page has four sections, each reachable from an in page navigation
 * strip : an overview banner, Data Profiles, Data Catalogue, and Data
 * Explorer.
 *
 * Two things shape the locators. The counters are delivered inside a
 * script template holding EJS expressions such as <%= data.datasets %>,
 * so the rendered copy has to be distinguished from the template. And the
 * catalogue runs on a slick carousel, which clones slides for its
 * infinite scrolling, so a plain count of slides reports far more than
 * the number of real entries.
 */
public class DataLandingPage {

    WebDriver driver;

    private String parentWindow;

    public DataLandingPage(WebDriver driver) {
        this.driver = driver;
    }

    // =====================================================
    // Section ids
    // =====================================================

    public static final String SECTION_OVERVIEW  = "overview";
    public static final String SECTION_PROFILES  = "data-profiles";
    public static final String SECTION_CATALOGUE = "data-catalogue";
    public static final String SECTION_EXPLORER  = "explore-data";

    // =====================================================
    // Locators : banner
    // =====================================================

    private By overviewSection =
            By.id(SECTION_OVERVIEW);

    private By bannerHeading =
            By.xpath("//h1[normalize-space()='Data']");

    private By carousel =
            By.id("carouselExampleSlidesOnly");

    private By carouselItems =
            By.cssSelector("#carouselExampleSlidesOnly .carousel-item");

    private By exploreCatalogueButton =
            By.cssSelector("#overview a[href='./data-catalogue']");

    private By goToPolicyLink =
            By.cssSelector("#overview a[href='./policy_landing_page']");

    private By goToBestPracticeLink =
            By.cssSelector("#overview a[href='./best-practice-landing']");

    // =====================================================
    // Locators : counters
    // =====================================================
    //
    // The rendered counters sit in a div with the counter-number class.
    // An identical block lives inside a script template, so anything that
    // counts has to stay out of script elements.

    private By counterTiles =
            By.xpath("//div[contains(@class,'counter-number')]"
                    + "[not(ancestor::script)]"
                    + "/div[contains(@class,'flex-column')]");

    private By counterLabel(String label) {
        return By.xpath("//div[contains(@class,'counter-number')]"
                + "[not(ancestor::script)]"
                + "//p[normalize-space()='" + label + "']");
    }

    private By counterValueFor(String label) {
        return By.xpath("//div[contains(@class,'counter-number')]"
                + "[not(ancestor::script)]"
                + "//p[normalize-space()='" + label + "']"
                + "/preceding-sibling::h3[1]");
    }

    // =====================================================
    // Locators : banner cards
    // =====================================================

    private By exploreCard =
            By.cssSelector(".explore-data-profile-card");

    private By browseCard =
            By.cssSelector(".browse-data-catalogue-card");

    private By tryCard =
            By.cssSelector(".try-data-explorer-card");

    // =====================================================
    // Locators : in page navigation
    // =====================================================

    private By subNavLinks =
            By.cssSelector(".sub-nav a.tabList[href^='#']");

    private By subNavByTarget(String sectionId) {
        return By.cssSelector(".sub-nav a.tabList[href='#" + sectionId + "']");
    }

    private By activeSubNav =
            By.cssSelector(".sub-nav a.tabList.active");

    // =====================================================
    // Locators : data profiles
    // =====================================================

    private By profilesSection =
            By.id(SECTION_PROFILES);

    private By profilesHeading =
            By.xpath("//h2[normalize-space()='Data Profiles']");

    private By profileCards =
            By.cssSelector("#data-profiles a[href] .card");

    private By profileCardLinks =
            By.cssSelector("#data-profiles a[href]");

    private By profileCardByHref(String href) {
        return By.cssSelector("#data-profiles a[href='" + href + "']");
    }

    // =====================================================
    // Locators : data catalogue
    // =====================================================

    private By catalogueSection =
            By.id(SECTION_CATALOGUE);

    private By catalogueHeading =
            By.xpath("//h2[normalize-space()='Data Catalogue']");

    /**
     * Real carousel slides only. Slick clones slides to make the track
     * loop, and the clones carry aria-hidden along with a cloned class.
     */
    private By catalogueSlides =
            By.cssSelector("#data-catalogue .slick-slide:not(.slick-cloned)");

    private By catalogueSlideLinks =
            By.cssSelector("#data-catalogue .slick-slide:not(.slick-cloned) a[href]");

    private By catalogueNextArrow =
            By.cssSelector("#data-catalogue .slick-next");

    private By cataloguePrevArrow =
            By.cssSelector("#data-catalogue .slick-prev");

    private By catalogueDots =
            By.cssSelector("#data-catalogue .slick-dots li");

    // =====================================================
    // Locators : data explorer
    // =====================================================

    private By explorerSection =
            By.id(SECTION_EXPLORER);

    private By explorerHeading =
            By.xpath("//h2[normalize-space()='Data Explorer']");

    private By selectDatasetButton =
            By.cssSelector("#explore-data a[href*='data-catalogue']");

    // =====================================================
    // Locators : subscribe
    // =====================================================

    private By subscribeHeading =
            By.id("footer-sub-update");

    private By subscribeEmail =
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

    public boolean isExploreCatalogueButtonDisplayed() {
        return isDisplayed(exploreCatalogueButton);
    }

    public void clickExploreCatalogue() {
        clickThrough(exploreCatalogueButton);
    }

    public void clickGoToPolicy() {
        clickThrough(goToPolicyLink);
    }

    public void clickGoToBestPractices() {
        clickThrough(goToBestPracticeLink);
    }

    // =====================================================
    // Counters
    // =====================================================

    public int getCounterTileCount() {
        return allVisible(counterTiles).size();
    }

    /**
     * Labels of the rendered counters. Script templates are excluded, so
     * the copy carrying EJS placeholders is never read.
     */
    @SuppressWarnings("unchecked")
    public List<String> getCounterLabels() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll("
                        + "  'div.counter-number p')]"
                        + ".filter(p => !p.closest('script'))"
                        + ".map(p => (p.textContent || '').trim())"
                        + ".filter(t => t.length > 0);");

        return raw == null ? new ArrayList<String>() : (List<String>) raw;
    }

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

    public boolean isCounterDisplayed(String label) {
        return isPresent(counterLabel(label));
    }

    public String getCounterValue(String label) {
        return digitsOnly(visible(counterValueFor(label)).getText());
    }

    public boolean isCounterNumeric(String label) {
        return !getCounterValue(label).isEmpty();
    }

    /**
     * Whether any raw template expression has leaked into the rendered
     * page, which would show a visitor markup where a number belongs.
     */
    public boolean hasUnrenderedTemplatePlaceholder() {

        Object result = ((JavascriptExecutor) driver).executeScript(
                "const text = document.body.innerText || '';"
                        + "return text.includes('<%') || text.includes('%>');");

        return Boolean.TRUE.equals(result);
    }

    // =====================================================
    // Banner cards
    // =====================================================

    public boolean isExploreCardDisplayed() {
        return isDisplayed(exploreCard);
    }

    public boolean isBrowseCardDisplayed() {
        return isDisplayed(browseCard);
    }

    public boolean isTryCardDisplayed() {
        return isDisplayed(tryCard);
    }

    public String getExploreCardText() {
        return normalise(visible(exploreCard).getText());
    }

    public String getBrowseCardText() {
        return normalise(visible(browseCard).getText());
    }

    public String getTryCardText() {
        return normalise(visible(tryCard).getText());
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

            String href = link.getDomAttribute("href");

            targets.add(href == null ? "" : href.replace("#", ""));
        }

        return targets;
    }

    public boolean isSubNavDisplayed(String sectionId) {
        return isDisplayed(subNavByTarget(sectionId));
    }

    public String getSubNavText(String sectionId) {
        return normalise(visible(subNavByTarget(sectionId)).getText());
    }

    public void clickSubNav(String sectionId) {
        clickThrough(subNavByTarget(sectionId));
    }

    public String getActiveSubNavTarget() {

        List<WebElement> active = driver.findElements(activeSubNav);

        if (active.isEmpty()) {

            return null;
        }

        String href = active.get(0).getDomAttribute("href");

        return href == null ? null : href.replace("#", "");
    }

    // =====================================================
    // Scrolling
    // =====================================================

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
     * Clicks an in page link and waits for its section to come to rest in
     * view, clicking once more if content loading underneath moved the
     * target after the first attempt.
     */
    public boolean scrollToSection(String sectionId) {

        clickSubNav(sectionId);

        waitForScrollToStop();

        if (waitForSectionInViewport(sectionId, 10)) {

            return true;
        }

        clickSubNav(sectionId);

        waitForScrollToStop();

        return waitForSectionInViewport(sectionId, 10);
    }

    // =====================================================
    // Data profiles
    // =====================================================

    public boolean isProfilesSectionDisplayed() {
        return isDisplayed(profilesSection);
    }

    public boolean isProfilesHeadingDisplayed() {
        return isDisplayed(profilesHeading);
    }

    public int getProfileCardCount() {
        return allVisible(profileCards).size();
    }

    /**
     * Label and destination for each profile card.
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getProfileCards() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll("
                        + "  '#data-profiles a[href]')]"
                        + ".map(a => {"
                        + "  const h = a.querySelector('.card-header span');"
                        + "  const n = a.querySelector('.card-body h3');"
                        + "  return {"
                        + "    label: h ? (h.textContent || '').trim() : '',"
                        + "    href: a.getAttribute('href') || '',"
                        + "    target: a.getAttribute('target') || '',"
                        + "    count: n ? (n.textContent || '').trim() : ''"
                        + "  };"
                        + "});");

        return raw == null
                ? new ArrayList<Map<String, Object>>()
                : (List<Map<String, Object>>) raw;
    }

    public boolean isProfileCardPresent(String href) {
        return isPresent(profileCardByHref(href));
    }

    public void clickProfileCard(String href) {
        clickThrough(profileCardByHref(href));
    }

    // =====================================================
    // Data catalogue carousel
    // =====================================================

    public boolean isCatalogueSectionDisplayed() {
        return isDisplayed(catalogueSection);
    }

    public boolean isCatalogueHeadingDisplayed() {
        return isDisplayed(catalogueHeading);
    }

    /**
     * Real slides, with the clones slick creates for looping left out.
     */
    public int getCatalogueSlideCount() {
        return driver.findElements(catalogueSlides).size();
    }

    public int getCatalogueClonedSlideCount() {

        return driver.findElements(
                By.cssSelector("#data-catalogue .slick-slide.slick-cloned"))
                .size();
    }

    public int getCatalogueDotCount() {
        return driver.findElements(catalogueDots).size();
    }

    public boolean hasCatalogueArrows() {
        return isPresent(catalogueNextArrow) && isPresent(cataloguePrevArrow);
    }

    public void clickCatalogueNext() {
        clickThrough(catalogueNextArrow);
    }

    public void clickCataloguePrev() {
        clickThrough(cataloguePrevArrow);
    }

    /**
     * Which slide the carousel currently considers current. Comparing
     * this before and after an arrow click proves the carousel moved.
     */
    public String getCurrentSlideKey() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const s = document.querySelector("
                        + "  '#data-catalogue .slick-slide.slick-current');"
                        + "return s ? (s.getAttribute('data-slick-index')"
                        + "            || s.id || '') : '';");

        return raw == null ? "" : raw.toString();
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getCatalogueSlideLinks() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll("
                        + "  '#data-catalogue .slick-slide:not(.slick-cloned)"
                        + "   a[href]')]"
                        + ".map(a => ({"
                        + "  href: a.getAttribute('href') || '',"
                        + "  text: (a.textContent || '').trim().slice(0, 60)"
                        + "}));");

        return raw == null
                ? new ArrayList<Map<String, Object>>()
                : (List<Map<String, Object>>) raw;
    }

    public int getCatalogueLinkCount() {
        return driver.findElements(catalogueSlideLinks).size();
    }

    // =====================================================
    // Data explorer
    // =====================================================

    public boolean isExplorerSectionDisplayed() {
        return isDisplayed(explorerSection);
    }

    public boolean isExplorerHeadingDisplayed() {
        return isDisplayed(explorerHeading);
    }

    public boolean isSelectDatasetDisplayed() {
        return isDisplayed(selectDatasetButton);
    }

    public String getSelectDatasetHref() {

        String href = visible(selectDatasetButton).getDomAttribute("href");

        return href == null ? "" : href;
    }

    public void clickSelectDataset() {
        clickThrough(selectDatasetButton);
    }

    // =====================================================
    // Subscribe
    // =====================================================

    public boolean isSubscribeDisplayed() {
        return isPresent(subscribeHeading);
    }

    public boolean isSubscribeInputDisplayed() {
        return isDisplayed(subscribeEmail);
    }

    public boolean isSubscribeButtonDisplayed() {
        return isDisplayed(subscribeButton);
    }

    public void enterSubscribeEmail(String email) {

        WebElement input = visible(subscribeEmail);

        input.clear();

        input.sendKeys(email);
    }

    public void clickSubscribe() {
        clickThrough(subscribeButton);
    }

    public boolean hasSubscribeMessage() {

        List<WebElement> found = driver.findElements(subscribeMessage);

        return !found.isEmpty()
                && !normalise(found.get(0).getText()).isEmpty();
    }

    // =====================================================
    // Image health
    // =====================================================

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
                driver, java.time.Duration.ofSeconds(20))
                .until(d -> {

                    Object pending = ((JavascriptExecutor) d).executeScript(
                            "return [...document.querySelectorAll('img')]"
                                    + ".filter(i => !i.complete).length;");

                    return pending != null
                            && ((Number) pending).intValue() == 0;
                });
    }

    // =====================================================
    // New tab handling
    // =====================================================

    public String openInNewTab(By locator) {

        parentWindow = driver.getWindowHandle();

        clickThrough(locator);

        WaitUtils.waitForNumberOfWindows(driver, 2);

        for (String handle : driver.getWindowHandles()) {

            if (!handle.equals(parentWindow)) {

                driver.switchTo().window(handle);

                break;
            }
        }

        return parentWindow;
    }

    public void closeTabAndReturn(String parentHandle) {

        driver.close();

        driver.switchTo().window(parentHandle);
    }

    public int getWindowCount() {
        return driver.getWindowHandles().size();
    }
}