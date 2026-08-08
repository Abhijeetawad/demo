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
 * Page object for the site footer.
 *
 * A large part of the footer markup is commented out in the page source,
 * including an entire mobile accordion variant and a second set of link
 * columns. None of that reaches the DOM, so nothing here refers to it.
 * The classes large-d-footer and small-d-footer in particular exist only
 * inside comments and must not be used as locators.
 *
 * The footer root carries the same generic container-fluid class as other
 * page sections, so the root is reached by walking up from .web-info,
 * which is unique to the footer.
 */
public class FooterPage {

    WebDriver driver;

    public FooterPage(WebDriver driver) {
        this.driver = driver;
    }

    // =====================================================
    // Locators
    // =====================================================

    /**
     * Footer root, anchored on the unique .web-info block.
     */
    private By footerRoot =
            By.xpath("//div[contains(@class,'web-info')]"
                    + "/ancestor::div[contains(@class,'container-fluid')][1]");

    private By footerLogoLink =
            By.cssSelector(".bottom-logo-1 a[href='./']");

    private By legalDisclaimerHeading =
            By.xpath("//h5[normalize-space()='Legal Disclaimer']");

    private By contentDisclaimerHeading =
            By.xpath("//h5[normalize-space()='Content Disclaimer']");

    private By visitorCount =
            By.id("nfs-visitor-count");

    private By visitorCountWidget =
            By.cssSelector(".nfs-visitor-live");

    private By socialBlocks =
            By.cssSelector(".contact-media");

    private By socialLinks =
            By.cssSelector(".contact-media a[target='_blank']");

    private By sectorList =
            By.cssSelector("ul.sector-list");

    private By sectorListLinks =
            By.cssSelector("ul.sector-list a");

    private By columnHeading(String heading) {
        return By.xpath("//div[contains(@class,'web-info')]"
                + "/ancestor::div[contains(@class,'container-fluid')][1]"
                + "//h3[normalize-space()='" + heading + "']");
    }

    private By footerLinkByText(String text) {
        return By.xpath("//div[contains(@class,'web-info')]"
                + "/ancestor::div[contains(@class,'container-fluid')][1]"
                + "//a[normalize-space(translate(., '\u00A0\u200B', '  '))='"
                + text + "']");
    }

    // =====================================================
    // Text normalisation
    // =====================================================

    /**
     * Link labels are wrapped in spans and indented in the source, and
     * some carry a non breaking space rather than a plain one. U+00A0 is
     * not whitespace as far as String.trim or the XPath normalize-space
     * function are concerned, so comparing raw text produces false misses
     * on labels that look identical on screen. Fold the exotic spaces to
     * plain ones, collapse runs, then trim.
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

    // =====================================================
    // Structure
    // =====================================================

    public boolean isFooterPresent() {
        return !driver.findElements(footerRoot).isEmpty();
    }

    public boolean isLogoDisplayed() {
        return isDisplayed(footerLogoLink);
    }

    public boolean isLegalDisclaimerDisplayed() {
        return isDisplayed(legalDisclaimerHeading);
    }

    public boolean isContentDisclaimerDisplayed() {
        return isDisplayed(contentDisclaimerHeading);
    }

    public boolean isColumnHeadingPresent(String heading) {
        return !driver.findElements(columnHeading(heading)).isEmpty();
    }

    public void clickLogo() {

        WebElement logo = visible(footerLogoLink);

        ActionUtils.safeClick(driver,
                WaitUtils.waitForClickable(driver, logo));
    }

    // =====================================================
    // Visitor counter
    // =====================================================

    public boolean isVisitorCountDisplayed() {
        return isDisplayed(visitorCountWidget)
                && isDisplayed(visitorCount);
    }

    /**
     * Rendered with Indian digit grouping, for example 9,83,270.
     */
    public String getVisitorCountDigits() {

        return visible(visitorCount)
                .getText()
                .replaceAll("[^0-9]", "");
    }

