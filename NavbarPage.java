package pom;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.PageFactory;

import utilities.ActionUtils;
import utilities.WaitUtils;

public class NavbarPage {

    private WebDriver driver;

    public NavbarPage(WebDriver driver) {

        this.driver = driver;
        PageFactory.initElements(driver, this);
    }

    // ==========================================
    // Logo
    // ==========================================

    @FindBy(css = "a.navbar-brand")
    private WebElement logo;

    // ==========================================
    // Main Navigation
    // ==========================================

    @FindBy(id = "navbar_home")
    private WebElement home;

    @FindBy(xpath = "//a[@id='navbar_knowledge']//span[text()='Knowledge']")
    private WebElement knowledge;

    @FindBy(xpath = "//a[contains(@class,'dropdown-toggle')]//span[text()='Sectors']")
    private WebElement sectors;

    @FindBy(xpath = "//a[contains(@class,'dropdown-toggle')]//span[text()='States']")
    private WebElement states;

    @FindBy(id = "navbar_prog")
    private WebElement programmes;

    @FindBy(xpath = "//span[text()='Tools']/parent::a")
    private WebElement tools;

    // ==========================================
    // Header Actions
    // ==========================================

    @FindBy(id = "openModal")
    private WebElement aiSarthi;

    @FindBy(css = "img.search-1")
    private WebElement searchIcon;

    @FindBy(id = "selectedLang")
    private WebElement language;

    @FindBy(css = ".header-login-btn")
    private WebElement login;

    @FindBy(id = "header_zoomIn")
    private WebElement zoomIn;

    @FindBy(id = "header_zoomOut")
    private WebElement zoomOut;

    // ==========================================
    // Visibility Methods
    // ==========================================

    public boolean isLogoDisplayed() {

        return WaitUtils.waitForVisibility(driver, logo).isDisplayed();
    }

    public boolean isHomeDisplayed() {

        return WaitUtils.waitForVisibility(driver, home).isDisplayed();
    }

    public boolean isKnowledgeDisplayed() {

        return WaitUtils.waitForVisibility(driver, knowledge).isDisplayed();
    }

    public boolean isSectorsDisplayed() {

        return WaitUtils.waitForVisibility(driver, sectors).isDisplayed();
    }

    public boolean isStatesDisplayed() {

        return WaitUtils.waitForVisibility(driver, states).isDisplayed();
    }

    public boolean isProgrammesDisplayed() {

        return WaitUtils.waitForVisibility(driver, programmes).isDisplayed();
    }

    public boolean isToolsDisplayed() {

        return WaitUtils.waitForVisibility(driver, tools).isDisplayed();
    }

    public boolean isAISarthiDisplayed() {

        return WaitUtils.waitForVisibility(driver, aiSarthi).isDisplayed();
    }

    public boolean isSearchDisplayed() {

        return WaitUtils.waitForVisibility(driver, searchIcon).isDisplayed();
    }

    public boolean isLanguageDisplayed() {

        return WaitUtils.waitForVisibility(driver, language).isDisplayed();
    }

    public boolean isLoginDisplayed() {

        return WaitUtils.waitForVisibility(driver, login).isDisplayed();
    }

    public boolean isZoomInDisplayed() {

        return WaitUtils.waitForVisibility(driver, zoomIn).isDisplayed();
    }

    public boolean isZoomOutDisplayed() {

        return WaitUtils.waitForVisibility(driver, zoomOut).isDisplayed();
    }

    // ==========================================
    // Hover Methods
    // ==========================================

    public void hoverKnowledge() {

        ActionUtils.moveToElement(driver,
                WaitUtils.waitForVisibility(driver, knowledge));
    }

    public void hoverSectors() {

        ActionUtils.moveToElement(driver,
                WaitUtils.waitForVisibility(driver, sectors));
    }

    public void hoverStates() {

        ActionUtils.moveToElement(driver,
                WaitUtils.waitForVisibility(driver, states));
    }

    public void hoverProgrammes() {

        ActionUtils.moveToElement(driver,
                WaitUtils.waitForVisibility(driver, programmes));
    }

    public void hoverTools() {

        ActionUtils.moveToElement(driver,
                WaitUtils.waitForVisibility(driver, tools));
    }

    // ==========================================
    // Utility Methods
    // ==========================================

