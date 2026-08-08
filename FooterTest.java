package testcases;

import java.util.List;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import base.BaseTest;
import pom.FooterPage;

public class FooterTest extends BaseTest {

    // =====================================================
    // Data
    // =====================================================

    /**
     * Internal footer links, taken from the live DOM rather than from the
     * page source, which contains a large block of commented out markup.
     * Columns are { link text, expected route fragment }.
     */
    @DataProvider(name = "internalLinks")
    public Object[][] internalLinks() {

        return new Object[][] {
                { "Explore All Best Practices", "best-practice-explore" },
                { "Explore Data",               "data-landing" },
                { "Sector Profile",             "sector_scorecard_profile" },
                { "State Profile",              "state_scorecard_profile" },
                { "District Profile",           "district_scorecard_profile" },
                { "Data Catalogue",             "data-catalogue" },
                { "Policy Repository",          "policy_repository_page" },
                { "Policy-at a Glance",         "policy_landing_page" },
                { "Sector-at a Glance",         "policy_landing_page" },
                { "Starter Kits",               "starter_kits" },
                { "Workshops",                  "workshop" },
                { "Trainings",                  "trainings" },
                { "Workspace",                  "workspace_public" }
        };
    }

    /**
     * External links are asserted from their href and target only. Their
     * destinations are third party sites, so visiting them would tie this
     * suite's health to systems outside the product.
     *
     * Columns are { description, distinguishing href fragment }. The
     * fragments must be distinct, since abp.championsofchange.gov.in is a
     * substring of neither but championsofchange.gov.in is a substring of
     * the ABP host, which would let one link satisfy two rows.
     */
    @DataProvider(name = "externalLinks")
    public Object[][] externalLinks() {

        return new Object[][] {
                { "Block Profile",                     "abp.championsofchange.gov.in/block_profile" },
                { "Area Development Strategy Tool",    "niti.pmgatishakti.gov.in" },
                { "Aspirational Districts Programmes", "championsofchange.gov.in/site/coc-home" },
                { "Aspirational Blocks Programmes",    "http://abp.championsofchange.gov.in" },
                { "State Support Mission",             "niti.gov.in/state-support-mission" }
        };
    }

    @DataProvider(name = "socialDomains")
    public Object[][] socialDomains() {

        return new Object[][] {
                { "facebook.com" },
                { "twitter.com" },
                { "instagram.com" },
                { "linkedin.com" },
                { "youtube.com" },
                { "whatsapp.com" }
        };
    }

    private static final String[] EXPECTED_SECTORS = {
            "Agriculture & Allied Services",
            "Manufacturing",
            "Water & WASH",
            "Health & Nutrition",
            "Urbanization",
            "Skilling Livelihoods & Labour Welfare",
            "MSME",
            "Energy",
            "Education",
            "Tourism"
    };

    // =====================================================
    // Structure
    // =====================================================

    @Test(priority = 1)
    public void verifyFooterPresent() {

        FooterPage footer = new FooterPage(driver);

        Assert.assertTrue(footer.isFooterPresent(),
                "Footer root could not be located in the DOM");
    }

    @Test(priority = 2)
    public void verifyBrandingAndDisclaimers() {

        FooterPage footer = new FooterPage(driver);

        Assert.assertTrue(footer.isLogoDisplayed(),
                "Footer logo is not displayed");

        Assert.assertTrue(footer.isLegalDisclaimerDisplayed(),
                "Legal Disclaimer heading is not displayed");

        Assert.assertTrue(footer.isContentDisclaimerDisplayed(),
                "Content Disclaimer heading is not displayed");
    }

    @Test(priority = 3)
    public void verifyColumnHeadingsPresent() {

        FooterPage footer = new FooterPage(driver);

        String[] headings = {
                "Best Practices", "Data", "Policies",
                "Our Programmes", "Sectors"
        };

        for (String heading : headings) {

            Assert.assertTrue(footer.isColumnHeadingPresent(heading),
                    "Footer column heading missing : " + heading);
        }
    }

    @Test(priority = 4)
    public void verifyVisitorCounterShowsANumber() {

        FooterPage footer = new FooterPage(driver);

        Assert.assertTrue(footer.isVisitorCountDisplayed(),
                "Visitor counter is not displayed");

        String digits = footer.getVisitorCountDigits();

        Assert.assertFalse(digits.isEmpty(),
                "Visitor counter is not a readable number");

        Assert.assertTrue(Long.parseLong(digits) > 0,
                "Visitor counter reads zero");
    }

    // =====================================================
    // Link audit
    // =====================================================

    /**
     * Runs before the other audits on purpose. If the footer cannot be
     * located, the link list comes back empty and any "no bad links"
     * assertion would pass while proving nothing. Establishing that links
     * were actually found first stops that false green.
     */
    @Test(priority = 5)
    public void verifyFooterLinksWereFound() {

        FooterPage footer = new FooterPage(driver);

        int count = footer.getFooterLinkCount();

        Assert.assertTrue(count >= 35,
                "Footer link count is too low to be the real footer : "
                        + count);
    }

    @Test(priority = 6, dependsOnMethods = "verifyFooterLinksWereFound")
    public void verifyNoDeadLinksInFooter() {

        FooterPage footer = new FooterPage(driver);

        List<String> dead = footer.getDeadLinkTexts();

        Assert.assertTrue(dead.isEmpty(),
                "Footer contains " + dead.size()
                        + " links that point nowhere : " + dead);
    }

