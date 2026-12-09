package com.eyagassab.patipro.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Tests de l'affichage des quantités et pourcentages. */
public class QuantityFormatTest {

    private static final String NBSP = " ";

    @Test
    public void format_dropsUselessDecimals() {
        assertEquals("200", QuantityFormat.format(200));
        assertEquals("0,25", QuantityFormat.format(0.25));
        assertEquals("1" + NBSP + "000", QuantityFormat.format(1000));
    }

    @Test
    public void withUnit_pluralizesPieces() {
        assertEquals("200" + NBSP + "g", QuantityFormat.withUnit(200, "g"));
        assertEquals("1" + NBSP + "pièce", QuantityFormat.withUnit(1, "pièce"));
        assertEquals("4" + NBSP + "pièces", QuantityFormat.withUnit(4, "pièce"));
    }

    @Test
    public void percent_keepsOneDecimal() {
        assertEquals("45" + NBSP + "%", QuantityFormat.percent(45));
        assertEquals("12,5" + NBSP + "%", QuantityFormat.percent(12.46));
    }

    @Test
    public void forInput_isPlainAndEditable() {
        assertEquals("1000", QuantityFormat.forInput(1000));
        assertEquals("0,5", QuantityFormat.forInput(0.5));
        assertEquals("13,5", QuantityFormat.forInput(13.500));
        assertEquals("0", QuantityFormat.forInput(0));
    }
}
