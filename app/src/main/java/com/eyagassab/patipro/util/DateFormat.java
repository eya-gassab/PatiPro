package com.eyagassab.patipro.util;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Manipulation et affichage des dates (livraisons stockées au début de la journée).
 */
public final class DateFormat {

    private static final Locale FRENCH = Locale.FRANCE;

    private DateFormat() {
    }

    /** Ramène un instant au début de sa journée (00:00:00.000, fuseau local). */
    public static long startOfDay(long timestamp) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(timestamp);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }

    /** Début de la journée d'aujourd'hui. */
    public static long today() {
        return startOfDay(System.currentTimeMillis());
    }

    /** Début de la journée située {@code days} jours après (ou avant si négatif) {@code dayStart}. */
    public static long addDays(long dayStart, int days) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(startOfDay(dayStart));
        calendar.add(Calendar.DAY_OF_MONTH, days);
        return calendar.getTimeInMillis();
    }

    /** Date lisible, ex. « mer. 9 déc. 2026 ». */
    public static String format(long timestamp) {
        return new SimpleDateFormat("EEE d MMM yyyy", FRENCH).format(new Date(timestamp));
    }
}
