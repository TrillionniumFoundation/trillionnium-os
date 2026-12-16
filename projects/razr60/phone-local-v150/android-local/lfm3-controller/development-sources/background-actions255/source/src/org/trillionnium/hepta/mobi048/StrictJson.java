package org.trillionnium.hepta.mobi048;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Bounded RFC 8259 syntax reader. This is not a tool authorization or dispatch parser. */
public final class StrictJson {
    private final String s;
    private int p;
    private StrictJson(String text) { s = text; }
    public static Object parse(String text) {
        if (text == null || text.length() > 131072) throw new IllegalArgumentException("JSON size");
        StrictJson j = new StrictJson(text);
        Object out = j.value(0); j.ws();
        if (j.p != text.length()) throw new IllegalArgumentException("JSON trailing text");
        return out;
    }
    public static Map<String,Object> object(String text) {
        Object out = parse(text);
        if (!(out instanceof Map)) throw new IllegalArgumentException("JSON object required");
        @SuppressWarnings("unchecked") Map<String,Object> map = (Map<String,Object>) out;
        return map;
    }
    private void ws() {
        while (p < s.length() && " \t\r\n".indexOf(s.charAt(p)) >= 0) p++;
    }
    private char take() {
        if (p == s.length()) throw new IllegalArgumentException("JSON truncated");
        return s.charAt(p++);
    }
    private void expect(char c) { if (take() != c) throw new IllegalArgumentException("JSON delimiter"); }
    private Object value(int depth) {
        if (depth > 24) throw new IllegalArgumentException("JSON depth");
        ws(); if (p == s.length()) throw new IllegalArgumentException("JSON empty value");
        char c = s.charAt(p);
        if (c == '"') return string();
        if (c == '{') {
            p++; ws(); Map<String,Object> out = new LinkedHashMap<String,Object>();
            if (p < s.length() && s.charAt(p) == '}') { p++; return out; }
            while (true) {
                ws(); String key = string(); ws(); expect(':');
                if (out.containsKey(key)) throw new IllegalArgumentException("JSON duplicate key");
                out.put(key, value(depth + 1)); ws(); c = take();
                if (c == '}') return out;
                if (c != ',') throw new IllegalArgumentException("JSON object delimiter");
            }
        }
        if (c == '[') {
            p++; ws(); List<Object> out = new ArrayList<Object>();
            if (p < s.length() && s.charAt(p) == ']') { p++; return out; }
            while (true) {
                out.add(value(depth + 1)); ws(); c = take();
                if (c == ']') return out;
                if (c != ',') throw new IllegalArgumentException("JSON array delimiter");
            }
        }
        String[] literals = {"true", "false", "null"};
        for (int i = 0; i < literals.length; i++) if (s.startsWith(literals[i], p)) {
            p += literals[i].length(); return i == 0 ? Boolean.TRUE : i == 1 ? Boolean.FALSE : null;
        }
        int a = p;
        if (c == '-') p++;
        if (p >= s.length()) throw new IllegalArgumentException("JSON number");
        if (s.charAt(p) == '0') p++;
        else {
            if (s.charAt(p) < '1' || s.charAt(p) > '9') throw new IllegalArgumentException("JSON number");
            do { p++; } while (p < s.length() && digit(s.charAt(p)));
        }
        if (p < s.length() && s.charAt(p) == '.') {
            p++; int begin = p;
            while (p < s.length() && digit(s.charAt(p))) p++;
            if (p == begin) throw new IllegalArgumentException("JSON fraction");
        }
        if (p < s.length() && (s.charAt(p) == 'e' || s.charAt(p) == 'E')) {
            p++; if (p < s.length() && (s.charAt(p) == '+' || s.charAt(p) == '-')) p++;
            int begin = p;
            while (p < s.length() && digit(s.charAt(p))) p++;
            if (p == begin) throw new IllegalArgumentException("JSON exponent");
        }
        if (p - a > 128) throw new IllegalArgumentException("JSON numeric size");
        return new BigDecimal(s.substring(a, p));
    }
    private static boolean digit(char c) { return c >= '0' && c <= '9'; }
    private char hex() {
        int n = 0;
        for (int i = 0; i < 4; i++) {
            char c = take();
            int v = c >= '0' && c <= '9' ? c - '0' : c >= 'a' && c <= 'f' ? c - 'a' + 10 : c >= 'A' && c <= 'F' ? c - 'A' + 10 : -1;
            if (v < 0) throw new IllegalArgumentException("JSON unicode escape");
            n = n * 16 + v;
        }
        return (char)n;
    }
    private String string() {
        expect('"'); StringBuilder b = new StringBuilder();
        while (true) {
            char c = take(); if (c == '"') break;
            if (c < 32) throw new IllegalArgumentException("JSON control character");
            if (c == '\\') {
                c = take();
                switch (c) {
                    case '"': case '\\': case '/': break;
                    case 'b': c = '\b'; break;
                    case 'f': c = '\f'; break;
                    case 'n': c = '\n'; break;
                    case 'r': c = '\r'; break;
                    case 't': c = '\t'; break;
                    case 'u': c = hex(); break;
                    default: throw new IllegalArgumentException("JSON escape");
                }
            }
            b.append(c);
        }
        String out = b.toString(); unicode(out); return out;
    }
    public static void unicode(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isHighSurrogate(c)) {
                if (++i >= s.length() || !Character.isLowSurrogate(s.charAt(i)))
                    throw new IllegalArgumentException("unpaired high surrogate");
            } else if (Character.isLowSurrogate(c)) throw new IllegalArgumentException("unpaired low surrogate");
        }
    }
    public static String write(Object obj) {
        StringBuilder b = new StringBuilder(); append(b, obj, 0); return b.toString();
    }
    private static void append(StringBuilder b, Object o, int depth) {
        if (depth > 24) throw new IllegalArgumentException("JSON output depth");
        if (o == null) { b.append("null"); return; }
        if (o instanceof String) {
            String s = (String)o; unicode(s); b.append('"');
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c == '"' || c == '\\') b.append('\\').append(c);
                else if (c < 32) b.append(String.format(java.util.Locale.ROOT, "\\u%04x", (int)c));
                else b.append(c);
            }
            b.append('"'); return;
        }
        if (o instanceof Boolean || o instanceof Number) {
            String n = o.toString();
            if (n.equals("NaN") || n.contains("Infinity")) throw new IllegalArgumentException("nonfinite JSON");
            b.append(n); return;
        }
        if (o instanceof Map) {
            b.append('{'); boolean first = true;
            for (Map.Entry<?,?> e : ((Map<?,?>)o).entrySet()) {
                if (!(e.getKey() instanceof String)) throw new IllegalArgumentException("JSON string key");
                if (!first) b.append(','); first = false;
                append(b, e.getKey(), depth + 1); b.append(':'); append(b, e.getValue(), depth + 1);
            }
            b.append('}'); return;
        }
        if (o instanceof Iterable) {
            b.append('['); boolean first = true;
            for (Object v : (Iterable<?>)o) { if (!first) b.append(','); first = false; append(b, v, depth + 1); }
            b.append(']'); return;
        }
        throw new IllegalArgumentException("JSON unsupported output type");
    }
    private StrictJson() { throw new AssertionError(); }
}
