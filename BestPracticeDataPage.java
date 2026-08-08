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
 * Finds a best practice by name and reads the fields its detail page
 * renders, so a row from the source spreadsheet can be checked against
 * what the site actually shows.
 *
 * Search is keyword based rather than exact. Searching a full practice
 * title returned several thousand results, with the intended one ranked
 * first. Rank alone is therefore not enough, and the first card's title
 * is compared before its link is followed.
 *
 * Only the fields the page renders are read. The spreadsheet also holds
 * topic, three keyword columns, nation, country, continent and
 * geography, and none of those appear anywhere in the detail markup. Two
 * of them are worth naming: Asia occurs only inside a Google Cloud API
 * hostname, and Domestic only as part of Domestic Tourism in an
 * unrelated filter list, so a check that merely looked for the value
 * somewhere on the page would report both as present when neither is.
 */
public class BestPracticeDataPage {

    WebDriver driver;

    public BestPracticeDataPage(WebDriver driver) {
        this.driver = driver;
    }

    // =====================================================
    // Locators : explore page search
    // =====================================================

    private By searchInput =
            By.id("main_search");

    private By resultCards =
            By.cssSelector("div[bp-id]");

    private By resultCountText =
            By.xpath("//span[contains(normalize-space(),'Showing')]");

    private By loadingIcon =
            By.cssSelector(".loading-icon-div, .loading-icon");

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

    // =====================================================
    // Search
    // =====================================================

    /**
     * Waits for the explore listing to have rendered its cards.
     *
     * This has to happen before a search is issued. Capturing the current
     * result ids while the page is still empty makes the later wait
     * succeed the moment the page's own initial cards appear, which is
     * long before any search has run, and the first card then read is
     * whatever the catalogue happened to show rather than a search hit.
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

    public String getResultCountText() {

        List<WebElement> strip = driver.findElements(resultCountText);

        return strip.isEmpty() ? "" : normalise(strip.get(0).getText());
    }

    /**
     * Runs a search and waits for the listing to be rebuilt.
     *
     * Both signals are watched. The result ids changing proves a new set
     * arrived, and the "Showing n of m" strip changing catches the case
     * where a search happens to return the same practices in the same
     * order but a different total.
     */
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

            // The listing announces its new total before the cards it
            // describes have all been drawn, so give the rebuild a moment
            // to finish rather than reading a half rendered set.
            Thread.sleep(600);

