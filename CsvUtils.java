package utilities;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads a CSV into a list of column name to value maps.
 *
 * Written by hand rather than pulled in as a dependency because the file
 * this serves needs only the parts of the format it actually uses:
 * quoted fields containing commas, and doubled quotes inside a quoted
 * field. Splitting on commas would tear every description in the sheet
 * in half, since all 535 of them contain commas.
 *
 * The file is read as UTF-8 and a byte order mark is stripped, because
 * the first column name arrives as "\ufeffname" otherwise and every
 * lookup of "name" silently returns nothing.
 */
public class CsvUtils {

    public static List<Map<String, String>> read(String path) {

        List<Map<String, String>> rows = new ArrayList<>();

        File file = new File(path);

        if (!file.exists()) {

            throw new RuntimeException("CSV not found : "
                    + file.getAbsolutePath());
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file),
                        StandardCharsets.UTF_8))) {

            String headerLine = reader.readLine();

            if (headerLine == null) {

                return rows;
            }

            if (headerLine.startsWith("\uFEFF")) {

                headerLine = headerLine.substring(1);
            }

            List<String> headers = parseLine(headerLine);

            String line;

            while ((line = reader.readLine()) != null) {

                if (line.trim().isEmpty()) {

                    continue;
                }

                List<String> values = parseLine(line);

                Map<String, String> row = new LinkedHashMap<>();

                for (int i = 0; i < headers.size(); i++) {

                    row.put(headers.get(i).trim(),
                            i < values.size() ? values.get(i) : "");
                }

                rows.add(row);
            }

        } catch (Exception e) {

            throw new RuntimeException("Could not read " + path, e);
        }

        return rows;
    }

    /**
     * Splits one line, respecting quoted sections. A doubled quote inside
     * a quoted field is an escaped quote rather than the end of it.
     */
    private static List<String> parseLine(String line) {

        List<String> values = new ArrayList<>();

        StringBuilder current = new StringBuilder();

        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {

            char c = line.charAt(i);

            if (c == '"') {

                if (inQuotes && i + 1 < line.length()
                        && line.charAt(i + 1) == '"') {

                    current.append('"');

                    i++;

                } else {

                    inQuotes = !inQuotes;
                }

            } else if (c == ',' && !inQuotes) {

                values.add(current.toString());

                current.setLength(0);

            } else {

                current.append(c);
            }
        }

        values.add(current.toString());

        return values;
    }

    /**
     * Folds the characters that differ between a spreadsheet and a web
     * page without meaning anything different to a reader.
     *
     * Twenty one of the practice names carry typographic quotes, and the
     * page renders straight ones in places. Comparing raw text would
     * report those as mismatches when nothing is actually wrong.
     */
    public static String normalise(String value) {

        if (value == null) {

            return "";
        }

        return value
                .replace('\u00A0', ' ')
                .replace('\u200B', ' ')
                .replace('\u2018', '\'')
                .replace('\u2019', '\'')
                .replace('\u201C', '"')
                .replace('\u201D', '"')
                .replace('\u2013', '-')
                .replace('\u2014', '-')
                .replaceAll("\\s+", " ")
                .trim();
    }

    /**
     * Whether two values mean the same thing.
     *
     * The comparison is case insensitive because the site's own data is
     * inconsistent about it: state names render as Kerala on one card and
     * KERALA on another, and failing on that would bury real mismatches
     * under dozens of false ones.
     */
    public static boolean matches(String expected, String actual) {

        return normalise(expected).equalsIgnoreCase(normalise(actual));
    }
}