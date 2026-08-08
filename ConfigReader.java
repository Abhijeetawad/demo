package utilities;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class ConfigReader {

    private static Properties properties = new Properties();

    static {

        try {

            FileInputStream fis =
                    new FileInputStream("src/test/resources/config.properties");

            properties.load(fis);

            fis.close();

        } catch (IOException e) {

            throw new RuntimeException("Unable to load config.properties", e);
        }
    }

    public static String getProperty(String key) {

        return properties.getProperty(key);
    }

    public static String getApplicationUrl() {

        String environment = getProperty("environment");

        if (environment == null) {

            throw new RuntimeException("Environment is not specified in config.properties");
        }

        switch (environment.toLowerCase()) {

        case "staging":
            return getProperty("staging.url");

        case "production":
            return getProperty("production.url");

        default:
            throw new RuntimeException(
                    "Invalid environment : " + environment);
        }
    }

    public static String getBrowser() {

        return getProperty("browser");
    }

    public static int getImplicitWait() {

        return Integer.parseInt(getProperty("implicit.wait"));
    }

    public static int getExplicitWait() {

        return Integer.parseInt(getProperty("explicit.wait"));
    }

    public static int getPageLoadTimeout() {

        return Integer.parseInt(getProperty("page.load.timeout"));
    }
}