package testcases;

import org.testng.Assert;
import org.testng.annotations.Test;

import base.BaseTest;
import pom.NavbarPage;

public class NavbarTest extends BaseTest {

    NavbarPage navbar;

    @Test(priority = 1)
    public void verifyNavbarElementsVisible() {

        navbar = new NavbarPage(driver);

        Assert.assertTrue(navbar.isLogoDisplayed(), "Logo is not displayed");
        Assert.assertTrue(navbar.isHomeDisplayed(), "Home is not displayed");
        Assert.assertTrue(navbar.isKnowledgeDisplayed(), "Knowledge is not displayed");
        Assert.assertTrue(navbar.isSectorsDisplayed(), "Sectors is not displayed");
        Assert.assertTrue(navbar.isStatesDisplayed(), "States is not displayed");
        Assert.assertTrue(navbar.isProgrammesDisplayed(), "Programmes is not displayed");
        Assert.assertTrue(navbar.isToolsDisplayed(), "Tools is not displayed");
        Assert.assertTrue(navbar.isSearchDisplayed(), "Search icon is not displayed");
        Assert.assertTrue(navbar.isLanguageDisplayed(), "Language is not displayed");
        Assert.assertTrue(navbar.isLoginDisplayed(), "Login is not displayed");
        Assert.assertTrue(navbar.isAISarthiDisplayed(), "AI Sarthi is not displayed");
        Assert.assertTrue(navbar.isZoomInDisplayed(), "Zoom In is not displayed");
        Assert.assertTrue(navbar.isZoomOutDisplayed(), "Zoom Out is not displayed");
    }

    @Test(priority = 2)
    public void verifyNavbarElementsEnabled() {

        navbar = new NavbarPage(driver);

        Assert.assertTrue(navbar.isHomeEnabled());
        Assert.assertTrue(navbar.isKnowledgeEnabled());
        Assert.assertTrue(navbar.isSectorsEnabled());
        Assert.assertTrue(navbar.isStatesEnabled());
        Assert.assertTrue(navbar.isProgrammesEnabled());
        Assert.assertTrue(navbar.isToolsEnabled());
        Assert.assertTrue(navbar.isSearchEnabled());
        Assert.assertTrue(navbar.isLanguageEnabled());
        Assert.assertTrue(navbar.isLoginEnabled());
        Assert.assertTrue(navbar.isAISarthiEnabled());
        Assert.assertTrue(navbar.isZoomInEnabled());
        Assert.assertTrue(navbar.isZoomOutEnabled());
    }

    @Test(priority = 3)
    public void verifyHomeNavigation() {

        navbar = new NavbarPage(driver);

        navbar.clickHome();

        Assert.assertTrue(
                driver.getCurrentUrl().contains("nitiforstates")
                        || driver.getCurrentUrl().contains("nfs.negdtech.in"),
                "Home navigation failed");
    }

    @Test(priority = 4)
    public void verifyKnowledgeDropdownOpens() {

        navbar = new NavbarPage(driver);

        navbar.hoverKnowledge();

        Assert.assertTrue(navbar.isKnowledgeDisplayed());
    }

    @Test(priority = 5)
    public void verifyStatesDropdownOpens() {

        navbar = new NavbarPage(driver);

        navbar.hoverStates();

        Assert.assertTrue(navbar.isStatesDisplayed());
    }

    @Test(priority = 6)
    public void verifyToolsDropdownOpens() {

        navbar = new NavbarPage(driver);

        navbar.hoverTools();

        Assert.assertTrue(navbar.isToolsDisplayed());
    }

    @Test(priority = 7)
    public void verifyLanguageDropdown() {

        navbar = new NavbarPage(driver);

        navbar.clickLanguage();

        Assert.assertTrue(navbar.isLanguageDropdownOpened());
    }

    @Test(priority = 8)
    public void verifyLoginNavigation() {

        navbar = new NavbarPage(driver);

        navbar.clickLogin();

        Assert.assertTrue(
                driver.getCurrentUrl().contains("nfs_login"),
                "Login page did not open");
    }

}