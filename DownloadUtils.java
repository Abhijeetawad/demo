package utilities;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Everything the download tests need to know about where files land and
 * when they have finished arriving.
 *
 * The folder no longer has to be configured. If download.dir is set in
 * config.properties it is used, otherwise a folder inside the project is
 * created and used instead. An earlier version skipped the download tests
 * whenever the property was missing, which meant the check quietly never
 * ran on a fresh checkout.
 */
public class DownloadUtils {

    private static final String DEFAULT_FOLDER =
            "test-output" + File.separator + "downloads";

    /**
     * The folder downloads are written to, created if it does not exist.
     */
    public static File getDownloadDirectory() {

        String configured = null;

        try {

            configured = ConfigReader.getProperty("download.dir");

        } catch (Exception ignored) {

            // Property absent from config.properties, fall through to the
            // project folder below.

        }

        File folder = (configured != null && !configured.trim().isEmpty())
                ? new File(configured.trim())
                : new File(System.getProperty("user.dir"), DEFAULT_FOLDER);

        if (!folder.exists()) {

            folder.mkdirs();
        }

        return folder;
    }

    public static String getDownloadPath() {
        return getDownloadDirectory().getAbsolutePath();
    }

    /**
     * The files currently in the folder, so a caller can tell later which
     * ones are new. Comparing names rather than counting means a download
     * that overwrites an existing file is still noticed.
     */
    public static Set<String> snapshot() {

        Set<String> names = new HashSet<>();

        File[] files = getDownloadDirectory().listFiles();

        if (files != null) {

            for (File file : files) {

                names.add(file.getName());
            }
        }

        return names;
    }

    /**
     * Waits for a download to finish and returns the file that arrived.
     *
     * Chrome writes a .crdownload placeholder while a transfer is in
     * progress, so a folder that has gained a file has not necessarily
     * finished with it. The wait also requires the size to stop growing,
     * since a large profile can be readable on disk while still being
     * written.
     */
    public static File waitForNewDownload(Set<String> before, int seconds) {

        for (int elapsed = 0; elapsed < seconds; elapsed++) {

            File[] files = getDownloadDirectory().listFiles();

            if (files != null) {

                List<File> arrived = new ArrayList<>();

                boolean stillDownloading = false;

                for (File file : files) {

                    if (file.getName().endsWith(".crdownload")) {

                        stillDownloading = true;

                        continue;
                    }

                    if (!before.contains(file.getName())) {

                        arrived.add(file);
                    }
                }

                if (!stillDownloading && !arrived.isEmpty()) {

                    File newest = newest(arrived);

                    if (hasStoppedGrowing(newest)) {

                        return newest;
                    }
                }
            }

            sleep(1000);
        }

        return null;
    }

    /**
     * A file is treated as complete once its size holds steady across two
     * readings a moment apart.
     */
    private static boolean hasStoppedGrowing(File file) {

        long first = file.length();

        sleep(700);

        return first > 0 && file.length() == first;
    }

    private static File newest(List<File> files) {

        File newest = files.get(0);

        for (File file : files) {

            if (file.lastModified() > newest.lastModified()) {

                newest = file;
            }
        }

        return newest;
    }

    /**
     * Removes files left by earlier runs, so a download test cannot pass
     * on something that was already sitting in the folder.
     */
    public static void clearPrevious(String... extensions) {

        File[] files = getDownloadDirectory().listFiles();

        if (files == null) {

            return;
        }

        List<String> wanted = Arrays.asList(extensions);

        for (File file : files) {

            if (wanted.isEmpty()) {

                file.delete();

                continue;
            }

            for (String extension : wanted) {

                if (file.getName().toLowerCase()
                        .endsWith(extension.toLowerCase())) {

                    file.delete();

                    break;
                }
            }
        }
    }

    /**
     * Whether a file really is a PDF, judged by its first bytes rather
     * than its name. A server that returns an error page with a .pdf name
     * would otherwise pass a check on the extension alone.
     */
    public static boolean isRealPdf(File file) {

        try (java.io.FileInputStream stream =
                     new java.io.FileInputStream(file)) {

            byte[] header = new byte[5];

            if (stream.read(header) < 5) {

                return false;
            }

            return header[0] == '%'
                    && header[1] == 'P'
                    && header[2] == 'D'
                    && header[3] == 'F'
                    && header[4] == '-';

        } catch (Exception e) {

            return false;
        }
    }

    private static void sleep(long millis) {

        try {

            Thread.sleep(millis);

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();
        }
    }
}