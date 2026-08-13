package utilities;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import io.github.bonigarcia.wdm.WebDriverManager;

/**
 * Supplies a WebDriver per thread.
 *
 * The driver is held in a ThreadLocal rather than a static field. With a
 * single static driver, running classes in parallel would give every
 * thread the same browser, and they would navigate away from each other
 * mid test in ways that look like random failures rather than a
 * configuration problem. A ThreadLocal gives each thread its own browser
 * and keeps the calling code unchanged.
 *
 * Each parallel thread is a full Chrome process, so thread-count in
 * testng.xml should stay within what the machine can carry. Four to six
 * is usually the sensible range on a developer machine.
 */
public class DriverFactory {

    private static final ThreadLocal<WebDriver> DRIVER =
            new ThreadLocal<>();

    /**
     * Set up the driver manager once for the whole run rather than once
     * per thread, since several threads calling it at the same time can
     * race over the same cached binary.
     */
    private static boolean managerReady = false;

    private static synchronized void prepareDriverManager() {

        if (!managerReady) {

            WebDriverManager.chromedriver().setup();

            managerReady = true;
        }
    }

    public static WebDriver getDriver() {

        if (DRIVER.get() == null) {

            DRIVER.set(createDriver());
        }

        return DRIVER.get();
    }

    private static WebDriver createDriver() {

        prepareDriverManager();

        ChromeOptions options = new ChromeOptions();

        // Headless is a setting rather than the default, because a run
        // you are watching is far easier to debug than one you are not.
        // It matters for the long sweeps: with no window on screen, a
        // stray click or a locked session cannot steal focus and break an
        // interaction hours into a run.
        String headlessSetting = ConfigReader.getProperty("headless");

        boolean headless = headlessSetting != null
                && Boolean.parseBoolean(headlessSetting.trim());

        // EAGER returns once the DOM is parsed rather than waiting for
        // every image, font and third party script. Several pages here
        // render charts and maps whose load event arrives long after the
        // page is usable, or not at all if one asset stalls.
        options.setPageLoadStrategy(PageLoadStrategy.EAGER);

        if (headless) {

            options.addArguments("--headless=new");

            // A headless Chrome has no screen to be maximised against and
            // defaults to a narrow window. On this site a narrow viewport
            // collapses the navigation into a hamburger and drops columns
            // out of the tables, so tests fail on elements that are
            // present and correct in a real browser. The size is set
            // explicitly instead.
            options.addArguments("--window-size=1920,1080");

            // Chrome throttles timers and network work in tabs it thinks
            // are in the background. Headless windows are never in the
            // foreground, so without this the probe waves slow to a crawl
            // and start reporting healthy addresses as timed out.
            options.addArguments(
                    "--disable-background-timer-throttling");
            options.addArguments(
                    "--disable-backgrounding-occluded-windows");
            options.addArguments(
                    "--disable-renderer-backgrounding");

        } else {

            options.addArguments("--start-maximized");
        }

        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--disable-gpu");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-extensions");
        options.addArguments("--disable-popup-blocking");
        options.addArguments("--remote-allow-origins=*");

        // Downloads go to a known folder without a prompt, so the profile
        // download tests can check what arrived. Each thread writes to the
        // same folder, which is fine because the tests match on files
        // appearing rather than on an exact name.
        // DownloadUtils resolves the folder from config.properties, or
        // falls back to one inside the project, so downloads always have
        // somewhere known to land rather than depending on a setting that
        // may not have been made.
        Map<String, Object> prefs = new HashMap<>();

        prefs.put("download.default_directory",
                DownloadUtils.getDownloadPath());
        prefs.put("download.prompt_for_download", false);
        prefs.put("download.directory_upgrade", true);
        prefs.put("safebrowsing.enabled", true);

        // Without this Chrome opens a PDF in its own viewer instead of
        // saving it, and nothing ever reaches the folder.
        prefs.put("plugins.always_open_pdf_externally", true);

        options.setExperimentalOption("prefs", prefs);

        WebDriver driver = new ChromeDriver(options);

        // Maximising a headless window undoes the size set above and can
        // hand back a viewport of a few hundred pixels.
        if (!headless) {

            driver.manage().window().maximize();
        }

        // NOTE - no implicit wait on purpose.
        //
        // Mixing an implicit wait with explicit WebDriverWait makes any
        // findElements call that legitimately returns nothing block for
        // the full implicit timeout. Inside a polling lambda that turns a
        // thirty second explicit wait into roughly three polls instead of
        // sixty. WaitUtils handles this per condition instead.

        driver.manage().timeouts().pageLoadTimeout(
                Duration.ofSeconds(
                        Long.parseLong(
                                ConfigReader.getProperty("page.load.timeout"))));

        driver.manage().timeouts().scriptTimeout(
                Duration.ofSeconds(60));

        return driver;
    }

    /**
     * Quits the browser belonging to the calling thread and clears the
     * slot. Removing the entry matters, since a thread is reused for
     * later classes and would otherwise be handed a dead driver.
     */
    public static void quitDriver() {

        WebDriver driver = DRIVER.get();

        if (driver != null) {

            try {

                driver.quit();

            } catch (Exception ignored) {

                // A driver that has already died throws on quit. There is
                // nothing useful to do, and letting it propagate would
                // mask the real failure in the test itself.

            } finally {

                DRIVER.remove();
            }
        }
    }
}