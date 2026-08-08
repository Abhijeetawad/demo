package pom;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import utilities.ActionUtils;
import utilities.ScrollUtils;
import utilities.WaitUtils;

/**
 * Finds a policy by name in the repository and reads the fields its
 * viewer page renders.
 *
 * The shape mirrors the best practice equivalent, with the naming this
 * part of the site uses instead: cards carry pr-id rather than bp-id,
 * fields are marked translate-tag-policy rather than translate-tag-bp,
 * and the detail route is policy-viewer rather than best-practice-detail.
 * Ids here are alphanumeric, for example SNC498A000001, so nothing may
 * assume a number.
 *
 * The viewer keeps its metadata in an About tab beside the embedded PDF.
 * Several fields sit in labelled rows rather than on tagged elements, so
 * those are read by finding the label and taking the value beside it,
 * which survives the rows being reordered.
 */
public class PolicyDataPage {

    WebDriver driver;

    public PolicyDataPage(WebDriver driver) {
        this.driver = driver;
    }

    // =====================================================
    // Locators : repository listing
    // =====================================================

    private By searchInput =
            By.id("main_search");

    private By resultCards =
            By.cssSelector("div[pr-id]");

    private By resultCountText =
            By.xpath("//span[contains(normalize-space(),'Showing')]");

    // =====================================================
    // Locators : viewer
    // =====================================================

    private By aboutTab =
            By.id("pills-home-tab");

    private By pdfFrame =
            By.id("policy-pdf");

    // =====================================================
    // Helpers
    // =====================================================

    private WebElement visible(By locator) {

        WebElement element =
                WaitUtils.waitForFirstVisible(driver, locator);

        ScrollUtils.scrollToElement(driver, element);

        return element;
    }

    private static String normalise(String value) {
        return utilities.CsvUtils.normalise(value);
    }

    private void sleep(long millis) {

        try {

            Thread.sleep(millis);

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();
        }
    }

    // =====================================================
    // Listing and search
    // =====================================================

