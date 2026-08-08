package utilities;

import java.time.Duration;
import java.util.List;

import org.openqa.selenium.*;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.support.ui.*;

public class WaitUtils {

    // ================= VISIBILITY =================

    public static WebElement waitForVisibility(WebDriver driver, WebElement element) {
        return new WebDriverWait(driver, Duration.ofSeconds(60))
                .until(ExpectedConditions.visibilityOf(element));
    }

    public static WebElement waitForVisibility(WebDriver driver, By locator) {
        return new WebDriverWait(driver, Duration.ofSeconds(60))
                .until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    // ================= CLICKABLE =================

    public static WebElement waitForClickable(WebDriver driver, WebElement element) {
        return new WebDriverWait(driver, Duration.ofSeconds(60))
                .until(ExpectedConditions.elementToBeClickable(element));
    }

    public static WebElement waitForClickable(WebDriver driver, By locator) {
        return new WebDriverWait(driver, Duration.ofSeconds(60))
                .until(ExpectedConditions.elementToBeClickable(locator));
    }

    // ================= URL =================

    public static void waitForUrlContains(WebDriver driver, String text) {
        new WebDriverWait(driver, Duration.ofSeconds(60))
                .until(ExpectedConditions.urlContains(text));
    }

    // ================= LOADER =================

    public static void waitForInvisibilityOfLoader(WebDriver driver, WebElement loader) {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(60))
                    .until(ExpectedConditions.invisibilityOf(loader));
        } catch (Exception ignored) {}
    }

    // ================= PAGE LOAD =================

    public static void waitForPageLoadComplete(WebDriver driver) {
        new WebDriverWait(driver, Duration.ofSeconds(40))
                .until(d ->
                        ((JavascriptExecutor) d)
                                .executeScript("return document.readyState")
                                .equals("complete"));
    }

    // ================= TEXT CHANGE =================

    public static void waitForTextToChange(WebDriver driver, WebElement element, String oldText) {
        new WebDriverWait(driver, Duration.ofSeconds(40))
                .until(d -> !element.getText().trim().equals(oldText));
    }

    // ================= LIST LOAD =================

    public static void waitForListToLoad(WebDriver driver, List<WebElement> elements) {
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .until(d -> elements != null && !elements.isEmpty());
    }

    public static void waitForStaleness(WebDriver driver, WebElement element) {
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .until(ExpectedConditions.stalenessOf(element));
    }

    // ================= WINDOWS =================

    public static void waitForNumberOfWindows(WebDriver driver, int count) {
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(ExpectedConditions.numberOfWindowsToBe(count));
    }

    // ================= FIRST VISIBLE OF MANY =================
    //
    // Some sections of the homepage are rendered more than once, so the
    // first match in the DOM may be hidden. visibilityOfElementLocated
    // only ever inspects the first match and would time out, so walk the
    // whole list and return the first element actually on screen.

    public static WebElement waitForFirstVisible(WebDriver driver, By locator) {

        return new WebDriverWait(driver, Duration.ofSeconds(30))
                .ignoring(StaleElementReferenceException.class)
                .until(d -> {

                    for (WebElement element : d.findElements(locator)) {

                        try {

                            if (element.isDisplayed()) {

                                return element;
                            }

                        } catch (StaleElementReferenceException e) {

                            // The page re-rendered between finding this
                            // element and asking about it. Move on and let
                            // the next poll re-find everything.
                            return null;
                        }
                    }

                    return null;
                });
    }

    // ================= ATTRIBUTE =================
    //
    // getDomAttribute returns the value as authored in the markup rather
    // than the browser-resolved one. For href that is the difference
    // between "./data-catalogue#?sector=MSME" and the full absolute URL.

    public static void waitForDomAttributeContains(WebDriver driver,
                                                   By locator,
                                                   String attribute,
                                                   String value) {

        new WebDriverWait(driver, Duration.ofSeconds(30))
                .ignoring(StaleElementReferenceException.class)
                .until(d -> {

                    for (WebElement element : d.findElements(locator)) {

                        try {

                            String actual =
                                    element.getDomAttribute(attribute);

                            if (actual != null && actual.contains(value)) {

                                return true;
                            }

                        } catch (StaleElementReferenceException e) {

                            return false;
                        }
                    }

                    return false;
                });
    }

    // ================= PROPERTY =================
    //
    // A select's current selection lives in the value property, not in an
    // attribute, so getDomAttribute would keep returning the original
    // markup and never reflect the change.

    public static void waitForDomPropertyEquals(WebDriver driver,
                                                By locator,
                                                String property,
                                                String value) {

        new WebDriverWait(driver, Duration.ofSeconds(30))
                .ignoring(StaleElementReferenceException.class)
                .until(d -> {

                    for (WebElement element : d.findElements(locator)) {

                        try {

                            if (!element.isDisplayed()) {

                                continue;
                            }

                            if (value.equals(
                                    element.getDomProperty(property))) {

                                return true;
                            }

                        } catch (StaleElementReferenceException e) {

                            return false;
                        }
                    }

                    return false;
                });
    }

    // ================= STABLE COUNT =================
    //
    // D3 renders the donut in more than one pass. Waiting for the count
    // to reach the expected value and then hold it for one further poll
    // avoids reading the chart mid render.

    public static void waitForStableCount(WebDriver driver,
                                          By locator,
                                          int expected) {

        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(d -> {

                    if (d.findElements(locator).size() != expected) {

                        return false;
                    }

                    try {
                        Thread.sleep(250);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }

                    return d.findElements(locator).size() == expected;
                });
    }
}