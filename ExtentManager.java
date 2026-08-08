package reports;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;

/**
 * Owns the single ExtentReports instance for a run.
 *
 * getInstance is synchronised because the suite runs classes in
 * parallel. Without it two threads can each find the field null and each
 * build their own reporter, and only one of those ever gets flushed, so
 * an entire class can be missing from the report with nothing to say it
 * went wrong.
 */
public class ExtentManager {

    private static volatile ExtentReports extent;

    private static String reportPath;

    public static synchronized ExtentReports getInstance() {

        if (extent == null) {

            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss")
                    .format(new Date());

            File folder = new File(
                    System.getProperty("user.dir"), "reports");

            if (!folder.exists()) {

                folder.mkdirs();
            }

            reportPath = new File(folder,
                    "ExtentReport_" + timestamp + ".html").getAbsolutePath();

            ExtentSparkReporter spark = new ExtentSparkReporter(reportPath);

            spark.config().setDocumentTitle("NITI for States Automation");
            spark.config().setReportName("Execution Report");
            spark.config().setTheme(Theme.STANDARD);

            // Group results by class in the report's category view, so a
            // module can be read on its own rather than scrolling one
            // long list of every test in the suite.
            spark.config().setTimeStampFormat("dd MMM yyyy HH:mm:ss");

            extent = new ExtentReports();

            extent.attachReporter(spark);

            addRunContext();
        }

        return extent;
    }

    /**
     * Details that explain a result later. A report showing failures is
     * much easier to read when it says which environment, browser and
     * thread count produced them.
     */
    private static void addRunContext() {

        try {

            extent.setSystemInfo("Application",
                    utilities.ConfigReader.getApplicationUrl());

        } catch (Exception ignored) {

            // Config not readable, leave the entry out rather than
            // failing the run over a report detail.

        }

        extent.setSystemInfo("Browser", "Chrome");
        extent.setSystemInfo("Operating System",
                System.getProperty("os.name"));
        extent.setSystemInfo("Java", System.getProperty("java.version"));
        extent.setSystemInfo("Executed by", System.getProperty("Abhijeet.name"));
    }

    public static String getReportPath() {
        return reportPath;
    }

    /**
     * Writes the report and prints where it landed.
     *
     * The path is printed because a suite takes long enough that hunting
     * for the newest file afterwards is a nuisance. Most consoles turn
     * the file URL into something clickable.
     */
    public static synchronized void flushAndReport() {

        if (extent == null) {

            return;
        }

        extent.flush();

        if (reportPath != null) {

            System.out.println(
                    "\n===================================================="
                    + "\n Extent report written to :"
                    + "\n   " + reportPath
                    + "\n   file:///" + reportPath.replace("\\", "/")
                    + "\n====================================================");
        }
    }
}