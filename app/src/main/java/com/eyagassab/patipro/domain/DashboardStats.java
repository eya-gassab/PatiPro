package com.eyagassab.patipro.domain;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.eyagassab.patipro.data.entity.OrderStatus;
import com.eyagassab.patipro.data.model.OrderWithCost;
import com.eyagassab.patipro.util.DateFormat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Statistiques du tableau de bord (cahier des charges, section 5), calculées à partir
 * des commandes et de la date du jour. Aucune dépendance Android : testé en JUnit.
 */
public final class DashboardStats {

    /** Nombre de jours couverts par « À livrer dans les 7 prochains jours ». */
    public static final int UPCOMING_DAYS = 7;
    /** Nombre maximal de prochaines livraisons affichées. */
    public static final int UPCOMING_MAX = 5;

    /** Prochaines livraisons non livrées (aujourd'hui → J+7), triées par date, 5 au plus. */
    @NonNull
    public final List<OrderWithCost> upcoming;
    /** Nombre total de livraisons prévues sur les 7 prochains jours. */
    public final int upcomingCount;
    /** Commandes dont la date est passée et qui ne sont pas livrées. */
    public final int lateCount;
    /** Σ (prix − montant payé) de toutes les commandes. */
    public final double outstanding;
    /** Σ prix des commandes livrables ce mois-ci. */
    public final double monthRevenue;
    /** Σ bénéfice des commandes livrables ce mois-ci. */
    public final double monthProfit;
    public final int monthOrderCount;
    /** Nombre de commandes dont le bénéfice est négatif. */
    public final int lossCount;
    /** Recette à la meilleure marge réelle moyenne, ou null s'il n'y a aucune commande. */
    @Nullable
    public final String bestRecipeName;
    public final double bestRecipeMarginPercent;

    private DashboardStats(Builder b) {
        upcoming = b.upcoming;
        upcomingCount = b.upcomingCount;
        lateCount = b.lateCount;
        outstanding = b.outstanding;
        monthRevenue = b.monthRevenue;
        monthProfit = b.monthProfit;
        monthOrderCount = b.monthOrderCount;
        lossCount = b.lossCount;
        bestRecipeName = b.bestRecipeName;
        bestRecipeMarginPercent = b.bestRecipeMargin;
    }

    /**
     * @param orders     toutes les commandes avec leurs coûts
     * @param todayStart début de la journée d'aujourd'hui
     */
    @NonNull
    public static DashboardStats compute(@NonNull List<OrderWithCost> orders, long todayStart) {
        Builder b = new Builder();
        long upcomingEnd = DateFormat.addDays(todayStart, UPCOMING_DAYS + 1); // J+7 inclus
        long monthStart = DateFormat.startOfMonth(todayStart);
        long monthEnd = DateFormat.startOfNextMonth(todayStart);

        List<OrderWithCost> upcoming = new ArrayList<>();
        Map<Long, double[]> marginsByRecipe = new HashMap<>(); // id recette → {somme des marges, nombre}
        Map<Long, String> recipeNames = new HashMap<>();

        for (OrderWithCost item : orders) {
            long date = item.order.deliveryDate;
            boolean delivered = item.order.status == OrderStatus.LIVRE;

            if (!delivered && date >= todayStart && date < upcomingEnd) {
                upcoming.add(item);
            }
            if (item.isLate(todayStart)) {
                b.lateCount++;
            }
            b.outstanding += item.remainingToPay;
            if (date >= monthStart && date < monthEnd) {
                b.monthRevenue += item.order.salePrice;
                b.monthProfit += item.profit;
                b.monthOrderCount++;
            }
            if (item.loss) {
                b.lossCount++;
            }
            if (!item.recipeName.isEmpty()) {
                double[] sum = marginsByRecipe.get(item.order.recipeId);
                if (sum == null) {
                    sum = new double[2];
                    marginsByRecipe.put(item.order.recipeId, sum);
                    recipeNames.put(item.order.recipeId, item.recipeName);
                }
                sum[0] += CostCalculator.realMarginPercent(item.order.salePrice, item.totalCost);
                sum[1]++;
            }
        }

        Collections.sort(upcoming, (x, y) -> Long.compare(x.order.deliveryDate, y.order.deliveryDate));
        b.upcomingCount = upcoming.size();
        b.upcoming = upcoming.size() > UPCOMING_MAX
                ? new ArrayList<>(upcoming.subList(0, UPCOMING_MAX)) : upcoming;

        for (Map.Entry<Long, double[]> entry : marginsByRecipe.entrySet()) {
            double average = entry.getValue()[0] / entry.getValue()[1];
            String name = recipeNames.get(entry.getKey());
            boolean better = b.bestRecipeName == null || average > b.bestRecipeMargin
                    || (average == b.bestRecipeMargin && name.compareTo(b.bestRecipeName) < 0);
            if (better) {
                b.bestRecipeName = name;
                b.bestRecipeMargin = average;
            }
        }
        return new DashboardStats(b);
    }

    private static final class Builder {
        List<OrderWithCost> upcoming = Collections.emptyList();
        int upcomingCount;
        int lateCount;
        double outstanding;
        double monthRevenue;
        double monthProfit;
        int monthOrderCount;
        int lossCount;
        String bestRecipeName;
        double bestRecipeMargin;
    }
}
