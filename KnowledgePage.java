package pom;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import utilities.ActionUtils;
import utilities.WaitUtils;

public class KnowledgePage {

    WebDriver driver;

    public KnowledgePage(WebDriver driver) {
        this.driver = driver;
    }

    // ==========================
    // Locators
    // ==========================

    private By knowledgeMenu =
            By.xpath("//a[.//span[normalize-space()='Knowledge']]");

    private By bestPractices =
            By.xpath("//a[@href='./best-practice-landing']");

    private By policy =
            By.xpath("//a[@href='./policy_landing_page']");

    private By data =
            By.xpath("//a[@href='./data-landing']");

    private By starterKits =
            By.xpath("//a[@href='starter_kits']");

    // ==========================
    // Open Knowledge Menu
    // ==========================

    public void openKnowledgeMenu() {

        WebElement menu =
                WaitUtils.waitForClickable(driver,
                        driver.findElement(knowledgeMenu));

        ActionUtils.safeClick(driver, menu);

        WaitUtils.waitForVisibility(driver,
                driver.findElement(bestPractices));
    }

    // ==========================
    // Visibility
    // ==========================

    public boolean isKnowledgeDropdownDisplayed() {

        openKnowledgeMenu();

        return driver.findElement(bestPractices).isDisplayed();
    }

    public boolean isBestPracticesDisplayed() {

        openKnowledgeMenu();

        return driver.findElement(bestPractices).isDisplayed();
    }

    public boolean isPolicyDisplayed() {

        openKnowledgeMenu();

        return driver.findElement(policy).isDisplayed();
    }

    public boolean isDataDisplayed() {

        openKnowledgeMenu();

        return driver.findElement(data).isDisplayed();
    }

    public boolean isStarterKitsDisplayed() {

        openKnowledgeMenu();

        return driver.findElement(starterKits).isDisplayed();
    }

    // ==========================
    // Click Methods
    // ==========================

    public void clickBestPractices() {

        openKnowledgeMenu();

        ActionUtils.safeClick(driver,
                WaitUtils.waitForClickable(driver,
                        driver.findElement(bestPractices)));
    }

    public void clickPolicy() {

        openKnowledgeMenu();

        ActionUtils.safeClick(driver,
                WaitUtils.waitForClickable(driver,
                        driver.findElement(policy)));
    }

    public void clickData() {

        openKnowledgeMenu();

        ActionUtils.safeClick(driver,
                WaitUtils.waitForClickable(driver,
                        driver.findElement(data)));
    }

    public void clickStarterKits() {

        openKnowledgeMenu();

        ActionUtils.safeClick(driver,
                WaitUtils.waitForClickable(driver,
                        driver.findElement(starterKits)));
    }

}