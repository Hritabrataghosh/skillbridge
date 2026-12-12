package com.skillbridge.repository;

import java.util.List;

/**
 * Tiny pipe-delimited record helper. Real projects would use OpenCSV/Jackson;
 * for a placement-grade prototype a 20-line helper keeps the project
 * dependency-free (important when the demo machine has no internet).
 */
public final class Csv {
    public static final String DELIMITER = "|";

    private Csv() {
    }

    public static String join(List<String> fields) {
        return String.join(DELIMITER, fields);
    }

    public static String[] split(String line) {
        return line.split("\\|", -1);
    }
}
