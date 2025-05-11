package com.example.societysim.engine;

import com.example.societysim.Tickable;

/**
 * A calendar system that tracks in-game time with minute precision,
 * advances date (day, month, year), and computes seasons.
 * Modified to slow down time progression, making days longer.
 * Each TICKS_PER_MINUTE ticks now advances one minute; at 20 TPS,
 * a full in-game day now lasts much longer in real time.
 */
public class CalendarSystem implements Tickable {
    private int minute;   // 0-59
    private int hour;     // 0-23
    private int day;      // 1-based
    private int month;    // 1-12
    private int year;

    // Time progression control
    private static final int TICKS_PER_MINUTE = 5; // 5 ticks = 1 in-game minute (configurable)
    private int tickCounter = 0;

    // Days per month (non-leap year);
    private static final int[] DAYS_IN_MONTH = {
            31, 28, 31, 30, 31, 30,
            31, 31, 30, 31, 30, 31
    };

    /**
     * Create a calendar starting at specified date/time.
     * @param startYear e.g. 1000
     * @param startMonth 1-12
     * @param startDay 1-DAYS_IN_MONTH
     * @param startHour 0-23
     * @param startMinute 0-59
     */
    public CalendarSystem(int startYear, int startMonth, int startDay, int startHour, int startMinute) {
        this.year   = startYear;
        this.month  = clamp(startMonth, 1, 12);
        this.day    = clamp(startDay, 1, daysInMonth(year, month));
        this.hour   = clamp(startHour, 0, 23);
        this.minute = clamp(startMinute, 0, 59);
    }

    @Override
    public void tick() {
        // Count ticks and only advance time after enough ticks have passed
        tickCounter++;
        if (tickCounter >= TICKS_PER_MINUTE) {
            tickCounter = 0;

            // advance minute
            minute++;
            if (minute >= 60) {
                minute = 0;
                hour++;
                if (hour >= 24) {
                    hour = 0;
                    advanceDay();
                }
            }
        }
    }

    private void advanceDay() {
        day++;
        int dim = daysInMonth(year, month);
        if (day > dim) {
            day = 1;
            month++;
            if (month > 12) {
                month = 1;
                year++;
            }
        }
    }

    private static int daysInMonth(int y, int m) {
        int dim = DAYS_IN_MONTH[m - 1];
        // handle leap year for February
        if (m == 2 && isLeapYear(y)) {
            dim = 29;
        }
        return dim;
    }

    private static boolean isLeapYear(int y) {
        // Julian calendar rule: every 4th year is leap
        return (y % 4) == 0;
    }

    private static int clamp(int v, int min, int max) {
        return v < min ? min : (v > max ? max : v);
    }

    /** @return hour (0-23) */
    public int getHour() { return hour; }
    /** @return minute (0-59) */
    public int getMinute() { return minute; }
    /** @return day of month (1-31) */
    public int getDay() { return day; }
    /** @return month (1-12) */
    public int getMonth() { return month; }
    /** @return year */
    public int getYear() { return year; }
    /** @return ticks per minute setting */
    public int getTicksPerMinute() { return TICKS_PER_MINUTE; }

    /**
     * @return formatted 24h time string HH:MM
     */
    public String getTimeString() {
        return String.format("%02d:%02d", hour, minute);
    }

    /**
     * @return formatted date string YYYY-MM-DD
     */
    public String getDateString() {
        return String.format("%04d-%02d-%02d", year, month, day);
    }

    /**
     * Computes current season based on month/day (meteorological seasons):
     * - Spring: Mar 1 – May 31
     * - Summer: Jun 1 – Aug 31
     * - Autumn: Sep 1 – Nov 30
     * - Winter: Dec 1 – Feb 28/29
     */
    public String getSeason() {
        switch (month) {
            case 3: case 4: case 5: return "Spring";
            case 6: case 7: case 8: return "Summer";
            case 9: case 10: case 11: return "Autumn";
            default:               return "Winter";
        }
    }

    /**
     * @return fraction of day passed (0.0 = 00:00, 1.0 = 24:00)
     */
    public double getDayFraction() {
        return (hour * 60 + minute) / 1440.0;
    }

    /**
     * @return fraction of year passed (0.0 = Jan 1 00:00, 1.0 = next Jan 1 00:00)
     */
    public double getYearFraction() {
        // compute day-of-year
        int doy = 0;
        for (int m = 1; m < month; m++) {
            doy += daysInMonth(year, m);
        }
        doy += (day - 1);
        return (doy * 1440 + hour * 60 + minute) / (totalMinutesInYear());
    }

    private int totalMinutesInYear() {
        int days = isLeapYear(year) ? 366 : 365;
        return days * 1440;
    }
}