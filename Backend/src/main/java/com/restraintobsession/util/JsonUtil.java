package com.restraintobsession.util;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.*;

/**
 * Lightweight, zero-dependency, safe JSON serialization and parsing utility.
 */
public class JsonUtil {

    public static String toJson(Object obj) {
        if (obj == null) return "null";

        if (obj instanceof String) {
            return "\"" + escapeString((String) obj) + "\"";
        }
        if (obj instanceof Number || obj instanceof Boolean) {
            return obj.toString();
        }
        if (obj instanceof Date) {
            return "\"" + obj.toString() + "\"";
        }
        if (obj instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) obj;
            StringBuilder sb = new StringBuilder("{");
            boolean first = true;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!first) sb.append(",");
                first = false;
                sb.append("\"").append(escapeString(String.valueOf(entry.getKey()))).append("\":");
                sb.append(toJson(entry.getValue()));
            }
            sb.append("}");
            return sb.toString();
        }
        if (obj instanceof Collection) {
            Collection<?> col = (Collection<?>) obj;
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (Object item : col) {
                if (!first) sb.append(",");
                first = false;
                sb.append(toJson(item));
            }
            sb.append("]");
            return sb.toString();
        }
        if (obj.getClass().isArray()) {
            Object[] arr = (Object[]) obj;
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < arr.length; i++) {
                if (i > 0) sb.append(",");
                sb.append(toJson(arr[i]));
            }
            sb.append("]");
            return sb.toString();
        }

        // POJO serialization via reflection
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        Class<?> clazz = obj.getClass();
        while (clazz != null && clazz != Object.class) {
            for (Field field : clazz.getDeclaredFields()) {
                int mods = field.getModifiers();
                if (Modifier.isStatic(mods) || Modifier.isTransient(mods)) continue;
                // Exclude sensitive fields from JSON serialization
                String name = field.getName();
                if ("passwordHash".equals(name) || "password".equals(name)) continue;

                field.setAccessible(true);
                try {
                    Object val = field.get(obj);
                    if (!first) sb.append(",");
                    first = false;
                    sb.append("\"").append(name).append("\":").append(toJson(val));
                } catch (IllegalAccessException ignored) {}
            }
            clazz = clazz.getSuperclass();
        }
        sb.append("}");
        return sb.toString();
    }

    public static String escapeString(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            switch (ch) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (ch < ' ') {
                        String hex = "000" + Integer.toHexString(ch);
                        sb.append("\\u").append(hex.substring(hex.length() - 4));
                    } else {
                        sb.append(ch);
                    }
                    break;
            }
        }
        return sb.toString();
    }

    /**
     * Parses a JSON object string into a Map of key/values.
     */
    public static Map<String, Object> parseJsonObject(String json) {
        if (json == null) return Collections.emptyMap();
        json = json.trim();
        if (json.isEmpty() || !json.startsWith("{") || !json.endsWith("}")) {
            return Collections.emptyMap();
        }

        Map<String, Object> map = new LinkedHashMap<>();
        int i = 1;
        int len = json.length() - 1;

        while (i < len) {
            while (i < len && Character.isWhitespace(json.charAt(i))) i++;
            if (i >= len || json.charAt(i) == '}') break;

            if (json.charAt(i) != '"') break;
            i++;
            int keyStart = i;
            while (i < len && (json.charAt(i) != '"' || json.charAt(i - 1) == '\\')) i++;
            String key = unescapeString(json.substring(keyStart, i));
            i++; // skip quote

            while (i < len && (Character.isWhitespace(json.charAt(i)) || json.charAt(i) == ':')) i++;

            // Parse value
            int valStart = i;
            if (i < len && json.charAt(i) == '"') {
                i++;
                valStart = i;
                while (i < len && (json.charAt(i) != '"' || json.charAt(i - 1) == '\\')) i++;
                String strVal = unescapeString(json.substring(valStart, i));
                map.put(key, strVal);
                i++;
            } else if (i < len && (json.charAt(i) == '{' || json.charAt(i) == '[')) {
                char open = json.charAt(i);
                char close = open == '{' ? '}' : ']';
                int depth = 1;
                i++;
                while (i < len && depth > 0) {
                    if (json.charAt(i) == open) depth++;
                    else if (json.charAt(i) == close) depth--;
                    i++;
                }
                String complexVal = json.substring(valStart, i);
                if (open == '{') {
                    map.put(key, parseJsonObject(complexVal));
                } else {
                    map.put(key, complexVal);
                }
            } else {
                while (i < len && json.charAt(i) != ',' && json.charAt(i) != '}') i++;
                String rawVal = json.substring(valStart, i).trim();
                if ("true".equalsIgnoreCase(rawVal)) {
                    map.put(key, Boolean.TRUE);
                } else if ("false".equalsIgnoreCase(rawVal)) {
                    map.put(key, Boolean.FALSE);
                } else if ("null".equalsIgnoreCase(rawVal)) {
                    map.put(key, null);
                } else {
                    try {
                        if (rawVal.contains(".")) {
                            map.put(key, Double.parseDouble(rawVal));
                        } else {
                            map.put(key, Long.parseLong(rawVal));
                        }
                    } catch (NumberFormatException e) {
                        map.put(key, rawVal);
                    }
                }
            }

            while (i < len && (Character.isWhitespace(json.charAt(i)) || json.charAt(i) == ',')) i++;
        }

        return map;
    }

    private static String unescapeString(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char next = s.charAt(++i);
                switch (next) {
                    case '"': sb.append('"'); break;
                    case '\\': sb.append('\\'); break;
                    case 'n': sb.append('\n'); break;
                    case 'r': sb.append('\r'); break;
                    case 't': sb.append('\t'); break;
                    case 'b': sb.append('\b'); break;
                    case 'f': sb.append('\f'); break;
                    default: sb.append(next); break;
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
