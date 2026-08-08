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
 * Checks every policy in the repository for the three things that break
 * without anyone noticing: a missing card thumbnail, a document that
 * will not open, and a source link pointing at a host that no longer
 * answers.
 *
 * How each is checked, and why:
 *
 * Thumbnails are read from the listing cards while the repository is
 * walked, then loaded in the browser. Nothing needs opening for these.
 *
 * Documents and source links need each policy opened. Fetching the
 * viewer's markup was tried first and returns only a shell, because the
 * page builds its document frame and its source link with script after
 * load. A run using that reported every policy as having no document,
 * which was the method failing rather than the repository being empty.
 *
 * Reading the frame's address tells you what the page points at, not
 * that the file is there. Those are different things, and the difference
 * is the whole point: a viewer showing "server IP address could not be
 * found" has a perfectly good src attribute pointing at a host that no
 * longer resolves. So the address is read from the opened page and then
 * requested separately.
 */
public class PolicyHealthPage {

    WebDriver driver;

    public PolicyHealthPage(WebDriver driver) {
        this.driver = driver;
    }

    // =====================================================
    // Locators
    // =====================================================

    private By resultCards =
            By.cssSelector("div[pr-id]");

    private By resultCountText =
            By.xpath("//span[contains(normalize-space(),'Showing')]");

    private By nextButton =
            By.cssSelector("#next, button.page-link[data-page='next']");

    private By loadingIcon =
            By.cssSelector(".loading-icon-div, .loading-icon");

    // =====================================================
    // One policy, as collected
    // =====================================================

    public static class PolicyRecord {

        public final String id;
        public final String name;
        public final String thumbnail;
        public final int page;

        public String pdfUrl = "";
        public String sourceLink = "";

        public String thumbnailStatus = "not checked";
        public String pdfStatus = "not checked";
        public String linkStatus = "not checked";

        public PolicyRecord(String id, String name,
                            String thumbnail, int page) {

            this.id = id;
            this.name = name;
            this.thumbnail = thumbnail;
            this.page = page;
        }
    }

    // =====================================================
    // Helpers
    // =====================================================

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

    private int countInDom(String selector) {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return document.querySelectorAll(arguments[0]).length;",
                selector);