            return true;

        } catch (org.openqa.selenium.TimeoutException e) {

            return false;

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            return false;
        }
    }

    @SuppressWarnings("unchecked")
    public List<String> getResultIds() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('div[bp-id]')]"
                        + ".map(c => c.getAttribute('bp-id') || '');");

        return raw == null ? new ArrayList<String>() : (List<String>) raw;
    }

    public int getResultCount() {
        return driver.findElements(resultCards).size();
    }

    /**
     * The first result's id, title and link, which is what a person would
     * click after searching.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getFirstResult() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const card = document.querySelector('div[bp-id]');"
                        + "if (!card) return null;"
                        + "const h = card.querySelector('h5');"
                        + "const a = card.querySelector('a[href]');"
                        + "const img = card.querySelector('img.card-img-top');"
                        + "const badge = card.querySelector('.card-body span');"
                        + "return {"
                        + "  id: card.getAttribute('bp-id') || '',"
                        + "  title: h ? (h.getAttribute('title')"
                        + "             || h.textContent || '').trim() : '',"
                        + "  href: a ? (a.getAttribute('href') || '') : '',"
                        + "  image: img ? (img.getAttribute('src') || '') : '',"
                        + "  sector: badge ?"
                        + "    (badge.textContent || '').trim() : ''"
                        + "};");

        return raw == null
                ? new LinkedHashMap<String, Object>()
                : (Map<String, Object>) raw;
    }

    // =====================================================
    // Detail page
    // =====================================================

    public void openDetailPage(String baseUrl, String id) {

        driver.get(baseUrl + "/best-practice-detail?id=" + id);

        waitForDetailPage(id);
    }

    /**
     * Whether the server turned the request away rather than serving the
     * page.
     *
     * Walking several hundred practices in a row is enough traffic for
     * the site to start refusing requests, and it answers with a bare
     * 429 page. That is not a missing practice and not a broken locator,
     * so treating it as either would put the wrong thing in the report.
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

    /**
     * Opens a detail page, backing off and trying again when the server
     * refuses.
     *
     * The wait lengthens with each attempt, because a rate limit that has
     * just been hit is not going to clear in the same second. Returns
     * false only once the page has genuinely failed to arrive.
     */
    public boolean openDetailPageWithRetry(String baseUrl, String id,
                                           int attempts) {

        for (int attempt = 1; attempt <= attempts; attempt++) {

            driver.get(baseUrl + "/best-practice-detail?id=" + id);

            if (isRateLimited()) {

                long pause = attempt * 15000L;

                System.out.println("   rate limited on id " + id
                        + ", waiting " + (pause / 1000)
                        + "s before attempt " + (attempt + 1));

                sleep(pause);

                continue;
            }

            if (waitForDetailPage(id)) {

                return true;
            }
        }

        return false;
    }

    public boolean isRateLimitedOnListing() {
        return isRateLimited();
    }

    private void sleep(long millis) {

        try {

            Thread.sleep(millis);

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();
        }
    }

    public boolean waitForDetailPage(String id) {

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(45))
                    .until(d -> {

                        Object ready = ((JavascriptExecutor) d)
                                .executeScript(
                                        "return document.querySelector("
                                        + "  '[translate-tag-bp=\"'"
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
     * Every field the detail page renders, read in one round trip.
     *
     * Each value is taken from the element that carries it rather than by
     * searching the page for the expected text. That distinction matters:
     * the village name for one practice appears only inside its own
     * description prose, and a text search would call that a match while
     * the page has no village field at all.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> readDetailFields(String id) {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const id = arguments[0];"
                        + "const byTag = (suffix) => {"
                        + "  const el = document.querySelector("
                        + "    '[translate-tag-bp=\"' + id + '_' + suffix + '\"]');"
                        + "  return el ? (el.textContent || '').trim() : null;"
                        + "};"
                        + "const sourceEl = document.querySelector("
                        + "  '[translate-tag-bp=\"' + id + '_source\"]');"
                        + "const descEl = document.querySelector("
                        + "  '[class*=\"' + id + '_brief_description\"]');"
                        + "const crumb = document.querySelector("
                        + "  'ol.breadcrumb li.active');"
                        + "const caseBadge = document.querySelector("
                        + "  '[translate-tag=\"individual_case\"]');"
                        // The hero image is found by the shape of its
                        // address rather than by a container class. The
                        // practice imagery all lives under public-assets,
                        // and the hero is the first such image on the
                        // page, well above the related practice cards
                        // that use the same folder.
                        + "const hero = [...document.querySelectorAll("
                        + "  'img[src]')].find(i =>"
                        + "  (i.getAttribute('src') || '')"
                        + "    .indexOf('/public-assets/images/') >= 0);"
                        + "return {"
                        + "  name: byTag('name'),"
                        + "  sub_sector: byTag('sub_sector'),"
                        + "  state: byTag('state'),"
                        + "  district: byTag('district'),"
                        + "  block: byTag('block'),"
                        + "  horizontal_1: byTag('horizontal_1'),"
                        + "  source: sourceEl ?"
                        + "    (sourceEl.textContent || '').trim() : null,"
                        + "  links: sourceEl ?"
                        + "    (sourceEl.getAttribute('href') || '') : null,"
                        + "  brief_description: descEl ?"
                        + "    (descEl.textContent || '').trim() : null,"
                        + "  sector: crumb ?"
                        + "    (crumb.textContent || '').trim() : null,"
                        + "  individual_case: caseBadge !== null ? 'Yes' : 'No',"
                        + "  image_url: hero ?"
                        + "    (hero.getAttribute('src') || '') : null,"
                        + "  imageBroken: hero ?"
                        + "    (hero.complete && hero.naturalWidth === 0) : false"
                        + "};", id);

        return raw == null
                ? new LinkedHashMap<String, Object>()
                : (Map<String, Object>) raw;
    }

    public void waitForImagesToSettle() {

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(20))
                    .until(d -> {

                        Object pending = ((JavascriptExecutor) d)
                                .executeScript(
                                "return [...document.querySelectorAll("
                                        + "  'img[src]')]"
                                        + ".filter(i => (i.getAttribute('src')"
                                        + "    || '').indexOf("
                                        + "    '/public-assets/images/') >= 0)"
                                        + ".filter(i => !i.complete).length;");

                        return pending != null
                                && ((Number) pending).intValue() == 0;
                    });

        } catch (org.openqa.selenium.TimeoutException e) {

            // A slow image should not stop the field comparison, and the
            // broken flag read afterwards will simply say it had not
            // finished loading.
        }
    }

    /**
     * A shorter version of a title, for a second attempt when the full
     * one returns nothing.
     *
     * One practice in the sample searched as
     * "Decentralised TB Surveillance for Advocacy, Local Planning &
     * Action - Kerala" and matched no results at all. Long titles
     * carrying punctuation and a trailing place name give the search
     * more to satisfy than it can. The distinctive opening words are
     * enough to surface the practice, and the caller still compares the
     * full title before following anything.
     */
    public static String shorten(String name, int words) {

        if (name == null) {

            return "";
        }

        String cleaned = name
                .replace('\u2019', '\'')
                .replaceAll("[&:,\\-]", " ")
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

    /**
     * Searches for a practice, falling back to its opening words when
     * the full title finds nothing.
     *
     * Returns the query that produced results, or an empty string if
     * neither did, so a caller can report which attempt was used.
     */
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

    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }
}