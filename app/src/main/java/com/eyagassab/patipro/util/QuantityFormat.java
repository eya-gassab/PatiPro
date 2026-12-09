package com.eyagassab.patipro.util;

import com.eyagassab.patipro.data.entity.Ingredient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

/** Affichage des quantités (« 1 000 g », « 4 pièces », « 0,5 ») et des pourcentages. */
public final class QuantityFormat {

    private QuantityFormat() {
    }

    /** Nombre sans zéros inutiles, jusqu'à 3 décimales : 200 → « 200 », 0,25 → « 0,25 ». */
    public static String format(double value) {
        return pattern("#,##0.###").format(value == 0 ? 0 : value);
    }

    /** Quantité suivie de son unité, « pièce » étant accordée au pluriel. */
    public static String withUnit(double quantity, String unit) {
        String displayedUnit = Ingredient.UNIT_PIECE.equals(unit) && quantity >= 2 ? unit + "s" : unit;
        return format(quantity) + " " + displayedUnit;
    }

    /**
     * Valeur à pré-remplir dans un champ de saisie : sans séparateur de milliers ni zéros
     * inutiles (1000 → « 1000 », 0,5 → « 0,5 »).
     */
    public static String forInput(double value) {
        return BigDecimal.valueOf(value).setScale(3, RoundingMode.HALF_UP)
                .stripTrailingZeros().toPlainString().replace('.', ',');
    }

    /** Pourcentage à une décimale au plus : « 45 % », « 12,5 % ». */
    public static String percent(double value) {
        return pattern("#,##0.#").format(value == 0 ? 0 : value) + " %";
    }

    private static DecimalFormat pattern(String pattern) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setDecimalSeparator(',');
        symbols.setGroupingSeparator(' ');
        symbols.setMinusSign('-');
        DecimalFormat format = new DecimalFormat(pattern, symbols);
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format;
    }
}
