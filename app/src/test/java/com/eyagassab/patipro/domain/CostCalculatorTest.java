package com.eyagassab.patipro.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Tests des règles métier de {@link CostCalculator} (cahier des charges, section 5). */
public class CostCalculatorTest {

    private static final double DELTA = 1e-9;

    /** Ligne de recette de test : quantité, prix du paquet, quantité du paquet. */
    private static CostCalculator.CostLine line(double quantity, double packPrice, double packQuantity) {
        return new CostCalculator.CostLine() {
            @Override
            public double getQuantity() {
                return quantity;
            }

            @Override
            public double getPackPrice() {
                return packPrice;
            }

            @Override
            public double getPackQuantity() {
                return packQuantity;
            }
        };
    }

    /** Gâteau au chocolat des données de démonstration. */
    private static List<CostCalculator.CostLine> chocolateCake() {
        return Arrays.asList(
                line(200, 1.200, 1000),  // farine      0,240
                line(150, 1.800, 1000),  // sucre       0,270
                line(150, 4.500, 200),   // beurre      3,375
                line(4, 13.500, 30),     // œufs        1,800
                line(200, 6.500, 200),   // chocolat    6,500
                line(10, 0.300, 10));    // levure      0,300
    }

    // ------------------------------------------------------------ Coût des ingrédients

    @Test
    public void unitCost_isPackPriceDividedByPackQuantity() {
        assertEquals(0.0012, CostCalculator.unitCost(1.200, 1000), DELTA);
        assertEquals(0.45, CostCalculator.unitCost(13.500, 30), DELTA);
    }

    @Test
    public void lineCost_isQuantityTimesUnitCost() {
        assertEquals(3.375, CostCalculator.lineCost(150, 4.500, 200), DELTA);
    }

    @Test
    public void ingredientsCost_sumsAllLines() {
        assertEquals(12.485, CostCalculator.ingredientsCost(chocolateCake()), DELTA);
    }

    @Test
    public void costPrice_addsExtraCosts() {
        double ingredients = CostCalculator.ingredientsCost(chocolateCake());
        assertEquals(14.485, CostCalculator.costPrice(ingredients, 2.000), DELTA);
    }

    @Test
    public void costPerPortion_dividesByPortions() {
        assertEquals(1.810625, CostCalculator.costPerPortion(14.485, 8), DELTA);
    }

    // ------------------------------------------------------------ Prix conseillé et arrondi

    @Test
    public void suggestedPrice_appliesMarginAndRoundsUpToHalfDinar() {
        // 14,485 × 1,40 = 20,279 → 20,500
        assertEquals(20.5, CostCalculator.suggestedPrice(14.485, 40), DELTA);
        // Tarte aux amandes : 14,0325 × 1,50 = 21,04875 → 21,500
        assertEquals(21.5, CostCalculator.suggestedPrice(14.0325, 50), DELTA);
        // Cheesecake : 21,746 × 1,45 = 31,5317 → 32,000
        assertEquals(32.0, CostCalculator.suggestedPrice(21.746, 45), DELTA);
    }

    @Test
    public void suggestedPrice_withZeroMargin_isRoundedCostPrice() {
        assertEquals(10.5, CostCalculator.suggestedPrice(10.2, 0), DELTA);
    }

    @Test
    public void roundUpToHalfDinar_keepsExactMultiples() {
        assertEquals(20.0, CostCalculator.roundUpToHalfDinar(20.0), DELTA);
        assertEquals(20.5, CostCalculator.roundUpToHalfDinar(20.5), DELTA);
    }

    @Test
    public void roundUpToHalfDinar_roundsUp() {
        assertEquals(20.5, CostCalculator.roundUpToHalfDinar(20.001), DELTA);
        assertEquals(21.0, CostCalculator.roundUpToHalfDinar(20.501), DELTA);
        assertEquals(0.5, CostCalculator.roundUpToHalfDinar(0.1), DELTA);
    }

    @Test
    public void roundUpToHalfDinar_ignoresFloatingPointNoise() {
        // 0,1 + 0,2 vaut 0,30000000000000004 en double : ne doit pas passer à 1,000.
        assertEquals(0.5, CostCalculator.roundUpToHalfDinar(0.1 + 0.2), DELTA);
        // 3 × 7,000 calculé en flottant reste 21,000.
        assertEquals(21.0, CostCalculator.roundUpToHalfDinar(7.0 * 1.5 * 2), DELTA);
        assertEquals(1.0, CostCalculator.roundUpToHalfDinar(1.0000000001), DELTA);
    }

