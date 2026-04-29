package com.example.networkcellanalyzer.util;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public final class Iso8601 {
    private Iso8601() {}

    public static String format(Date date) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        return sdf.format(date);
    }

    public static String formatDay(Date date) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        return sdf.format(date);
    }

    public static String startOfDayUtc(Date date) {
        return formatDay(date) + "T00:00:00Z";
    }

    public static String endOfDayUtc(Date date) {
        return formatDay(date) + "T23:59:59Z";
    }
}
