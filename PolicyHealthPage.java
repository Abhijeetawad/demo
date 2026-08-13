package pom;

import java.time.Duration;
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
    // Probe limits
    //
    // These three numbers have to stay in this order:
    //
    //   per address  <  script deadline  <  driver timeout  <  180s
    //
    // The last figure is the read timeout of the HTTP client that talks
    // to chromedriver. It is not something the script can influence, so
    // every limit above has to fit underneath it. An earlier version
    // asked the driver to wait 240 seconds, which the client was never
    // going to allow, so the sweep died at the HTTP layer with a bare
    // TimeoutException instead of reporting which addresses were slow.
    //
    // The script reports itself finished at the deadline, leaving the
    // driver a margin to receive that answer before its own limit.
    // =====================================================

    /** Guards the one full stack trace printed per run. */
    private static final java.util.concurrent.atomic.AtomicBoolean
            FIRST_FAILURE =
                    new java.util.concurrent.atomic.AtomicBoolean();

    private static final int PER_URL_TIMEOUT_MS = 12000;

    private static final int SCRIPT_DEADLINE_MS = 75000;

    private static final long DRIVER_SCRIPT_TIMEOUT_MS = 110000;

    /**
     * A batch is one round trip to the browser. Sending every address at
     * once, as the batch size in config invites, means a single stalled
     * host costs the entire probe. Smaller calls fail smaller.
     */
    private static final int MAX_BATCH = 25;

    /**
     * Remembers which hosts resolve, so a host serving thousands of
     * documents is looked up once rather than once per policy.
     */
    private static final Map<String, Boolean> HOST_RESOLVES =
            new java.util.concurrent.ConcurrentHashMap<>();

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

        public String thumbnailStatus = "not checked";
        public String pdfStatus = "not checked";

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

                    return false;
                }
            }

            if (!waitForViewerContent(30)) {

                record.pdfStatus = "viewer did not finish loading";

                return false;
            }

            Map<String, String> found = readRenderedViewer();

            record.pdfUrl = found.getOrDefault("pdf", "");

            return true;

        } catch (Exception e) {

            // The class name on its own is useless for diagnosis:
            // WebDriverException covers a crashed tab, a refused
            // connection, a detached frame and a dead session alike. The
            // first line of the message names which, and the first full
            // failure is printed once so there is a stack to read
            // without having to reproduce the run.
            String detail = e.getMessage() == null
                    ? e.getClass().getSimpleName()
                    : e.getMessage().split("\\R")[0].trim();

            if (FIRST_FAILURE.compareAndSet(false, true)) {

                System.out.println();
                System.out.println("   first failure to open a policy, "
                        + "shown in full because every later one is "
                        + "reported by message alone :");
                e.printStackTrace(System.out);
                System.out.println();
            }

            record.pdfStatus = "viewer did not open : " + detail;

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
     * Reads the address of the document frame the viewer built.
     *
     * Only the address is read. What the frame displays cannot be
     * inspected: when the host does not resolve, the browser renders its
     * own error page inside the frame, and that page belongs to another
     * origin, so script in the parent page is refused access to it. The
     * address is enough, because the address is what the failure is
     * about.
     */
    @SuppressWarnings("unchecked")
    public Map<String, String> readRenderedViewer() {

        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const frame = document.getElementById('policy-pdf');"
                        + "return {"
                        + "  pdf: frame ? (frame.getAttribute('src') || '')"
                        + "             : ''"
                        + "};");

        Map<String, String> found = new LinkedHashMap<>();

        found.put("pdf", "");

        if (raw instanceof Map) {

            Map<String, Object> values = (Map<String, Object>) raw;

            if (values.get("pdf") != null) {

                found.put("pdf", String.valueOf(values.get("pdf")));
            }
        }

        return found;
    }

    /**
     * Reports, for each document address, whether its host resolves.
     *
     * This is a name lookup rather than a request through the browser,
     * because the failure being looked for is a name that does not
     * resolve at all. That is exactly what puts "server IP address could
     * not be found" in the frame where the document belongs. A lookup
     * answers it directly, in milliseconds, with no browser involved and
     * nothing that can time out.
     *
     * Every policy pointing at an unreachable host fails the same way,
     * so the answer is cached per host: one lookup covers thousands of
     * policies.
     */
    public static Map<String, String> checkDocumentHosts(
            List<String> urls) {

        Map<String, String> results = new LinkedHashMap<>();

        for (String url : urls) {

            if (url == null || url.trim().isEmpty()) {

                continue;
            }

            String address = url.trim();

            String host;

            try {

                host = new java.net.URI(address).getHost();

            } catch (Exception malformed) {

                results.put(address, "the address is not valid");

                continue;
            }

            if (host == null || host.isEmpty()) {

                results.put(address, "the address has no host");

                continue;
            }

            boolean resolves = HOST_RESOLVES.computeIfAbsent(host,
                    name -> {

                        try {

                            java.net.InetAddress.getByName(name);

                            return Boolean.TRUE;

                        } catch (java.net.UnknownHostException unknown) {

                            return Boolean.FALSE;
                        }
                    });

            results.put(address, resolves
                    ? "ok"
                    : "the document host does not exist : " + host);
        }

        return results;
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
    public Map<String, String> probeImages(List<String> urls,
                                           int batchSize, int concurrency) {

        String script =
                "const done = arguments[arguments.length - 1];"
                        + "const urls = arguments[0];"
                        + "const limit = arguments[1];"
                        + "const deadline = Date.now() + arguments[2];"
                        + "const load = (u) => new Promise(res => {"
                        + "  if (!u) { res({u: u, why: 'no address'});"
                        + "            return; }"
                        + "  const img = new Image();"
                        + "  const t = setTimeout(() => {"
                        + "    img.src = '';"
                        + "    res({u: u, why: 'timed out'});"
                        + "  }, " + PER_URL_TIMEOUT_MS + ");"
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
                        // Stop early rather than let the wall clock run
                        // past what the driver is prepared to wait for.
                        // Anything left is returned unchecked, which the
                        // caller can retry, and is far better than losing
                        // the whole sweep to a timeout.
                        + "    if (Date.now() > deadline) {"
                        + "      for (let j = i; j < urls.length; j++) {"
                        + "        out.push({u: urls[j],"
                        + "                  why: 'could not be checked'});"
                        + "      }"
                        + "      break;"
                        + "    }"
                        + "    const wave = urls.slice(i, i + limit);"
                        + "    out.push(...await Promise.all(wave.map(load)));"
                        + "    await new Promise(r => setTimeout(r, 120));"
                        + "  }"
                        + "  done(out);"
                        + "})();";

        return runProbe(urls, batchSize, concurrency, script);
    }

    /**
     * Requests document addresses and reports what came back.
     *
     * A document served from this site gives a readable status, so a
     * missing file can be told from a server that refused. A document
     * served from somewhere else cannot, and is reported as reachable
     * rather than working, because claiming more would be untrue.
     */
    public Map<String, String> probeDocuments(List<String> urls,
                                              int batchSize,
                                              int concurrency) {

        String script =
                "const done = arguments[arguments.length - 1];"
                        + "const urls = arguments[0];"
                        + "const limit = arguments[1];"
                        + "const deadline = Date.now() + arguments[2];"
                        + "const host = location.hostname;"
                        + "const one = async (u) => {"
                        + "  if (!u) return {u: u, why: 'no address'};"
                        + "  let sameOrigin = false;"
                        + "  try {"
                        + "    sameOrigin = new URL(u).hostname === host;"
                        + "  } catch (e) {"
                        + "    return {u: u, why: 'address is not valid'};"
                        + "  }"
                        // A fetch with no abort signal waits on the
                        // browser's own network timeout, which on a
                        // stalled host is minutes. One such address in a
                        // wave held up every wave behind it and took the
                        // whole sweep down. The controller puts a firm
                        // ceiling on each address instead.
                        + "  const controller = new AbortController();"
                        + "  const t = setTimeout(() => controller.abort(),"
                        + "                       " + PER_URL_TIMEOUT_MS + ");"
                        + "  try {"
                        + "    if (sameOrigin) {"
                        + "      const r = await fetch(u, {method: 'HEAD',"
                        + "                    signal: controller.signal});"
                        + "      return {u: u, why: r.ok ? 'ok'"
                        + "              : ('server said ' + r.status)};"
                        + "    }"
                        + "    await fetch(u, {mode: 'no-cors',"
                        + "                    signal: controller.signal});"
                        + "    return {u: u, why: 'reachable'};"
                        + "  } catch (e) {"
                        // An abort is a slow host, not a dead one, and
                        // saying so keeps a working but sluggish document
                        // out of the broken column.
                        + "    return {u: u, why: e && e.name === 'AbortError'"
                        + "            ? 'timed out'"
                        + "            : 'host could not be reached'};"
                        + "  } finally {"
                        + "    clearTimeout(t);"
                        + "  }"
                        + "};"
                        + "(async () => {"
                        + "  const out = [];"
                        + "  for (let i = 0; i < urls.length; i += limit) {"
                        + "    if (Date.now() > deadline) {"
                        + "      for (let j = i; j < urls.length; j++) {"
                        + "        out.push({u: urls[j],"
                        + "                  why: 'could not be checked'});"
                        + "      }"
                        + "      break;"
                        + "    }"
                        + "    const wave = urls.slice(i, i + limit);"
                        + "    out.push(...await Promise.all(wave.map(one)));"
                        + "    await new Promise(r => setTimeout(r, 150));"
                        + "  }"
                        + "  done(out);"
                        + "})();";

        return runProbe(urls, batchSize, concurrency, script);
    }

    /**
     * Runs a probe script over the addresses in bounded batches.
     *
     * Every limit here exists to keep one slow host from ending the run.
     * The script is given a deadline it reports back within, the driver
     * is given a longer one, and the whole call is wrapped, so the worst
     * case is a batch marked unchecked rather than a failed test after
     * the collection work is already done.
     */
    @SuppressWarnings("unchecked")
    private Map<String, String> runProbe(List<String> urls, int batchSize,
                                         int concurrency, String script) {

        Map<String, String> results = new LinkedHashMap<>();

        List<String> cleaned = new ArrayList<>();

        for (String url : urls) {

            // Addresses read out of the page arrive with stray line
            // breaks and spaces around them. Left alone they are sent to
            // the browser as written, fail to parse, and are reported as
            // invalid when the document is fine.
            if (url != null && !url.trim().isEmpty()) {

                cleaned.add(url.trim());
            }
        }

        if (cleaned.isEmpty()) {

            return results;
        }

        // The driver's own limit has to sit under the HTTP read timeout
        // of the client that talks to it, which is three minutes by
        // default. Asking the driver to wait longer than the client will
        // means the client gives up first, and the failure that reaches
        // the test is an unexplained TimeoutException from the HTTP layer
        // rather than a script timeout naming the script.
        driver.manage().timeouts()
                .scriptTimeout(Duration.ofMillis(DRIVER_SCRIPT_TIMEOUT_MS));

        int size = Math.max(1, Math.min(batchSize, MAX_BATCH));

        int waveSize = Math.max(1, concurrency);

        for (int start = 0; start < cleaned.size(); start += size) {

            List<String> batch = cleaned.subList(
                    start, Math.min(start + size, cleaned.size()));

            try {

                Object raw = ((JavascriptExecutor) driver).executeAsyncScript(
                        script, batch, waveSize, SCRIPT_DEADLINE_MS);

                if (raw == null) {

                    markUnchecked(results, batch);

                    continue;
                }

                for (Map<String, Object> row
                        : (List<Map<String, Object>>) raw) {

                    results.put(String.valueOf(row.get("u")),
                            String.valueOf(row.get("why")));
                }

            } catch (Exception e) {

                // Losing a batch is a gap in the report. Losing the run
                // throws away every policy already opened, which on this
                // sweep is the better part of an hour.
                System.out.println("   a batch of " + batch.size()
                        + " addresses could not be checked : "
                        + e.getClass().getSimpleName());

                markUnchecked(results, batch);

                recoverSession();
            }
        }

        return results;
    }

    private void markUnchecked(Map<String, String> results,
                               List<String> batch) {

        for (String url : batch) {

            results.putIfAbsent(url, "could not be checked");
        }
    }

    /**
     * A script that was abandoned mid flight can leave the tab busy, and
     * the batch after it then fails for a reason that has nothing to do
     * with its own addresses. Reloading the listing gives the next batch
     * a clean page to run against.
     */
    private void recoverSession() {

        try {

            driver.navigate().refresh();

            waitForListingReady(30);

        } catch (Exception ignored) {

            // If the session is beyond saving the next batch will say so
            // for itself, and it will be marked unchecked like this one.
        }
    }
}