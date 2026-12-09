package com.eyagassab.patipro.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Tests du formatage des montants en DT. */
public class MoneyFormatTest {

    private static final String NBSP = " ";

    @Test
    public void format_usesThreeDecimalsCommaAndCurrency() {
        assertEquals("12,500" + NBSP + "DT", MoneyFormat.format(12.5));
        assertEquals("0,000" + NBSP + "DT", MoneyFormat.format(0));
    }

    @Test
    public void format_groupsThousands() {
        assertEquals("1" + NBSP + "250,000" + NBSP + "DT", MoneyFormat.format(1250));
    }

    @Test
    public void formatNumber_roundsToMillime() {
        assertEquals("0,012", MoneyFormat.formatNumber(0.0012 * 10));
        assertEquals("2,813", MoneyFormat.formatNumber(2.8125));
        assertEquals("-2,485", MoneyFormat.formatNumber(-2.485));
        assertEquals("0,000", MoneyFormat.formatNumber(-0.0001));
    }

    @Test
    public void parse_acceptsCommaAndDot() {
        assertEquals(12.5, MoneyFormat.parse("12,5"), 1e-9);
        assertEquals(12.5, MoneyFormat.parse(" 12.500 "), 1e-9);
        assertEquals(1250, MoneyFormat.parse("1 250,000 DT"), 1e-9);
    }

    @Test
    public void parse_invalidText_isNaN() {
        assertTrue(Double.isNaN(MoneyFormat.parse("")));
        assertTrue(Double.isNaN(MoneyFormat.parse(null)));
        assertTrue(Double.isNaN(MoneyFormat.parse("abc")));
    }
}
