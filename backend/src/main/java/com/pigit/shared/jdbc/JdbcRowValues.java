package com.pigit.shared.jdbc;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

public final class JdbcRowValues {

    private JdbcRowValues() {
    }

    public static long longVal(Map<String, Object> row, String key) {
        Number n = (Number) row.get(key);
        return n != null ? n.longValue() : 0L;
    }

    public static Long longObj(Map<String, Object> row, String key) {
        Object val = row.get(key);
        if (val == null) {
            return null;
        }
        return ((Number) val).longValue();
    }

    public static int intVal(Map<String, Object> row, String key) {
        Number n = (Number) row.get(key);
        return n != null ? n.intValue() : 0;
    }

    public static Integer intObj(Map<String, Object> row, String key) {
        Object val = row.get(key);
        if (val == null) {
            return null;
        }
        return ((Number) val).intValue();
    }

    public static String str(Map<String, Object> row, String key) {
        Object val = row.get(key);
        return val != null ? String.valueOf(val) : null;
    }

    public static boolean bool(Map<String, Object> row, String key) {
        Object val = row.get(key);
        if (val instanceof Boolean b) {
            return b;
        }
        if (val instanceof Number n) {
            return n.intValue() != 0;
        }
        return val != null && Boolean.parseBoolean(String.valueOf(val));
    }

    public static LocalDate localDate(Map<String, Object> row, String key) {
        Object val = row.get(key);
        if (val instanceof Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        if (val instanceof LocalDate ld) {
            return ld;
        }
        if (val instanceof java.util.Date d) {
            return new Date(d.getTime()).toLocalDate();
        }
        return null;
    }

    public static Instant instant(Map<String, Object> row, String key) {
        Object val = row.get(key);
        if (val instanceof Timestamp ts) {
            return ts.toInstant();
        }
        if (val instanceof Instant i) {
            return i;
        }
        return null;
    }
}