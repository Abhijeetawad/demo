package base;

import org.openqa.selenium.WebDriver;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

import utilities.ConfigReader;
import utilities.DriverFactory;

public class BaseTest {

    protected WebDriver driver;

    @BeforeMethod
    public void setUp() {

        driver = DriverFactory.getDriver();

        driver.get(ConfigReader.getApplicationUrl());

        driver.manage().window().maximize();
    }

    @AfterMethod
    public void tearDown() {

        DriverFactory.quitDriver();
    }

    public WebDriver getDriver() {

        return driver;
    }
}