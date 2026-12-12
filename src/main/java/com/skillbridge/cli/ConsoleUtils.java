package com.skillbridge.cli;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * All console I/O of the app lives here: safe prompting (never throws on bad
 * input), simple tables, and ASCII bars. Keeping it in one class means the
 * screens stay readable and a future web/JavaFX UI can replace it in a day.
 */
public class ConsoleUtils {

    private final BufferedReader reader;
    private boolean eof;

    public ConsoleUtils() {
        this.reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
    }

    /** True once stdin is closed, so menus can stop instead of looping forever. */
    public boolean isEof() {
        return eof;
    }

    public void heading(String title) {
        System.out.println();
        System.out.println("==============================================================");
        System.out.println("  " + title);
        System.out.println("==============================================================");
    }

    public void sub(String title) {
        System.out.println();
        System.out.println("-- " + title + " " + repeat('-', Math.max(0, 56 - title.length())));
    }

    public String readText(String prompt) {
        System.out.print(prompt);
        try {
            String line = reader.readLine();
            if (line == null) {
                eof = true;
                return "";
            }
            return line.trim();
        } catch (IOException exception) {
            eof = true;
            return "";
        }
    }

    public int readInt(String prompt, int min, int max) {
        while (!eof) {
            String raw = readText(prompt);
            if (eof) {
                return min;
            }
            try {
                int value = Integer.parseInt(raw);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // fall through to the retry message
            }
            System.out.println("  ! Please enter a number between " + min + " and " + max + ".");
        }
        return min;
    }

    public double readDouble(String prompt, double min, double max) {
        while (!eof) {
            String raw = readText(prompt);
            if (eof) {
                return min;
            }
            try {
                double value = Double.parseDouble(raw);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // fall through to the retry message
            }
            System.out.println("  ! Please enter a value between " + min + " and " + max + ".");
        }
        return min;
    }

    public boolean confirm(String prompt) {
        String answer = readText(prompt + " (y/n): ").toLowerCase();
        return answer.startsWith("y");
    }

    public void table(String[] headers, List<String[]> rows) {
        int[] widths = new int[headers.length];
        for (int i = 0; i < headers.length; i++) {
            widths[i] = headers[i].length();
        }
        for (String[] row : rows) {
            for (int i = 0; i < headers.length; i++) {
                widths[i] = Math.max(widths[i], cell(row, i).length());
            }
        }
        printRow(headers, widths);
        StringBuilder rule = new StringBuilder(" ");
        for (int i = 0; i < widths.length; i++) {
            rule.append(repeat('-', widths[i])).append(i == widths.length - 1 ? "-" : "-+-");
        }
        System.out.println(rule);
        for (String[] row : rows) {
            printRow(row, widths);
        }
        if (rows.isEmpty()) {
            System.out.println("  (nothing to show yet)");
        }
    }

    private void printRow(String[] row, int[] widths) {
        StringBuilder line = new StringBuilder(" ");
        for (int i = 0; i < widths.length; i++) {
            String value = cell(row, i);
            line.append(value).append(repeat(' ', widths[i] - value.length())).append(" | ");
        }
        System.out.println(line.toString().trim());
    }

    private String cell(String[] row, int index) {
        if (row == null || index >= row.length || row[index] == null) {
            return "";
        }
        return row[index];
    }

    /** "#" filled bar for scores, e.g. bar(75, 20) -> 15 hashes + 5 dots. */
    public String bar(double percent, int width) {
        int filled = (int) Math.round(Math.max(0, Math.min(100, percent)) / 100.0 * width);
        return repeat('#', filled) + repeat('.', width - filled);
    }

    public String repeat(char character, int count) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < Math.max(0, count); i++) {
            builder.append(character);
        }
        return builder.toString();
    }

    public void line() {
        System.out.println("--------------------------------------------------------------");
    }
}
