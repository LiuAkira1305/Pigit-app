package com.pigit.shared.time;

import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * Astronomical Vietnamese Lunar Calendar converter fixed to UTC+7 (Vietnam Standard Time).
 * Implements Ho Ngoc Duc's algorithm (based on Jean Meeus' Astronomical Algorithms),
 * ensuring exact Vietnam (UTC+7) new moon and solar term boundaries rather than China (UTC+8).
 */
@Service
public class VietnameseLunarCalendarService {

    private static final double VIETNAM_TIMEZONE = 7.0;
    private static final double PI = Math.PI;

    public DualDate toDualDate(LocalDate solarDate) {
        if (solarDate == null) {
            return null;
        }
        return new DualDate(solarDate, toLunarDate(solarDate).format());
    }

    public LunarDate toLunarDate(LocalDate solarDate) {
        if (solarDate == null) {
            throw new IllegalArgumentException("Solar date must not be null");
        }
        int dd = solarDate.getDayOfMonth();
        int mm = solarDate.getMonthValue();
        int yy = solarDate.getYear();

        long dayNumber = jdFromDate(dd, mm, yy);
        long k = (long) Math.floor((dayNumber - 2415021.076998695) / 29.530588853);
        long monthStart = getNewMoonDay(k + 1, VIETNAM_TIMEZONE);
        if (monthStart > dayNumber) {
            monthStart = getNewMoonDay(k, VIETNAM_TIMEZONE);
        }

        long a11 = getLunarMonth11(yy, VIETNAM_TIMEZONE);
        long b11 = a11;
        int lunarYear;
        if (a11 >= monthStart) {
            lunarYear = yy;
            a11 = getLunarMonth11(yy - 1, VIETNAM_TIMEZONE);
        } else {
            lunarYear = yy + 1;
            b11 = getLunarMonth11(yy + 1, VIETNAM_TIMEZONE);
        }

        int lunarDay = (int) (dayNumber - monthStart + 1);
        int diff = (int) Math.floor((monthStart - a11) / 29.0);
        boolean lunarLeap = false;
        int lunarMonth = diff + 11;

        if (b11 - a11 > 365) {
            int leapMonthDiff = getLeapMonthOffset(a11, VIETNAM_TIMEZONE);
            if (diff >= leapMonthDiff) {
                lunarMonth = diff + 10;
                if (diff == leapMonthDiff) {
                    lunarLeap = true;
                }
            }
        }

        if (lunarMonth > 12) {
            lunarMonth -= 12;
        }
        if (lunarMonth >= 11 && diff < 4) {
            lunarYear -= 1;
        }

        return new LunarDate(lunarDay, lunarMonth, lunarYear, lunarLeap);
    }

    /**
     * Julian Day Number from Gregorian/Julian date.
     */
    private static long jdFromDate(int dd, int mm, int yy) {
        int a = (14 - mm) / 12;
        int y = yy + 4800 - a;
        int m = mm + 12 * a - 3;
        long jd = dd + (153L * m + 2) / 5 + 365L * y + y / 4 - y / 100 + y / 400 - 32045;
        if (jd < 2299161) {
            jd = dd + (153L * m + 2) / 5 + 365L * y + y / 4 - 32083;
        }
        return jd;
    }

    /**
     * Time of the k-th new moon after the new moon of 1/1/1900 13:52 UCT (in Julian days).
     */
    private static double newMoon(long k) {
        double t = k / 1236.85;
        double t2 = t * t;
        double t3 = t2 * t;
        double dr = PI / 180.0;
        double jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * t2 - 0.000000155 * t3;
        jd1 += 0.00033 * Math.sin((166.56 + 132.87 * t - 0.009173 * t2) * dr);
        double m = 359.2242 + 29.10535608 * k - 0.0000333 * t2 - 0.00000347 * t3;
        double mpr = 306.0253 + 385.81691806 * k + 0.0107306 * t2 + 0.00001236 * t3;
        double f = 21.2964 + 390.67050646 * k - 0.0016528 * t2 - 0.00000239 * t3;
        double c1 = (0.1734 - 0.000393 * t) * Math.sin(m * dr) + 0.0021 * Math.sin(2 * dr * m);
        c1 = c1 - 0.4068 * Math.sin(mpr * dr) + 0.0161 * Math.sin(dr * 2 * mpr);
        c1 -= 0.0004 * Math.sin(dr * 3 * mpr);
        c1 = c1 + 0.0104 * Math.sin(dr * 2 * f) - 0.0051 * Math.sin(dr * (m + mpr));
        c1 = c1 - 0.0074 * Math.sin(dr * (m - mpr)) + 0.0004 * Math.sin(dr * (2 * f + m));
        c1 = c1 - 0.0004 * Math.sin(dr * (2 * f - m)) - 0.0006 * Math.sin(dr * (2 * f + mpr));
        c1 = c1 + 0.0010 * Math.sin(dr * (2 * f - mpr)) + 0.0005 * Math.sin(dr * (2 * mpr + m));
        double deltaT;
        if (t < -11) {
            deltaT = 0.001 + 0.000839 * t + 0.0002261 * t2 - 0.00000845 * t3 - 0.000000081 * t * t3;
        } else {
            deltaT = -0.000278 + 0.000265 * t + 0.000262 * t2;
        }
        return jd1 + c1 - deltaT;
    }

    private static long getNewMoonDay(long k, double timeZone) {
        return (long) Math.floor(newMoon(k) + 0.5 + timeZone / 24.0);
    }

    /**
     * Sun longitude in radians at Julian day jdn.
     */
    private static double sunLongitude(double jdn) {
        double t = (jdn - 2451545.0) / 36525.0;
        double t2 = t * t;
        double dr = PI / 180.0;
        double m = 357.52910 + 35999.05030 * t - 0.0001559 * t2 - 0.00000048 * t * t2;
        double l0 = 280.46645 + 36000.76983 * t + 0.0003032 * t2;
        double dl = (1.914600 - 0.004817 * t - 0.000014 * t2) * Math.sin(dr * m);
        dl += (0.019993 - 0.000101 * t) * Math.sin(dr * 2 * m) + 0.000290 * Math.sin(dr * 3 * m);
        double l = (l0 + dl) * dr;
        l -= PI * 2 * Math.floor(l / (PI * 2));
        return l;
    }

    /**
     * Solar term index (0..11) at midnight local time of Julian Day dayNumber.
     */
    private static int getSunLongitude(long dayNumber, double timeZone) {
        return (int) Math.floor(sunLongitude(dayNumber - 0.5 - timeZone / 24.0) / PI * 6.0);
    }

    /**
     * Start of lunar month 11 (which contains Winter Solstice) in the given solar year.
     */
    private static long getLunarMonth11(int yy, double timeZone) {
        long off = jdFromDate(31, 12, yy) - 2415021;
        long k = (long) Math.floor(off / 29.530588853);
        long nm = getNewMoonDay(k, timeZone);
        int sunLong = getSunLongitude(nm, timeZone);
        if (sunLong >= 9) {
            nm = getNewMoonDay(k - 1, timeZone);
        }
        return nm;
    }

    /**
     * Offset of the leap month starting from lunar month 11 (a11).
     */
    private static int getLeapMonthOffset(long a11, double timeZone) {
        long k = (long) Math.floor((a11 - 2415021.076998695) / 29.530588853 + 0.5);
        int last;
        int i = 1;
        int arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone);
        do {
            last = arc;
            i++;
            arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone);
        } while (arc != last && i < 14);
        return i - 1;
    }
}
