package testcases;

import org.testng.Assert;
import org.testng.annotations.Test;

import base.BaseTest;
import pom.KnowledgePage;

public class KnowledgeTest extends BaseTest {

    @Test(priority = 1)
    public void verifyKnowledgeDropdownDisplayed() {

        KnowledgePage knowledge = new KnowledgePage(driver);

        Assert.assertTrue(
                knowledge.isKnowledgeDropdownDisplayed(),
                "Knowledge dropdown is not displayed");
    }

    @Test(priority = 2)
    public void verifyBestPracticesVisible() {

        KnowledgePage knowledge = new KnowledgePage(driver);

        Assert.assertTrue(
                knowledge.isBestPracticesDisplayed(),
                "Best Practices is not displayed");
    }

    @Test(priority = 3)
    public void verifyPolicyVisible() {

        KnowledgePage knowledge = new KnowledgePage(driver);

        Assert.assertTrue(
                knowledge.isPolicyDisplayed(),
                "Policy is not displayed");
    }

    @Test(priority = 4)
    public void verifyDataVisible() {

        KnowledgePage knowledge = new KnowledgePage(driver);

        Assert.assertTrue(
                knowledge.isDataDisplayed(),
                "Data is not displayed");
    }

    @Test(priority = 5)
    public void verifyStarterKitsVisible() {

        KnowledgePage knowledge = new KnowledgePage(driver);

        Assert.assertTrue(
                knowledge.isStarterKitsDisplayed(),
                "Starter Kits is not displayed");
    }

    @Test(priority = 6)
    public void verifyBestPracticesNavigation() {

        KnowledgePage knowledge = new KnowledgePage(driver);

        knowledge.clickBestPractices();

        Assert.assertTrue(
                driver.getCurrentUrl().contains("best-practice"),
                "Best Practices page did not open");
    }

    @Test(priority = 7)
    public void verifyPolicyNavigation() {

        KnowledgePage knowledge = new KnowledgePage(driver);

        knowledge.clickPolicy();

        Assert.assertTrue(
                driver.getCurrentUrl().contains("policy"),
                "Policy page did not open");
    }

    @Test(priority = 8)
    public void verifyDataNavigation() {

        KnowledgePage knowledge = new KnowledgePage(driver);

        knowledge.clickData();

        Assert.assertTrue(
                driver.getCurrentUrl().contains("data"),
                "Data page did not open");
    }

    @Test(priority = 9)
    public void verifyStarterKitsNavigation() {

        KnowledgePage knowledge = new KnowledgePage(driver);

        knowledge.clickStarterKits();

        Assert.assertTrue(
                driver.getCurrentUrl().contains("starter"),
                "Starter Kits page did not open");
    }

}