    // =====================================================
    // Link audit
    // =====================================================
    //
    // Reads every footer link in one round trip rather than locating each
    // in turn, which would be slow and would stop at the first miss.

    @SuppressWarnings("unchecked")
    private List<List<String>> readFooterLinks() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const anchor = document.querySelector('.web-info');"
                        + "if (!anchor) return null;"
                        + "const f = anchor.closest('.container-fluid');"
                        + "if (!f) return null;"
                        + "return [...f.querySelectorAll('a')].map(a => ["
                        + "  (a.textContent || '').trim(),"
                        + "  a.getAttribute('href') || '',"
                        + "  a.getAttribute('target') || ''"
                        + "]);");

        if (raw == null) {

            throw new IllegalStateException(
                    "Footer root could not be located in the DOM. "
                            + "Check that .web-info still exists.");
        }

        return (List<List<String>>) raw;
    }

    public int getFooterLinkCount() {
        return readFooterLinks().size();
    }

    public List<String> getFooterLinkTexts() {

        List<String> texts = new ArrayList<>();

        for (List<String> row : readFooterLinks()) {

            String text = normalise(row.get(0));

            if (!text.isEmpty()) {

                texts.add(text);
            }
        }

        return texts;
    }

    /**
     * Links that render as clickable but go nowhere.
     */
    public List<String> getDeadLinkTexts() {

        List<String> dead = new ArrayList<>();

        for (List<String> row : readFooterLinks()) {

            String text = row.get(0);
            String href = row.get(1).trim();

            if (href.isEmpty()
                    || href.equals("#")
                    || href.toLowerCase().startsWith("javascript:")) {

                dead.add(text.isEmpty() ? "[icon link]" : text);
            }
        }

        return dead;
    }

    /**
     * External links that fail to declare target=_blank, so they would
     * navigate away from the application in the same tab.
     */
    public List<String> getExternalLinksWithoutBlankTarget() {

        List<String> offenders = new ArrayList<>();

        for (List<String> row : readFooterLinks()) {

            String href = row.get(1);

            boolean isExternal =
                    href.startsWith("http://") || href.startsWith("https://");

            if (isExternal && !"_blank".equals(row.get(2))) {

                offenders.add(href);
            }
        }

        return offenders;
    }

    public String getHrefForLinkText(String text) {

        String wanted = normalise(text);

        for (List<String> row : readFooterLinks()) {

            if (normalise(row.get(0)).equals(wanted)) {

                return row.get(1);
            }
        }

        return null;
    }

    public boolean isLinkPresent(String text) {
        return getHrefForLinkText(text) != null;
    }

    // =====================================================
    // Lookup by destination
    // =====================================================
    //
    // Some footer links carry translate-tag keys borrowed from the header
    // (header_16 and header_17 on the two Aspirational Programme links),
    // so the site's i18n script rewrites their visible text at runtime to
    // the navbar wording rather than what the static markup contains.
    // Matching those by label is therefore unreliable by design. The href
    // is not translated, so for external links it is the stable key.

    public boolean hasLinkWithHrefContaining(String fragment) {

        for (List<String> row : readFooterLinks()) {

            if (row.get(1).contains(fragment)) {

                return true;
            }
        }

        return false;
    }

    public String getTextForHrefContaining(String fragment) {

        for (List<String> row : readFooterLinks()) {

            if (row.get(1).contains(fragment)) {

                String text = normalise(row.get(0));

                return text.isEmpty() ? "[icon link]" : text;
            }
        }

        return null;
    }

    public String getTargetForHrefContaining(String fragment) {

        for (List<String> row : readFooterLinks()) {

            if (row.get(1).contains(fragment)) {

                return row.get(2);
            }
        }

        return null;
    }

    public List<String> getAllHrefs() {

        List<String> hrefs = new ArrayList<>();

        for (List<String> row : readFooterLinks()) {

            hrefs.add(row.get(1));
        }

        return hrefs;
    }

    // =====================================================
    // Social links
    // =====================================================
    //
    // The social block is rendered twice, once beside the disclaimers and
    // once at the foot of the link columns, so counts here are per block.

    public int getSocialBlockCount() {
        return driver.findElements(socialBlocks).size();
    }

    public int getSocialLinkCount() {
        return driver.findElements(socialLinks).size();
    }

    public List<String> getSocialLinkHrefs() {

        List<String> hrefs = new ArrayList<>();

        for (WebElement link : driver.findElements(socialLinks)) {

            hrefs.add(link.getDomAttribute("href"));
        }

        return hrefs;
    }

    public boolean hasSocialLinkContaining(String domain) {

        for (String href : getSocialLinkHrefs()) {

            if (href != null && href.contains(domain)) {

                return true;
            }
        }

        return false;
    }

    // =====================================================
    // Sector list
    // =====================================================

    public boolean isSectorListDisplayed() {
        return isDisplayed(sectorList);
    }

    public int getSectorLinkCount() {
        return driver.findElements(sectorListLinks).size();
    }

    public List<String> getSectorLinkTexts() {

        List<String> texts = new ArrayList<>();

        for (WebElement link : driver.findElements(sectorListLinks)) {

            texts.add(link.getText().trim());
        }

        return texts;
    }

    public String getSectorLinkHref(String sectorName) {

        String wanted = normalise(sectorName);

        for (WebElement link : driver.findElements(sectorListLinks)) {

            if (normalise(link.getText()).equals(wanted)) {

                return link.getDomAttribute("href");
            }
        }

        return null;
    }

    // =====================================================
    // Navigation
    // =====================================================

    public void clickFooterLink(String text) {

        WebElement link = visible(footerLinkByText(text));

        ActionUtils.safeClick(driver,
                WaitUtils.waitForClickable(driver, link));
    }

    // =====================================================
    // Landing page verification
    // =====================================================
    //
    // A URL check alone passes on an error page, because the browser
    // still arrives at the requested path. Title alone is weak because it
    // can lag a client side route change. Rendered content is the third
    // signal.

    public String getPageTitle() {
        return driver.getTitle();
    }

    public boolean hasRenderedContent() {

        Object result = ((JavascriptExecutor) driver).executeScript(
                "const h = document.querySelector("
                        + "'h1, h2, h3, main, [role=main]');"
                        + "if (!h) return false;"
                        + "return (document.body.innerText || '').trim().length > 50;");

        return Boolean.TRUE.equals(result);
    }

    /**
     * Error page detection, deliberately narrow.
     *
     * An earlier version scanned the whole body text for "404", which
     * false positived on data heavy pages where 404 appears as an
     * ordinary value in a table or a scorecard. A real error page
     * announces itself in the title or in the first heading, so only
     * those are examined, and the numeric code is only accepted next to
     * wording that makes it a status rather than a number.
     */
    public boolean looksLikeErrorPage() {

        Object result = ((JavascriptExecutor) driver).executeScript(
                "const title = (document.title || '').toLowerCase();"
                        + "const h = document.querySelector('h1, h2');"
                        + "const heading = h ? (h.textContent || '').toLowerCase() : '';"
                        + "const probe = (title + ' | ' + heading);"
                        + "const phrases = ["
                        + "  'page not found', 'not found', '404 error',"
                        + "  'error 404', 'something went wrong',"
                        + "  'internal server error', 'service unavailable',"
                        + "  'access denied', 'forbidden'"
                        + "];"
                        + "return phrases.some(p => probe.includes(p));");

        return Boolean.TRUE.equals(result);
    }

    /**
     * Exposed so a failing navigation assertion can report what the page
     * actually said rather than only that something looked wrong.
     */
    public String getLandingSummary() {

        Object result = ((JavascriptExecutor) driver).executeScript(
                "const h = document.querySelector('h1, h2');"
                        + "return 'title=' + (document.title || '(none)')"
                        + " + ' | heading=' + (h ? (h.textContent || '').trim() : '(none)');");

        return result == null ? "(unavailable)" : result.toString();
    }
}