package utilities;

import java.util.concurrent.atomic.AtomicInteger;

import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.ElementNotInteractableException;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriverException;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

/**
 * Retries a failed test, but only when the failure looks like the
 * environment rather than the product.
 *
 * An assertion that failed will fail again. Retrying it changes nothing
 * except the time the suite takes, and on this suite that matters: the
 * catalogue image audit runs for around twenty minutes, so retrying it
 * after a legitimate finding costs forty minutes to be told the same
 * thing twice. Worse, a retry on a genuine defect can turn a red result
 * green if the underlying data happens to shift between attempts, which
 * hides exactly what the test was written to catch.
 *
 * A stale element, a click that landed on an overlay, or a renderer that
 * timed out are different. Those come from the browser and the network,
 * they pass on a second attempt, and they are worth absorbing.
 *
 * The counter is an AtomicInteger because TestNG reuses one analyzer
 * instance across every row of a data provider, and with the suite
 * running classes in parallel those rows can be touched from more than
 * one thread.
 */
public class RetryAnalyzer implements IRetryAnalyzer {

    private final AtomicInteger attempts = new AtomicInteger(0);

    private static final int MAX_RETRIES = 1;

    @Override
    public boolean retry(ITestResult result) {

        Throwable cause = result.getThrowable();

        if (!isWorthRetrying(cause)) {

            attempts.set(0);

            return false;
        }

        if (attempts.incrementAndGet() <= MAX_RETRIES) {

            System.out.println("Retrying "
                    + result.getTestClass().getRealClass().getSimpleName()
                    + "." + result.getMethod().getMethodName()
                    + " | attempt " + attempts.get()
                    + " | cause : "
                    + (cause == null
                            ? "unknown"
                            : cause.getClass().getSimpleName()));

            return true;
        }

        // Reset before giving up, so the next data provider row starts
        // with its own budget rather than inheriting a spent one.
        attempts.set(0);

        return false;
    }

    /**
     * Whether a failure is the kind that a second attempt can clear.
     *
     * An AssertionError means the page said something the test did not
     * expect, and it will say the same thing again.
     */
    private boolean isWorthRetrying(Throwable cause) {

        if (cause == null) {

            return false;
        }

        if (cause instanceof AssertionError) {

            return false;
        }

        if (cause instanceof StaleElementReferenceException
                || cause instanceof ElementClickInterceptedException
                || cause instanceof ElementNotInteractableException
                || cause instanceof NoSuchElementException
                || cause instanceof TimeoutException) {

            return true;
        }

        // A renderer that stopped responding, or a session that dropped,
        // surfaces as a plain WebDriverException carrying a message
        // rather than a dedicated type.
        if (cause instanceof WebDriverException) {

            String message = cause.getMessage();

            if (message == null) {

                return false;
            }

            String lower = message.toLowerCase();

            return lower.contains("timed out receiving message from renderer")
                    || lower.contains("session deleted")
                    || lower.contains("disconnected")
                    || lower.contains("chrome not reachable")
                    || lower.contains("target frame detached")
                    || lower.contains("err_connection")
                    || lower.contains("err_network");
        }

        return false;
    }
}