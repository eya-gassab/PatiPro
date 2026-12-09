package com.eyagassab.patipro.domain;

import java.util.List;

/**
 * Calculs métier de PâtiPro (prix de revient, prix conseillé, bénéfice…).
 *
 * <p>Classe Java pure, sans dépendance Android, testée en JUnit. Toutes les méthodes
 * sont tolérantes aux valeurs absurdes : une division par zéro (portions = 0,
 * paquet de quantité 0, liste vide…) donne 0 au lieu de planter.</p>
 */
public final class CostCalculator {

    /** Marge proposée par défaut pour une nouvelle recette (%). */
    public static final double DEFAULT_MARGIN_PERCENT = 40;

    /** Pas d'arrondi du prix conseillé, en millimes (0,500 DT). */
    private static final long PRICE_STEP_MILLIMES = 500;

    /** Une ligne d'ingrédient d'une recette, telle que nécessaire au calcul du coût. */
    public interface CostLine {
        /** Quantité utilisée, dans l'unité de l'ingrédient. */
        double getQuantity();

        /** Prix du paquet acheté (DT). */
        double getPackPrice();

        /** Quantité contenue dans le paquet, dans l'unité de l'ingrédient. */
        double getPackQuantity();
    }

    private CostCalculator() {
    }

    /** Coût d'une unité d'ingrédient (1 g, 1 ml ou 1 pièce) = prix du paquet / quantité du paquet. */
    public static double unitCost(double packPrice, double packQuantity) {
        if (!(packQuantity > 0) || !(packPrice > 0)) {
            return 0;
        }
        return packPrice / packQuantity;
    }

    /** Coût d'une ligne de recette = quantité × coût unitaire. */
    public static double lineCost(double quantity, double packPrice, double packQuantity) {
        if (!(quantity > 0)) {
            return 0;
        }
        return quantity * unitCost(packPrice, packQuantity);
    }

    /** Coût des ingrédients d'une recette = Σ (quantité × prix du paquet / quantité du paquet). */
    public static double ingredientsCost(List<? extends CostLine> lines) {
        if (lines == null) {
            return 0;
        }
        double total = 0;
        for (CostLine line : lines) {
            if (line != null) {
                total += lineCost(line.getQuantity(), line.getPackPrice(), line.getPackQuantity());
            }
        }
        return total;
    }

    /** Prix de revient = coût des ingrédients + frais annexes (emballage, énergie…). */
    public static double costPrice(double ingredientsCost, double extraCosts) {
        return positive(ingredientsCost) + positive(extraCosts);
    }

    /** Coût d'une part = prix de revient / nombre de parts (0 si aucune part). */
    public static double costPerPortion(double costPrice, int portions) {
        if (portions <= 0) {
            return 0;
        }
        return positive(costPrice) / portions;
    }

    /**
     * Prix de vente conseillé = prix de revient × (1 + marge / 100),
     * arrondi au 0,500 DT supérieur.
     */
    public static double suggestedPrice(double costPrice, double marginPercent) {
        double raw = positive(costPrice) * (1 + positive(marginPercent) / 100);
        return roundUpToHalfDinar(raw);
    }

    /**
     * Arrondit un montant au 0,500 DT supérieur (20,279 → 20,500 ; 20,000 → 20,000).
     * Le montant est d'abord ramené au millime pour éviter les erreurs de virgule flottante.
     */
    public static double roundUpToHalfDinar(double amount) {
        if (!(amount > 0)) {
            return 0;
        }
        long millimes = Math.round(amount * 1000);
        long steps = (millimes + PRICE_STEP_MILLIMES - 1) / PRICE_STEP_MILLIMES;
        return steps * PRICE_STEP_MILLIMES / 1000.0;
    }

    /** Reste à payer d'une commande = prix de vente − montant déjà encaissé. */
    public static double remainingToPay(double salePrice, double amountPaid) {
        return salePrice - amountPaid;
    }

    /** Coût de revient total d'une commande = prix de revient d'un gâteau × quantité. */
    public static double orderCost(double costPrice, int quantity) {
        return positive(costPrice) * Math.max(quantity, 0);
    }

    /** Bénéfice d'une commande = prix de vente − (prix de revient × quantité). */
    public static double orderProfit(double salePrice, double costPrice, int quantity) {
        return salePrice - orderCost(costPrice, quantity);
    }

    /** Vrai si le bénéfice est négatif (au millime près) : la commande est une vente à perte. */
    public static boolean isLoss(double profit) {
        return Math.round(profit * 1000) < 0;
    }

    /**
     * Marge réelle (%) d'une vente = bénéfice / coût total × 100,
     * comparable au pourcentage de marge saisi dans la recette. 0 si le coût est nul.
     */
    public static double realMarginPercent(double salePrice, double totalCost) {
        if (!(totalCost > 0)) {
            return 0;
        }
        return (salePrice - totalCost) / totalCost * 100;
    }

    /** Part (%) d'un montant dans un total, par ex. un ingrédient dans le prix de revient. */
    public static double sharePercent(double part, double total) {
        if (!(total > 0)) {
            return 0;
        }
        return positive(part) / total * 100;
    }

    private static double positive(double value) {
        return value > 0 ? value : 0;
    }
}