    public String getCurrentUrl() {

        return driver.getCurrentUrl();
    }

    public String getPageTitle() {

        return driver.getTitle();
    }
    
 // ==========================================
 // Click Methods
 // ==========================================

 public void clickLogo() {

     ActionUtils.safeClick(
             driver,
             WaitUtils.waitForClickable(driver, logo));
 }

 public void clickHome() {

     ActionUtils.safeClick(
             driver,
             WaitUtils.waitForClickable(driver, home));
 }

 public void clickKnowledge() {

     ActionUtils.safeClick(
             driver,
             WaitUtils.waitForClickable(driver, knowledge));
 }

 public void clickSectors() {

     ActionUtils.safeClick(
             driver,
             WaitUtils.waitForClickable(driver, sectors));
 }

 public void clickStates() {

     ActionUtils.safeClick(
             driver,
             WaitUtils.waitForClickable(driver, states));
 }

 public void clickProgrammes() {

     ActionUtils.safeClick(
             driver,
             WaitUtils.waitForClickable(driver, programmes));
 }

 public void clickTools() {

     ActionUtils.safeClick(
             driver,
             WaitUtils.waitForClickable(driver, tools));
 }

 public void clickAISarthi() {

     ActionUtils.safeClick(
             driver,
             WaitUtils.waitForClickable(driver, aiSarthi));
 }

 public void clickSearch() {

     ActionUtils.safeClick(
             driver,
             WaitUtils.waitForClickable(driver, searchIcon));
 }

 public void clickLanguage() {

     ActionUtils.safeClick(
             driver,
             WaitUtils.waitForClickable(driver, language));
 }

 public void clickLogin() {

     ActionUtils.safeClick(
             driver,
             WaitUtils.waitForClickable(driver, login));
 }

 public void clickZoomIn() {

     ActionUtils.safeClick(
             driver,
             WaitUtils.waitForClickable(driver, zoomIn));
 }

 public void clickZoomOut() {

     ActionUtils.safeClick(
             driver,
             WaitUtils.waitForClickable(driver, zoomOut));
 }

 // ==========================================
 // Enabled Verification
 // ==========================================

 public boolean isHomeEnabled() {

     return WaitUtils.waitForVisibility(driver, home).isEnabled();
 }

 public boolean isKnowledgeEnabled() {

     return WaitUtils.waitForVisibility(driver, knowledge).isEnabled();
 }

 public boolean isSectorsEnabled() {

     return WaitUtils.waitForVisibility(driver, sectors).isEnabled();
 }

 public boolean isStatesEnabled() {

     return WaitUtils.waitForVisibility(driver, states).isEnabled();
 }

 public boolean isProgrammesEnabled() {

     return WaitUtils.waitForVisibility(driver, programmes).isEnabled();
 }

 public boolean isToolsEnabled() {

     return WaitUtils.waitForVisibility(driver, tools).isEnabled();
 }

 public boolean isLoginEnabled() {

     return WaitUtils.waitForVisibility(driver, login).isEnabled();
 }

 public boolean isSearchEnabled() {

     return WaitUtils.waitForVisibility(driver, searchIcon).isEnabled();
 }

 public boolean isLanguageEnabled() {

     return WaitUtils.waitForVisibility(driver, language).isEnabled();
 }

 public boolean isAISarthiEnabled() {

     return WaitUtils.waitForVisibility(driver, aiSarthi).isEnabled();
 }

 public boolean isZoomInEnabled() {

     return WaitUtils.waitForVisibility(driver, zoomIn).isEnabled();
 }

 public boolean isZoomOutEnabled() {

     return WaitUtils.waitForVisibility(driver, zoomOut).isEnabled();
 }

 // ==========================================
 // Navigation Verification
 // ==========================================

 public boolean isOnHomePage() {

     return driver.getCurrentUrl().equalsIgnoreCase("https://nfs.negdtech.in/")
             || driver.getCurrentUrl().equalsIgnoreCase("https://www.nitiforstates.gov.in/");
 }

 public boolean isLoginPageOpened() {

     return driver.getCurrentUrl().contains("nfs_login");
 }

 public boolean isLanguageDropdownOpened() {

     return driver.findElements(
             org.openqa.selenium.By.cssSelector("ul.dropdown-menu"))
             .size() > 0;
 }

}