    @Test
    public void roundUpToHalfDinar_nonPositive_isZero() {
        assertEquals(0, CostCalculator.roundUpToHalfDinar(0), DELTA);
        assertEquals(0, CostCalculator.roundUpToHalfDinar(-3), DELTA);
        assertEquals(0, CostCalculator.roundUpToHalfDinar(Double.NaN), DELTA);
    }

    // ------------------------------------------------------------ Commandes

    @Test
    public void remainingToPay_isSalePriceMinusAmountPaid() {
        assertEquals(10.5, CostCalculator.remainingToPay(20.5, 10), DELTA);
        assertEquals(0, CostCalculator.remainingToPay(21.5, 21.5), DELTA);
    }

    @Test
    public void orderProfit_subtractsCostTimesQuantity() {
        // Cheesecake ×2 au prix conseillé : 64,000 − 2 × 21,746 = 20,508
        assertEquals(20.508, CostCalculator.orderProfit(64.0, 21.746, 2), DELTA);
        assertEquals(43.492, CostCalculator.orderCost(21.746, 2), DELTA);
    }

    @Test
    public void isLoss_whenProfitNegative() {
        // Commande de Nour : 12,000 DT pour un gâteau qui coûte 14,485 DT.
        double profit = CostCalculator.orderProfit(12.0, 14.485, 1);
        assertEquals(-2.485, profit, DELTA);
        assertTrue(CostCalculator.isLoss(profit));
    }

    @Test
    public void isLoss_falseWhenProfitPositiveOrZero() {
        assertFalse(CostCalculator.isLoss(CostCalculator.orderProfit(20.5, 14.485, 1)));
        assertFalse(CostCalculator.isLoss(0));
        // Bruit de virgule flottante (≈ -1e-15) : pas une vente à perte.
        assertFalse(CostCalculator.isLoss(CostCalculator.orderProfit(0.3, 0.1 + 0.2, 1)));
    }

    @Test
    public void realMarginPercent_isProfitOverCost() {
        assertEquals(50, CostCalculator.realMarginPercent(15, 10), DELTA);
        assertEquals(-20, CostCalculator.realMarginPercent(8, 10), DELTA);
    }

    @Test
    public void sharePercent_isPartOverTotal() {
        assertEquals(25, CostCalculator.sharePercent(2.5, 10), DELTA);
    }

    // ------------------------------------------------------------ Divisions par zéro et valeurs vides

    @Test
    public void unitCost_withZeroOrInvalidPackQuantity_isZero() {
        assertEquals(0, CostCalculator.unitCost(5, 0), DELTA);
        assertEquals(0, CostCalculator.unitCost(5, -10), DELTA);
        assertEquals(0, CostCalculator.unitCost(5, Double.NaN), DELTA);
        assertEquals(0, CostCalculator.lineCost(100, 5, 0), DELTA);
    }

    @Test
    public void costPerPortion_withZeroPortions_isZero() {
        assertEquals(0, CostCalculator.costPerPortion(14.485, 0), DELTA);
        assertEquals(0, CostCalculator.costPerPortion(14.485, -2), DELTA);
    }

    @Test
    public void ingredientsCost_withEmptyOrNullList_isZero() {
        assertEquals(0, CostCalculator.ingredientsCost(Collections.emptyList()), DELTA);
        assertEquals(0, CostCalculator.ingredientsCost(null), DELTA);
        List<CostCalculator.CostLine> withNull = new ArrayList<>();
        withNull.add(null);
        withNull.add(line(10, 0.300, 10));
        assertEquals(0.3, CostCalculator.ingredientsCost(withNull), DELTA);
    }

    @Test
    public void emptyRecipe_costsOnlyItsExtraCosts() {
        double cost = CostCalculator.costPrice(CostCalculator.ingredientsCost(Collections.emptyList()), 2.0);
        assertEquals(2.0, cost, DELTA);
        assertEquals(3.0, CostCalculator.suggestedPrice(cost, 40), DELTA); // 2,800 → 3,000
    }

    @Test
    public void suggestedPrice_withZeroCost_isZero() {
        assertEquals(0, CostCalculator.suggestedPrice(0, 40), DELTA);
    }

    @Test
    public void ratios_withZeroTotal_areZero() {
        assertEquals(0, CostCalculator.realMarginPercent(10, 0), DELTA);
        assertEquals(0, CostCalculator.sharePercent(5, 0), DELTA);
    }

    @Test
    public void negativeQuantities_costNothing() {
        assertEquals(0, CostCalculator.lineCost(-5, 1.2, 1000), DELTA);
        assertEquals(0, CostCalculator.orderCost(14.485, -1), DELTA);
    }
}
