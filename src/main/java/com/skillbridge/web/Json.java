package com.skillbridge.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Hand-rolled JSON writer + minimal parser.
 *
 * <p>The whole point of this project is that it runs on a college lab PC with no
 * internet, so instead of pulling Jackson/Gson we ship the 200 lines we actually
 * need: a string escaper, a builder that emits valid JSON, and a recursive
 * descent parser good enough for the flat request bodies this API accepts.</p>
 */
public final class Json {

    private Json() {
    }

    // ------------------------------------------------------------------
    // Writing
    // ------------------------------------------------------------------

    public static String escape(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder(raw.length() + 16);
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            switch (c) {
                case '"':
                    builder.append("\\\"");
                    break;
                case '\\':
                    builder.append("\\\\");
                    break;
                case '\n':
                    builder.append("\\n");
                    break;
                case '\r':
                    builder.append("\\r");
                    break;
                case '\t':
                    builder.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        builder.append(String.format("\\u%04x", (int) c));
                    } else {
                        builder.append(c);
                    }
            }
        }
        return builder.toString();
    }

    public static String quote(String raw) {
        return "\"" + escape(raw) + "\"";
    }

    /** Emits 87.5 for 87.5 and 12 for 12.0, so the UI never shows 12.0 pointers. */
    public static String number(double value) {
        if (value == Math.rint(value) && Math.abs(value) < 1e9) {
            return String.valueOf((long) value);
        }
        return String.valueOf(Math.round(value * 10.0) / 10.0);
    }

    /** Small fluent object builder. */
    public static final class Obj {
        private final StringBuilder sb = new StringBuilder("{");
        private boolean first = true;

        private Obj key(String name) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            sb.append(quote(name)).append(':');
            return this;
        }

        public Obj put(String name, String value) {
            return putRaw(name, value == null ? "null" : quote(value));
        }

        public Obj put(String name, double value) {
            return putRaw(name, number(value));
        }

        public Obj put(String name, int value) {
            return putRaw(name, String.valueOf(value));
        }

        public Obj put(String name, boolean value) {
            return putRaw(name, String.valueOf(value));
        }

        public Obj put(String name, Obj value) {
            return putRaw(name, value.done());
        }

        public Obj put(String name, Arr value) {
            return putRaw(name, value.done());
        }

        public Obj putRaw(String name, String rawJson) {
            key(name).sb.append(rawJson);
            return this;
        }

        public String done() {
            return sb.append('}').toString();
        }
    }

    /** Small fluent array builder. */
    public static final class Arr {
        private final StringBuilder sb = new StringBuilder("[");
        private boolean first = true;

        public Arr add(String rawJson) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            sb.append(rawJson);
            return this;
        }

        public Arr add(Obj obj) {
            return add(obj.done());
        }

        public Arr addStrings(List<String> values) {
            for (String value : values) {
                add(quote(value));
            }
            return this;
        }

        public String done() {
            return sb.append(']').toString();
        }
    }

    public static Obj obj() {
        return new Obj();
    }

    public static Arr arr() {
        return new Arr();
    }

    // ------------------------------------------------------------------
    // Parsing
    // ------------------------------------------------------------------

    /** Parses one JSON value into Map / List / String / Double / Boolean / null. */
    public static Object parse(String text) {
        if (text == null || text.trim().isEmpty()) {
            return new LinkedHashMap<String, Object>();
        }
        Cursor cursor = new Cursor(text);
        Object value = readValue(cursor);
        cursor.skipWhitespace();
        return value;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String text) {
        Object value = parse(text);
        if (value instanceof Map) {
            return (Map<String, Object>) value;
        }
        return new LinkedHashMap<>();
    }

    public static String string(Map<String, Object> map, String key, String fallback) {
        Object value = map.get(key);
        return value == null ? fallback : String.valueOf(value);
    }

    public static double number(Map<String, Object> map, String key, double fallback) {
        Object value = map.get(key);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        try {
            return value == null ? fallback : Double.parseDouble(String.valueOf(value));
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    @SuppressWarnings("unchecked")
    public static List<Object> list(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value instanceof List ? (List<Object>) value : new ArrayList<>();
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> child(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value instanceof Map ? (Map<String, Object>) value : new LinkedHashMap<>();
    }

    private static final class Cursor {
        private final String text;
        private int index;

        Cursor(String text) {
            this.text = text;
        }

        void skipWhitespace() {
            while (index < text.length() && Character.isWhitespace(text.charAt(index))) {
                index++;
            }
        }

        char peek() {
            return index < text.length() ? text.charAt(index) : '\0';
        }

        char next() {
            return text.charAt(index++);
        }
    }

    private static Object readValue(Cursor cursor) {
        cursor.skipWhitespace();
        char c = cursor.peek();
        switch (c) {
            case '{':
                return readObject(cursor);
            case '[':
                return readArray(cursor);
            case '"':
                return readString(cursor);
            case 't':
                cursor.index += 4;
                return Boolean.TRUE;
            case 'f':
                cursor.index += 5;
                return Boolean.FALSE;
            case 'n':
                cursor.index += 4;
                return null;
            default:
                return readNumber(cursor);
        }
    }

    private static Map<String, Object> readObject(Cursor cursor) {
        Map<String, Object> map = new LinkedHashMap<>();
        cursor.next();
        cursor.skipWhitespace();
        if (cursor.peek() == '}') {
            cursor.next();
            return map;
        }
        while (true) {
            cursor.skipWhitespace();
            String key = readString(cursor);
            cursor.skipWhitespace();
            if (cursor.peek() == ':') {
                cursor.next();
            }
            map.put(key, readValue(cursor));
            cursor.skipWhitespace();
            char c = cursor.next();
            if (c == '}') {
                break;
            }
            if (c == '\0') {
                break;
            }
        }
        return map;
    }

    private static List<Object> readArray(Cursor cursor) {
        List<Object> list = new ArrayList<>();
        cursor.next();
        cursor.skipWhitespace();
        if (cursor.peek() == ']') {
            cursor.next();
            return list;
        }
        while (true) {
            list.add(readValue(cursor));
            cursor.skipWhitespace();
            char c = cursor.next();
            if (c == ']' || c == '\0') {
                break;
            }
        }
        return list;
    }

    private static String readString(Cursor cursor) {
        StringBuilder builder = new StringBuilder();
        char open = cursor.next();
        if (open != '"') {
            // tolerant: an unquoted token, read until a structural character
            cursor.index--;
            while (cursor.index < cursorText(cursor).length()) {
                char c = cursor.peek();
                if (c == ',' || c == '}' || c == ']' || c == ':' || Character.isWhitespace(c)) {
                    break;
                }
                builder.append(cursor.next());
            }
            return builder.toString();
        }
        while (cursor.index < cursorText(cursor).length()) {
            char c = cursor.next();
            if (c == '"') {
                break;
            }
            if (c == '\\') {
                char esc = cursor.next();
                switch (esc) {
                    case 'n':
                        builder.append('\n');
                        break;
                    case 't':
                        builder.append('\t');
                        break;
                    case 'r':
                        builder.append('\r');
                        break;
                    case 'u':
                        String hex = cursorText(cursor).substring(cursor.index, cursor.index + 4);
                        builder.append((char) Integer.parseInt(hex, 16));
                        cursor.index += 4;
                        break;
                    default:
                        builder.append(esc);
                }
            } else {
                builder.append(c);
            }
        }
        return builder.toString();
    }

    private static String cursorText(Cursor cursor) {
        return cursor.text;
    }

    private static Double readNumber(Cursor cursor) {
        int start = cursor.index;
        while (cursor.index < cursorText(cursor).length()) {
            char c = cursor.peek();
            if (Character.isDigit(c) || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') {
                cursor.index++;
            } else {
                break;
            }
        }
        String raw = cursorText(cursor).substring(start, cursor.index);
        try {
            return Double.valueOf(raw);
        } catch (NumberFormatException exception) {
            return 0.0;
        }
    }
}
