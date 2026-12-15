package com.example.estudy;

import android.text.format.DateUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class TimeFormat {

    private TimeFormat() {
    }

    /** "Just now", "5 min ago", "Yesterday", "12 Mar" and so on. */
    public static String relative(long timestamp) {
        if (timestamp <= 0) return "";
        long now = System.currentTimeMillis();
        if (now - timestamp < DateUtils.MINUTE_IN_MILLIS) return "Just now";
        return DateUtils.getRelativeTimeSpanString(timestamp, now, DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE).toString();
    }

    /** Time label for chat messages: "10:42 AM" today, otherwise "12 Mar, 10:42 AM". */
    public static String chat(long timestamp) {
        Date date = new Date(timestamp);
        if (DateUtils.isToday(timestamp)) {
            return new SimpleDateFormat("h:mm a", Locale.getDefault()).format(date);
        }
        return new SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(date);
    }
}