    @SuppressWarnings("unchecked")
    public List<String> getResultIds() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('div[pr-id]')]"
                        + ".map(c => c.getAttribute('pr-id') || '')"
                        + ".filter(v => v.indexOf('<%') < 0);");

        return raw == null ? new ArrayList<String>() : (List<String>) raw;
    }

    public String getResultCountText() {

        List<WebElement> strip = driver.findElements(resultCountText);

        return strip.isEmpty() ? "" : normalise(strip.get(0).getText());
    }

    /**
     * Waits for the listing to have rendered before anything reads it.
     *
     * Capturing the current results while the page is still empty makes
     * the later wait succeed the moment the repository's own first page
     * appears, long before a search has run, and the card then read is
     * whatever the listing happened to show.
     */
    public boolean waitForListingReady(int seconds) {

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(seconds))
                    .until(d -> !getResultIds().isEmpty());

            return true;

        } catch (org.openqa.selenium.TimeoutException e) {

            return false;
        }
    }

    public boolean searchFor(String name) {

        if (!waitForListingReady(45)) {

            return false;
        }

        List<String> before = getResultIds();

        String countBefore = getResultCountText();

        WebElement input = visible(searchInput);

        input.clear();

        input.sendKeys(name);

        input.sendKeys(Keys.ENTER);

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(45))
                    .ignoring(org.openqa.selenium
                            .StaleElementReferenceException.class)
                    .until(d -> {

                        try {

                            if (!getResultCountText().equals(countBefore)) {

                                return true;
                            }

                            List<String> now = getResultIds();

                            return !now.isEmpty() && !now.equals(before);

                        } catch (org.openqa.selenium
                                .StaleElementReferenceException e) {

                            return false;
                        }
                    });

            // The strip announces a new total before the cards it
            // describes have all been drawn.
            sleep(600);

            return true;

        } catch (org.openqa.selenium.TimeoutException e) {

            return false;
        }
    }

    /**
     * A shorter version of a title, for a second attempt when the full
     * one returns nothing. Long titles carrying punctuation can give the
     * search more to satisfy than it can.
     */
    public static String shorten(String name, int words) {

        if (name == null) {

            return "";
        }

        String cleaned = name
                .replace('\u2019', '\'')
                .replaceAll("[&:,\\-()]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        String[] parts = cleaned.split(" ");

        StringBuilder shortened = new StringBuilder();

        for (int i = 0; i < Math.min(words, parts.length); i++) {

            if (shortened.length() > 0) {

                shortened.append(" ");
            }

            shortened.append(parts[i]);
        }

        return shortened.toString();
    }

    public String searchWithFallback(String name) {

        if (searchFor(name) && !getResultIds().isEmpty()) {

            return name;
        }

        String shortened = shorten(name, 6);

        if (!shortened.equalsIgnoreCase(name)
                && searchFor(shortened)
                && !getResultIds().isEmpty()) {

            return shortened;
        }

        return "";
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getFirstResult() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const card = document.querySelector('div[pr-id]');"
                        + "if (!card) return null;"
                        + "const h = card.querySelector('h3');"
                        + "const a = card.querySelector('a[href]');"
                        + "return {"
                        + "  id: card.getAttribute('pr-id') || '',"
                        + "  title: h ? (h.getAttribute('title')"
                        + "             || h.textContent || '').trim() : '',"
                        + "  href: a ? (a.getAttribute('href') || '') : ''"
                        + "};");

        return raw == null
                ? new LinkedHashMap<String, Object>()
                : (Map<String, Object>) raw;
    }

    // =====================================================
    // Viewer
    // =====================================================

    public boolean waitForViewer(String id) {

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(45))
                    .until(d -> {

                        Object ready = ((JavascriptExecutor) d)
                                .executeScript(
                                "return document.querySelector("
                                        + "  '[translate-tag-policy=\"'"
                                        + "  + arguments[0] + '_name\"]')"
                                        + "  !== null;", id);

                        return Boolean.TRUE.equals(ready);
                    });

            return true;

        } catch (org.openqa.selenium.TimeoutException e) {

            return false;
        }
    }

    /**
     * Whether the server turned the request away rather than serving the
     * page. Walking several hundred records in a row is enough traffic
     * for the site to answer with a bare 429.
     */
    public boolean isRateLimited() {

        Object result = ((JavascriptExecutor) driver).executeScript(
                "const body = (document.body ?"
                        + "  document.body.innerText : '').trim();"
                        + "const title = document.title || '';"
                        + "return body.length < 400"
                        + "  && (body.indexOf('429') >= 0"
                        + "      || body.toLowerCase()"
                        + "          .indexOf('too many requests') >= 0"
                        + "      || title.indexOf('429') >= 0);");

        return Boolean.TRUE.equals(result);
    }

    public boolean openViewerWithRetry(String baseUrl, String id,
                                       int attempts) {

        for (int attempt = 1; attempt <= attempts; attempt++) {

            driver.get(baseUrl + "/policy-viewer?id=" + id);

            if (isRateLimited()) {

                long pause = attempt * 15000L;

                System.out.println("   rate limited on id " + id
                        + ", waiting " + (pause / 1000)
                        + "s before attempt " + (attempt + 1));

                sleep(pause);

                continue;
            }

            if (waitForViewer(id)) {

                return true;
            }
        }

        return false;
    }

    public void openAboutTab() {

        try {

            List<WebElement> tabs = driver.findElements(aboutTab);

            if (!tabs.isEmpty() && tabs.get(0).isDisplayed()) {

                ActionUtils.safeClick(driver, tabs.get(0));
            }

        } catch (Exception ignored) {

            // The About tab is already the active one on arrival, so
            // failing to click it is not a problem worth reporting.

        }
    }

    /**
     * Every field the viewer renders, read in one round trip.
     *
     * Several values sit in labelled rows rather than on tagged
     * elements, so those are found by their label and the value beside
     * it is taken. That survives the rows being reordered, which a
     * position based selector would not.
     *
     * The page templates are left in the markup with their EJS
     * expressions intact, so anything containing a percent-angle bracket
     * is discarded rather than reported as a value.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> readViewerFields(String id) {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const id = arguments[0];"
                        + "const clean = t => {"
                        + "  if (t === null || t === undefined) return null;"
                        + "  const v = String(t).trim();"
                        + "  return v.indexOf('<%') >= 0 ? null : v;"
                        + "};"
                        + "const byTag = suffix => {"
                        + "  const el = document.querySelector("
                        + "    '[translate-tag-policy=\"' + id + '_'"
                        + "    + suffix + '\"]');"
                        + "  return el ? clean(el.textContent) : null;"
                        + "};"
                        // A labelled row holds its caption in one column
                        // and the value in the next.
                        + "const byLabel = label => {"
                        + "  const caption = [...document.querySelectorAll("
                        + "    '#pills-home p')].find(p =>"
                        + "    (p.textContent || '').trim()"
                        + "      .toLowerCase() === label.toLowerCase());"
                        + "  if (!caption) return null;"
                        + "  const row = caption.closest('.row');"
                        + "  if (!row) return null;"
                        + "  const value = row.querySelector("
                        + "    '.col-8, .col-8 h5, .col-8 span, .col-8 a');"
                        + "  return value ? clean(value.textContent) : null;"
                        + "};"
                        + "const subsectors = [...document.querySelectorAll("
                        + "  '#pills-home h5[translate-tag^=\"sub_sector_\"]')]"
                        + "  .map(h => (h.textContent || '').trim())"
                        + "  .filter(t => t.length > 0);"
                        + "const tags = [...document.querySelectorAll("
                        + "  '[class*=\"' + id + '_tags-pr\"]')]"
                        + "  .map(s => (s.textContent || '').trim())"
                        + "  .filter(t => t.length > 0);"
                        + "const body = document.querySelector("
                        + "  '[class*=\"' + id + '_text-pr\"]');"
                        + "const sourceLink = [...document.querySelectorAll("
                        + "  '#pills-home a[href]')].find(a =>"
                        + "  (a.getAttribute('href') || '')"
                        + "    .indexOf('http') === 0);"
                        + "const crumb = document.querySelector("
                        + "  'ol.breadcrumb li.active');"
                        + "const pdf = document.getElementById('policy-pdf');"
                        + "return {"
                        + "  name: byTag('name'),"
                        + "  content_type: byTag('c_type'),"
                        + "  organisation: byTag('org_name'),"
                        + "  language: byTag('language'),"
                        + "  state: byLabel('State Name'),"
                        + "  year: byLabel('Year'),"
                        + "  sector: crumb ? clean(crumb.textContent) : null,"
                        + "  subsectors: subsectors,"
                        + "  tags: tags,"
                        + "  text: body ? clean(body.textContent) : null,"
                        + "  hyperlink: sourceLink ?"
                        + "    sourceLink.getAttribute('href') : null,"
                        + "  pdf: pdf ? (pdf.getAttribute('src') || '') : null"
                        + "};", id);

        return raw == null
                ? new LinkedHashMap<String, Object>()
                : (Map<String, Object>) raw;
    }

    /**
     * Whether the embedded policy document actually loads.
     *
     * The viewer is the whole point of a policy record, so a frame
     * pointing at a file that is not there matters more than any single
     * metadata field. Checked by requesting the address rather than by
     * reading into the frame, which a browser will not allow across a
     * document boundary.
     */
    public boolean isPdfReachable(String pdfUrl) {

        if (pdfUrl == null || pdfUrl.trim().isEmpty()) {

            return false;
        }

        driver.manage().timeouts()
                .scriptTimeout(java.time.Duration.ofSeconds(60));

        Object raw = ((JavascriptExecutor) driver).executeAsyncScript(
                "const done = arguments[arguments.length - 1];"
                        + "fetch(arguments[0], {method: 'HEAD'})"
                        + "  .then(r => done(r.ok))"
                        + "  .catch(() => done(false));",
                pdfUrl);

        return Boolean.TRUE.equals(raw);
    }

    public boolean isPdfFramePresent() {
        return !driver.findElements(pdfFrame).isEmpty();
    }

    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }
}