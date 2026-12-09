package com.eyagassab.patipro.util;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

/**
 * Formatage et lecture des montants en dinars tunisiens : {@code 12,500 DT}
 * (3 décimales, virgule décimale, espace insécable comme séparateur de milliers).
 */
public final class MoneyFormat {

    /** Symbole de la devise affiché après les montants. */
    public static final String CURRENCY = "DT";

    private static final char GROUPING_SEPARATOR = ' ';

    private MoneyFormat() {
    }

    /** Montant avec devise, ex. {@code 1 250,000 DT}. */
    public static String format(double amount) {
        return formatNumber(amount) + GROUPING_SEPARATOR + CURRENCY;
    }

    /** Montant sans devise, ex. {@code 12,500}. */
    public static String formatNumber(double amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setDecimalSeparator(',');
        symbols.setGroupingSeparator(GROUPING_SEPARATOR);
        symbols.setMinusSign('-');
        DecimalFormat format = new DecimalFormat("#,##0.000", symbols);
        format.setRoundingMode(RoundingMode.HALF_UP);
        double rounded = Math.round(amount * 1000) / 1000.0;
        // Évite l'affichage de « -0,000 ».
        return format.format(rounded == 0 ? 0 : rounded);
    }

    /**
     * Lit un nombre saisi par l'utilisatrice (« 12,5 », « 12.5 », « 1 250 »).
     *
     * @return la valeur, ou {@link Double#NaN} si le texte est vide ou invalide
     */
    public static double parse(String text) {
        if (text == null) {
            return Double.NaN;
        }
        String cleaned = text.replace(CURRENCY, "")
                .replace(" ", "")
                .replace(String.valueOf(GROUPING_SEPARATOR), "")
                .replace(',', '.')
                .trim();
        if (cleaned.isEmpty()) {
            return Double.NaN;
        }
        try {
            double value = Double.parseDouble(cleaned);
            return Double.isInfinite(value) ? Double.NaN : value;
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }
}
