package utilities;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;

public class ActionUtils {

    public static void click(WebDriver driver, WebElement element) {
        new Actions(driver).moveToElement(element).click().build().perform();
    }

    public static void doubleClick(WebDriver driver, WebElement element) {
        new Actions(driver).doubleClick(element).build().perform();
    }

    public static void rightClick(WebDriver driver, WebElement element) {
        new Actions(driver).contextClick(element).build().perform();
    }

    public static void moveToElement(WebDriver driver, WebElement element) {
        new Actions(driver).moveToElement(element).perform();
    }

    public static void dragAndDrop(WebDriver driver, WebElement source, WebElement target) {
        new Actions(driver).dragAndDrop(source, target).perform();
    }

    public static void sendKeys(WebDriver driver, WebElement element, String text) {
        new Actions(driver).moveToElement(element).click().sendKeys(text).perform();
    }
    
    public static void safeClick(WebDriver driver, WebElement element) {

        WaitUtils.waitForClickable(driver, element);


        try {
            element.click();
        } catch (Exception e) {

            JavascriptExecutor js = (JavascriptExecutor) driver;
            js.executeScript("arguments[0].click();", element);
        }
    }
}