    @Test(priority = 7, dependsOnMethods = "verifyFooterLinksWereFound")
    public void verifyExternalLinksOpenInNewTab() {

        FooterPage footer = new FooterPage(driver);

        List<String> offenders =
                footer.getExternalLinksWithoutBlankTarget();

        Assert.assertTrue(offenders.isEmpty(),
                "External links missing target=_blank, so they navigate "
                        + "away from the application : " + offenders);
    }

    @Test(priority = 8, dependsOnMethods = "verifyFooterLinksWereFound")
    public void verifyExpectedInternalLinksPresent() {

        FooterPage footer = new FooterPage(driver);

        for (Object[] row : internalLinks()) {

            String text = (String) row[0];

            Assert.assertTrue(footer.isLinkPresent(text),
                    "Expected footer link is missing : " + text
                            + " | Actual : " + footer.getFooterLinkTexts());
        }
    }

    /**
     * External links are keyed on their destination rather than their
     * label. Two of these links carry translate-tag values borrowed from
     * the header, so the site's i18n script rewrites their visible text
     * at runtime and a label based lookup misses them. The href is not
     * translated, so it is the dependable key.
     */
    @Test(priority = 9, dataProvider = "externalLinks")
    public void verifyExternalLinkHref(String description, String domain) {

        FooterPage footer = new FooterPage(driver);

        Assert.assertTrue(footer.hasLinkWithHrefContaining(domain),
                "No footer link points at " + domain
                        + " (expected for " + description + ")"
                        + " | Actual hrefs : " + footer.getAllHrefs());

        Assert.assertEquals(
                footer.getTargetForHrefContaining(domain), "_blank",
                description + " does not open in a new tab"
                        + " | link text : "
                        + footer.getTextForHrefContaining(domain));
    }

    // =====================================================
    // Social links
    // =====================================================

    /**
     * The social block is rendered twice, so the link total is a multiple
     * of the block size. Asserting both numbers means losing one block
     * shows up as a failure rather than as a quietly halved count.
     */
    @Test(priority = 10)
    public void verifySocialBlocksAndLinks() {

        FooterPage footer = new FooterPage(driver);

        Assert.assertEquals(footer.getSocialBlockCount(), 2,
                "Expected the social block to appear twice in the footer");

        Assert.assertEquals(footer.getSocialLinkCount(), 12,
                "Expected 6 social links in each of the 2 blocks");
    }

    @Test(priority = 11, dataProvider = "socialDomains")
    public void verifySocialLinkTarget(String domain) {

        FooterPage footer = new FooterPage(driver);

        Assert.assertTrue(footer.hasSocialLinkContaining(domain),
                "No social link pointing at " + domain
                        + " | Actual : " + footer.getSocialLinkHrefs());
    }

    // =====================================================
    // Sector list
    // =====================================================

    @Test(priority = 12)
    public void verifySectorListHasTenSectors() {

        FooterPage footer = new FooterPage(driver);

        Assert.assertTrue(footer.isSectorListDisplayed(),
                "Footer sector list is not displayed");

        Assert.assertEquals(footer.getSectorLinkCount(), 10,
                "Expected 10 sector links | Actual : "
                        + footer.getSectorLinkTexts());
    }

    /**
     * Sector names travel in the query string, so the ampersand sectors
     * must arrive URL encoded. An unencoded ampersand would truncate the
     * parameter at the browser.
     */
    @Test(priority = 13)
    public void verifySectorLinksCarryEncodedSector() {

        FooterPage footer = new FooterPage(driver);

        for (String sector : EXPECTED_SECTORS) {

            String href = footer.getSectorLinkHref(sector);

            Assert.assertNotNull(href,
                    "Sector link missing from footer : " + sector);

            Assert.assertTrue(href.startsWith("sector?sector="),
                    sector + " link has an unexpected shape : " + href);

            if (sector.contains("&")) {

                Assert.assertTrue(href.contains("%26"),
                        sector + " carries an unencoded ampersand : " + href);
            }
        }
    }

    // =====================================================
    // Navigation
    // =====================================================

    /**
     * Three signals per link. The URL proves routing, a non empty title
     * that differs from the homepage proves the page changed identity,
     * and rendered content proves something actually loaded.
     */
    @Test(priority = 14, dataProvider = "internalLinks")
    public void verifyFooterLinkNavigation(String linkText, String route) {

        FooterPage footer = new FooterPage(driver);

        String homeTitle = footer.getPageTitle();

        footer.clickFooterLink(linkText);

        Assert.assertTrue(driver.getCurrentUrl().contains(route),
                linkText + " did not route to " + route
                        + " | Actual URL : " + driver.getCurrentUrl());

        String title = footer.getPageTitle();

        Assert.assertFalse(title == null || title.trim().isEmpty(),
                linkText + " landed on a page with no title");

        Assert.assertNotEquals(title, homeTitle,
                linkText + " landed on a page still titled as the homepage,"
                        + " which suggests the route did not resolve");

        Assert.assertFalse(footer.looksLikeErrorPage(),
                linkText + " landed on what looks like an error page"
                        + " | URL : " + driver.getCurrentUrl()
                        + " | " + footer.getLandingSummary());

        Assert.assertTrue(footer.hasRenderedContent(),
                linkText + " landed on a page with no rendered content"
                        + " | URL : " + driver.getCurrentUrl());
    }

    @Test(priority = 15)
    public void verifyFooterLogoReturnsHome() {

        FooterPage footer = new FooterPage(driver);

        footer.clickFooterLink("Data Catalogue");

        footer.clickLogo();

        Assert.assertFalse(driver.getCurrentUrl().contains("data-catalogue"),
                "Footer logo did not navigate away from the data catalogue");

        Assert.assertTrue(footer.hasRenderedContent(),
                "Homepage did not render after clicking the footer logo");
    }
}