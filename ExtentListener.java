package listeners;

import org.openqa.selenium.WebDriver;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;

import base.BaseTest;
import reports.ExtentManager;
import reports.ReportLogger;
import utilities.ScreenshotUtils;

/**
 * Records every test result into the Extent report.
 *
 * The current ExtentTest is kept in ReportLogger's ThreadLocal, which is
 * what makes this safe while classes run in parallel. It also means a
 * test or page object can add its own steps with ReportLogger.info and
 * they land under the right entry.
 */
public class ExtentListener implements ITestListener {

    ExtentReports extent = ExtentManager.getInstance();

    @Override
    public void onTestStart(ITestResult result) {

        String className =
                result.getTestClass().getRealClass().getSimpleName();

        ExtentTest extentTest = extent.createTest(
                className + " : " + result.getMethod().getMethodName());

        // Tagging with the class turns the report's category view into a
        // per module summary, rather than several hundred results in one
        // undifferentiated list.
        extentTest.assignCategory(className);

        ReportLogger.test.set(extentTest);

        ReportLogger.info("Test started");

        Object[] parameters = result.getParameters();

        if (parameters != null && parameters.length > 0) {

            StringBuilder detail = new StringBuilder("Data : ");

            for (int i = 0; i < parameters.length; i++) {

                if (i > 0) {

                    detail.append(", ");
                }

                detail.append(String.valueOf(parameters[i]));
            }

            // Without this a data driven test appears many times under
            // the same name with no way to tell which row failed.
            ReportLogger.info(detail.toString());
        }
    }

    @Override
    public void onTestSuccess(ITestResult result) {

        ExtentTest test = ReportLogger.test.get();

        if (test == null) {

            return;
        }

        double seconds =
                (result.getEndMillis() - result.getStartMillis()) / 1000.0;

        test.pass("Passed in " + seconds + "s");

        ReportLogger.test.remove();
    }

    @Override
    public void onTestFailure(ITestResult result) {

        ExtentTest test = ReportLogger.test.get();

        if (test == null) {

            return;
        }

        test.fail(result.getThrowable());

        attachScreenshot(test, result);

        ReportLogger.test.remove();
    }

    @Override
    public void onTestSkipped(ITestResult result) {

        ExtentTest test = ReportLogger.test.get();

        if (test == null) {

            return;
        }

        // A skip is either a deliberate SkipException carrying a reason,
        // the first attempt of a test the retry analyzer is about to run
        // again, or a class whose setup never completed. Recording the
        // cause is what tells those apart when reading the report later.
        if (result.getThrowable() != null) {

            test.skip(result.getThrowable());

        } else {

            test.skip("Skipped without a reason attached, most likely a"
                    + " retried attempt or a configuration method that"
                    + " did not complete");
        }

        ReportLogger.test.remove();
    }

    /**
     * Screenshots are best effort.
     *
     * A test that failed inside @BeforeClass has no usable browser, and a
     * listener that throws while handling a failure loses the very result
     * it was recording. Everything here is guarded for that reason.
     */
    private void attachScreenshot(ExtentTest test, ITestResult result) {

        try {

            Object instance = result.getInstance();

            if (!(instance instanceof BaseTest)) {

                return;
            }

            WebDriver driver = ((BaseTest) instance).getDriver();

            if (driver == null) {

                test.info("No browser was available for a screenshot");

                return;
            }

            String path = ScreenshotUtils.captureScreenshot(
                    driver, result.getMethod().getMethodName());

            if (path != null && !path.trim().isEmpty()) {

                test.addScreenCaptureFromPath(path);
            }

        } catch (Exception e) {

            test.info("Screenshot could not be captured : "
                    + e.getClass().getSimpleName());
        }
    }

    @Override
    public void onFinish(ITestContext context) {

        ExtentManager.flushAndReport();
    }
}