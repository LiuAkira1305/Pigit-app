package com.pigit.shared.time;

/**
 * Structured Vietnamese lunar calendar date (UTC+7).
 */
public record LunarDate(int day, int month, int year, boolean leap) {

    public String format() {
        String base = String.format("%02d/%02d/%04d", day, month, year);
        return leap ? base + " (nhuận)" : base;
    }
}
