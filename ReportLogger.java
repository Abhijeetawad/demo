package reports;

import com.aventstack.extentreports.ExtentTest;

public class ReportLogger {

    public static ThreadLocal<ExtentTest> test =
            new ThreadLocal<>();

    public static void info(String message) {

        if (test.get() != null) {
            test.get().info(message);
        }
    }

    public static void pass(String message) {

        if (test.get() != null) {
            test.get().pass(message);
        }
    }

    public static void fail(String message) {

        if (test.get() != null) {
            test.get().fail(message);
        }
    }
}