        return raw == null ? 0 : ((Number) raw).intValue();
    }

    // =====================================================
    // Rate limiting
    // =====================================================

    /**
     * Whether the site has started refusing requests. A long sweep is
     * enough traffic to trip a limit, and the answer is a bare 429 page
     * rather than an error the driver would raise, so it has to be
     * recognised by what the page says.
     */
    public boolean isRateLimited() {

        Object result = ((JavascriptExecutor) driver).executeScript(
                "const body = (document.body ?"
                        + "  document.body.innerText : '').trim();"
                        + "const title = document.title || '';"
                        + "return body.length < 500"
                        + "  && (body.indexOf('429') >= 0"
                        + "      || title.indexOf('429') >= 0"
                        + "      || body.toLowerCase()"
                        + "          .indexOf('too many requests') >= 0);");

        return Boolean.TRUE.equals(result);
    }

    /**
     * Waits out a rate limit, checking periodically rather than guessing
     * how long it lasts. Returns false only if it never clears.
     */
    public boolean waitOutRateLimit(String url, int maxSeconds) {

        int waited = 0;

        while (waited < maxSeconds) {

            sleep(20000);

            waited += 20;

            driver.get(url);

            if (!isRateLimited()) {

                System.out.println("      limit cleared after "
                        + waited + "s");

                return true;
            }
        }

        return false;
    }

    // =====================================================
    // Listing
    // =====================================================

    public String getResultCountText() {

        List<WebElement> strip = driver.findElements(resultCountText);

        return strip.isEmpty() ? "" : normalise(strip.get(0).getText());
    }

    /**
     * The catalogue total from the "Showing 1 to 15 out of 5,280" strip,
     * so nothing has to be told how many policies exist.
     */
    public int getTotalPolicies() {

        String text = getResultCountText().replace(",", "");

        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("out of\\s*(\\d+)").matcher(text);

        return matcher.find() ? Integer.parseInt(matcher.group(1)) : -1;
    }

    /**
     * Waits for the listing to have drawn its cards and for the spinner
     * to clear. Reading before this returns an empty page.
     */
    public boolean waitForListingReady(int seconds) {

        List<WebElement> loaders = driver.findElements(loadingIcon);

        if (!loaders.isEmpty()) {

            WaitUtils.waitForInvisibilityOfLoader(driver, loaders.get(0));
        }

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(seconds))
                    .until(d -> countInDom("div[pr-id]") > 0);

            return true;

        } catch (org.openqa.selenium.TimeoutException e) {

            return false;
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> readCardsOnPage() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('div[pr-id]')]"
                        + ".filter(c => (c.getAttribute('pr-id') || '')"
                        + "    .indexOf('<%') < 0)"
                        + ".map(c => {"
                        + "  const h = c.querySelector('h3');"
                        + "  const img = c.querySelector('img.card-img-top');"
                        + "  return {"
                        + "    id: c.getAttribute('pr-id') || '',"
                        + "    name: h ? (h.getAttribute('title')"
                        + "              || h.textContent || '').trim() : '',"
                        + "    thumb: img ? (img.getAttribute('src') || '') : ''"
                        + "  };"
                        + "});");

        return raw == null
                ? new ArrayList<Map<String, Object>>()
                : (List<Map<String, Object>>) raw;
    }

    @SuppressWarnings("unchecked")
    public List<String> getCardIds() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('div[pr-id]')]"
                        + ".map(c => c.getAttribute('pr-id') || '');");

        return raw == null ? new ArrayList<String>() : (List<String>) raw;
    }

    public int getCurrentPage() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const active = document.querySelector("
                        + "  'ul.pagination li.active button,"
                        + "   ul.pagination li.active a');"
                        + "if (!active) return -1;"
                        + "const n = parseInt((active.textContent || '')"
                        + "  .trim(), 10);"
                        + "return isNaN(n) ? -1 : n;");

        return raw == null ? -1 : ((Number) raw).intValue();
    }

    private String stopReason = "";

    public String getStopReason() {
        return stopReason;
    }

    /**
     * Advances one listing page.
     *
     * Progress is judged by the cards changing rather than by the page
     * number. On a catalogue of several hundred pages the numbered
     * control shows a shifting window and its active marker does not
     * always move in a way a wait can follow, so watching only that
     * number stops a sweep early while reporting no error.
     */
    public boolean goToNextPage() {

        List<String> before = getCardIds();

        int pageBefore = getCurrentPage();

        List<WebElement> buttons = driver.findElements(nextButton);

        if (buttons.isEmpty()) {

            stopReason = "the Next control is not on the page";

            return false;
        }

        if (!buttons.get(0).isEnabled()) {

            stopReason = "Next is disabled, so page " + pageBefore
                    + " is the last one";

            return false;
        }

        try {

            WebElement button = buttons.get(0);

            ScrollUtils.scrollToElement(driver, button);

            ActionUtils.safeClick(driver, button);

        } catch (org.openqa.selenium.StaleElementReferenceException e) {

            List<WebElement> retry = driver.findElements(nextButton);

            if (retry.isEmpty()) {

                stopReason = "the Next control vanished while clicking it";

                return false;
            }

            ActionUtils.safeClick(driver, retry.get(0));
        }

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(45))
                    .ignoring(org.openqa.selenium
                            .StaleElementReferenceException.class)
                    .until(d -> {

                        try {

                            List<String> now = getCardIds();

                            if (!now.isEmpty() && !now.equals(before)) {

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

            stopReason = "the listing did not change within 45s of"
                    + " clicking Next on page " + pageBefore;

            return false;
        }
    }

    /**
     * Walks the repository collecting every policy.
     *
     * maxPages of zero or less walks to the end. The safety cap stops a
     * pagination control that never disables from spinning forever.
     */
    public List<PolicyRecord> collectAllPolicies(int maxPages,
                                                 int safetyCap) {

        List<PolicyRecord> collected = new ArrayList<>();

        int walked = 0;

        int lastSeen = -1;

        while (true) {

            waitForListingReady(45);

            int page = getCurrentPage();

            int label = page > 0 ? page : walked + 1;

            for (Map<String, Object> row : readCardsOnPage()) {

                collected.add(new PolicyRecord(
                        String.valueOf(row.get("id")),
                        normalise(String.valueOf(row.get("name"))),
                        String.valueOf(row.get("thumb")),
                        label));
            }

            walked++;

            if (walked % 20 == 0) {

                System.out.println("   walked " + walked + " pages, "
                        + collected.size() + " policies");
            }

            if (maxPages > 0 && walked >= maxPages) {

                stopReason = "the requested page limit was reached";

                break;
            }

            if (walked >= safetyCap) {

                stopReason = "the safety cap of " + safetyCap
                        + " pages was reached";

                break;
            }

            if (page > 0 && page == lastSeen) {

                stopReason = "the page indicator stopped moving at " + page;

                break;
            }

            lastSeen = page;

            if (!goToNextPage()) {

                break;
            }
        }

        return collected;
    }

    // =====================================================
    // Opening each policy
    // =====================================================

    /**
     * Opens one policy and reads what its viewer points at.
     *
     * Returns true when the page rendered. A policy that legitimately
     * has no document still counts as rendered; that is a finding rather
     * than a failure to load.
     */
    public boolean openAndRead(PolicyRecord record, String baseUrl) {

        String url = baseUrl + "/policy-viewer?id=" + record.id;

        try {

            driver.get(url);

            if (isRateLimited()) {

                System.out.println("      refused on " + record.id
                        + ", waiting for the limit to clear");

                if (!waitOutRateLimit(url, 300)) {

                    record.pdfStatus = "server kept refusing requests";

                    record.linkStatus = "server kept refusing requests";

                    return false;
                }
            }

            if (!waitForViewerContent(30)) {

                record.pdfStatus = "viewer did not finish loading";

                record.linkStatus = "viewer did not finish loading";

                return false;
            }

            Map<String, String> found = readRenderedViewer();

            record.pdfUrl = found.getOrDefault("pdf", "");

            record.sourceLink = found.getOrDefault("link", "");

            return true;

        } catch (Exception e) {

            record.pdfStatus = "viewer did not open : "
                    + e.getClass().getSimpleName();

            record.linkStatus = "viewer did not open";

            return false;
        }
    }

    /**
     * Waits for the viewer to have built its content.
     *
     * The page is judged ready once its own details block has rendered,
     * rather than once the document frame appears. Waiting for the frame
     * would hang for the full timeout on every policy that genuinely has
     * no document, turning a finding into a slow failure.
     */
    public boolean waitForViewerContent(int seconds) {

        List<WebElement> loaders = driver.findElements(loadingIcon);

        if (!loaders.isEmpty()) {

            WaitUtils.waitForInvisibilityOfLoader(driver, loaders.get(0));
        }

        try {

            new org.openqa.selenium.support.ui.WebDriverWait(
                    driver, java.time.Duration.ofSeconds(seconds))
                    .ignoring(org.openqa.selenium
                            .StaleElementReferenceException.class)
                    .until(d -> {

                        Object ready = ((JavascriptExecutor) d)
                                .executeScript(
                                "const named = document.querySelector("
                                        + "  '[translate-tag-policy]');"
                                        + "const frame = document"
                                        + "  .getElementById('policy-pdf');"
                                        + "return named !== null"
                                        + "  || frame !== null;");

                        return Boolean.TRUE.equals(ready);
                    });

            // The details block renders a moment before the frame is
            // given its address, so a short settle avoids reading an
            // empty src on a policy that does have a document.
            sleep(500);

            return true;

        } catch (org.openqa.selenium.TimeoutException e) {

            return false;
        }
    }

    /**
     * Reads the document address and source link from the page currently
     * open.
     *
     * The source link is identified by pointing at another host rather
     * than by the word Link, which would break the moment the page is
     * read in another language.
     */
    @SuppressWarnings("unchecked")
    public Map<String, String> readRenderedViewer() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const frame = document.getElementById('policy-pdf');"
                        + "const host = location.hostname;"
                        + "const external = [...document.querySelectorAll("
                        + "  'a[href^=\"http\"]')].filter(a => {"
                        + "    try {"
                        + "      const u = new URL(a.getAttribute('href'));"
                        + "      if (u.hostname === host) return false;"
                        + "      return a.closest('.row') !== null;"
                        + "    } catch (e) { return false; }"
                        + "  });"
                        + "return {"
                        + "  pdf: frame ? (frame.getAttribute('src') || '') : '',"
                        + "  link: external.length ?"
                        + "    external[0].getAttribute('href') : ''"
                        + "};");

        Map<String, String> found = new LinkedHashMap<>();

        found.put("pdf", "");

        found.put("link", "");

        if (raw instanceof Map) {

            Map<String, Object> values = (Map<String, Object>) raw;

            if (values.get("pdf") != null) {

                found.put("pdf", String.valueOf(values.get("pdf")));
            }

            if (values.get("link") != null) {

                found.put("link", String.valueOf(values.get("link")));
            }
        }

        return found;
    }

    // =====================================================
    // Probing addresses
    // =====================================================

    /**
     * Loads image addresses and reports which failed to draw.
     *
     * Concurrency is kept low deliberately. Asking for a hundred images
     * at once makes the server drop connections, and a dropped request
     * looks exactly like a missing file, so an over eager probe reports
     * a healthy catalogue as broken.
     */
    @SuppressWarnings("unchecked")
    public Map<String, String> probeImages(List<String> urls,
                                           int batchSize, int concurrency) {

        Map<String, String> results = new LinkedHashMap<>();

        if (urls.isEmpty()) {

            return results;
        }

        driver.manage().timeouts()
                .scriptTimeout(java.time.Duration.ofSeconds(240));

        String script =
                "const done = arguments[arguments.length - 1];"
                        + "const urls = arguments[0];"
                        + "const limit = arguments[1];"
                        + "const load = (u) => new Promise(res => {"
                        + "  if (!u) { res({u: u, why: 'no address'});"
                        + "            return; }"
                        + "  const img = new Image();"
                        + "  const t = setTimeout(() => res({u: u,"
                        + "    why: 'timed out'}), 20000);"
                        + "  img.onload = () => {"
                        + "    clearTimeout(t);"
                        + "    res({u: u, why: img.naturalWidth > 0 ? 'ok'"
                        + "         : 'loaded with no pixels'});"
                        + "  };"
                        + "  img.onerror = () => {"
                        + "    clearTimeout(t);"
                        + "    res({u: u, why: 'did not load'});"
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

        for (int start = 0; start < urls.size(); start += batchSize) {

            List<String> batch = urls.subList(
                    start, Math.min(start + batchSize, urls.size()));

            Object raw = ((JavascriptExecutor) driver)
                    .executeAsyncScript(script, batch, concurrency);

            if (raw == null) {

                continue;
            }

            for (Map<String, Object> row : (List<Map<String, Object>>) raw) {

                results.put(String.valueOf(row.get("u")),
                        String.valueOf(row.get("why")));
            }
        }

        return results;
    }

    /**
     * Requests document addresses and reports what came back.
     *
     * A document served from this site gives a readable status, so a
     * missing file can be told from a server that refused. A document
     * served from somewhere else cannot, and is reported as reachable
     * rather than working, because claiming more would be untrue.
     */
    @SuppressWarnings("unchecked")
    public Map<String, String> probeDocuments(List<String> urls,
                                              int batchSize,
                                              int concurrency) {

        Map<String, String> results = new LinkedHashMap<>();

        if (urls.isEmpty()) {

            return results;
        }

        driver.manage().timeouts()
                .scriptTimeout(java.time.Duration.ofSeconds(240));

        String script =
                "const done = arguments[arguments.length - 1];"
                        + "const urls = arguments[0];"
                        + "const limit = arguments[1];"
                        + "const host = location.hostname;"
                        + "const one = async (u) => {"
                        + "  if (!u) return {u: u, why: 'no address'};"
                        + "  let sameOrigin = false;"
                        + "  try {"
                        + "    sameOrigin = new URL(u).hostname === host;"
                        + "  } catch (e) {"
                        + "    return {u: u, why: 'address is not valid'};"
                        + "  }"
                        + "  try {"
                        + "    if (sameOrigin) {"
                        + "      const r = await fetch(u, {method: 'HEAD'});"
                        + "      return {u: u, why: r.ok ? 'ok'"
                        + "              : ('server said ' + r.status)};"
                        + "    }"
                        + "    await fetch(u, {mode: 'no-cors'});"
                        + "    return {u: u, why: 'reachable'};"
                        + "  } catch (e) {"
                        + "    return {u: u, why: 'host could not be reached'};"
                        + "  }"
                        + "};"
                        + "(async () => {"
                        + "  const out = [];"
                        + "  for (let i = 0; i < urls.length; i += limit) {"
                        + "    const wave = urls.slice(i, i + limit);"
                        + "    out.push(...await Promise.all(wave.map(one)));"
                        + "    await new Promise(r => setTimeout(r, 150));"
                        + "  }"
                        + "  done(out);"
                        + "})();";

        for (int start = 0; start < urls.size(); start += batchSize) {

            List<String> batch = urls.subList(
                    start, Math.min(start + batchSize, urls.size()));

            Object raw = ((JavascriptExecutor) driver)
                    .executeAsyncScript(script, batch, concurrency);

            if (raw == null) {

                continue;
            }

            for (Map<String, Object> row : (List<Map<String, Object>>) raw) {

                results.put(String.valueOf(row.get("u")),
                        String.valueOf(row.get("why")));
            }
        }

        return results;
    }
}