package com.eyagassab.patipro.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.eyagassab.patipro.data.entity.CustomerOrder;
import com.eyagassab.patipro.data.entity.OrderStatus;
import com.eyagassab.patipro.data.entity.Recipe;
import com.eyagassab.patipro.data.model.OrderWithCost;
import com.eyagassab.patipro.data.model.RecipeWithCost;
import com.eyagassab.patipro.util.DateFormat;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

/** Tests des statistiques du tableau de bord (cahier des charges, section 5). */
public class DashboardStatsTest {

    private static final double DELTA = 1e-6;

    /** Un mercredi en milieu de mois : J-1 et J+7 restent dans le même mois. */
    private static final long TODAY = day(2026, Calendar.DECEMBER, 9);

    private static long day(int year, int month, int dayOfMonth) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, month, dayOfMonth);
        return calendar.getTimeInMillis();
    }

    /** Recette dont le prix de revient vaut exactement {@code costPrice} (frais annexes seuls). */
    private static RecipeWithCost recipe(long id, String name, double costPrice) {
        Recipe recipe = new Recipe(name, 8, costPrice, 40, null);
        recipe.id = id;
        return new RecipeWithCost(recipe, Collections.emptyList());
    }

    private static final RecipeWithCost CHOCOLATE = recipe(1, "Gâteau au chocolat", 14.485);
    private static final RecipeWithCost CHEESECAKE = recipe(2, "Cheesecake", 21.746);
    private static final RecipeWithCost TART = recipe(3, "Tarte aux amandes", 14.0325);

    private static OrderWithCost order(RecipeWithCost recipe, int quantity, int daysFromToday,
                                       double salePrice, double paid, OrderStatus status) {
        CustomerOrder order = new CustomerOrder();
        order.clientName = "Cliente";
        order.recipeId = recipe.recipe.id;
        order.quantity = quantity;
        order.deliveryDate = DateFormat.addDays(TODAY, daysFromToday);
        order.salePrice = salePrice;
        order.amountPaid = paid;
        order.status = status;
        return new OrderWithCost(order, recipe);
    }

    /** Les 4 commandes de démonstration. */
    private static List<OrderWithCost> demoOrders() {
        return Arrays.asList(
                order(CHOCOLATE, 1, 2, 20.5, 10, OrderStatus.A_PREPARER),  // Amira
                order(CHEESECAKE, 2, 5, 64, 0, OrderStatus.A_PREPARER),    // Sana
                order(TART, 1, -1, 21.5, 21.5, OrderStatus.LIVRE),         // Yasmine
                order(CHOCOLATE, 1, 1, 12, 5, OrderStatus.PRET));          // Nour : vente à perte
    }

    @Test
    public void orderWithCost_computesProfitRemainingAndLoss() {
        OrderWithCost nour = demoOrders().get(3);
        assertEquals(14.485, nour.totalCost, DELTA);
        assertEquals(-2.485, nour.profit, DELTA);
        assertEquals(7, nour.remainingToPay, DELTA);
        assertTrue(nour.loss);
        assertFalse(nour.isSettled());
        assertTrue(demoOrders().get(2).isSettled());
    }

    @Test
    public void upcoming_excludesDeliveredAndIsSortedByDate() {
        DashboardStats stats = DashboardStats.compute(demoOrders(), TODAY);
        assertEquals(3, stats.upcomingCount);
        assertEquals(1, DateFormat.daysBetween(TODAY, stats.upcoming.get(0).order.deliveryDate)); // Nour
        assertEquals(2, DateFormat.daysBetween(TODAY, stats.upcoming.get(1).order.deliveryDate)); // Amira
        assertEquals(5, DateFormat.daysBetween(TODAY, stats.upcoming.get(2).order.deliveryDate)); // Sana
    }

    @Test
    public void upcoming_coversTodayToSevenDaysAndKeepsAtMostFive() {
        List<OrderWithCost> orders = new ArrayList<>();
        for (int days = 0; days <= 8; days++) {
            orders.add(order(CHOCOLATE, 1, days, 20.5, 0, OrderStatus.A_PREPARER));
        }
        DashboardStats stats = DashboardStats.compute(orders, TODAY);
        assertEquals(8, stats.upcomingCount); // J à J+7 ; J+8 exclu
        assertEquals(DashboardStats.UPCOMING_MAX, stats.upcoming.size());
        assertEquals(TODAY, stats.upcoming.get(0).order.deliveryDate);
    }

    @Test
    public void lateOrders_arePastAndNotDelivered() {
        List<OrderWithCost> orders = new ArrayList<>(demoOrders()); // Yasmine : passée mais livrée
        assertEquals(0, DashboardStats.compute(orders, TODAY).lateCount);
        orders.add(order(CHOCOLATE, 1, -3, 20.5, 0, OrderStatus.PRET));
        orders.add(order(CHOCOLATE, 1, -1, 20.5, 0, OrderStatus.A_PREPARER));
        assertEquals(2, DashboardStats.compute(orders, TODAY).lateCount);
    }

    @Test
    public void outstanding_sumsWhatRemainsToBePaid() {
        // 10,500 + 64,000 + 0 + 7,000
        assertEquals(81.5, DashboardStats.compute(demoOrders(), TODAY).outstanding, DELTA);
    }

    @Test
    public void monthFigures_onlyCountOrdersDeliveredThisMonth() {
        List<OrderWithCost> orders = new ArrayList<>(demoOrders());
        orders.add(order(CHOCOLATE, 1, 30, 100, 0, OrderStatus.A_PREPARER)); // janvier : exclue
        orders.add(order(CHOCOLATE, 1, -10, 50, 50, OrderStatus.LIVRE));    // novembre : exclue
        DashboardStats stats = DashboardStats.compute(orders, TODAY);
        assertEquals(4, stats.monthOrderCount);
        assertEquals(118, stats.monthRevenue, DELTA);         // 20,5 + 64 + 21,5 + 12
        assertEquals(31.5055, stats.monthProfit, DELTA);      // 6,015 + 20,508 + 7,4675 − 2,485
    }

    @Test
    public void lossCount_countsNegativeProfits() {
        assertEquals(1, DashboardStats.compute(demoOrders(), TODAY).lossCount);
    }

    @Test
    public void bestRecipe_hasBestAverageRealMargin() {
        // Chocolat : (41,5 % − 17,2 %) / 2 ; Cheesecake : 47,2 % ; Tarte : 53,2 %
        DashboardStats stats = DashboardStats.compute(demoOrders(), TODAY);
        assertEquals("Tarte aux amandes", stats.bestRecipeName);
        assertEquals(7.4675 / 14.0325 * 100, stats.bestRecipeMarginPercent, DELTA);
    }

    @Test
    public void noOrders_givesZerosAndNoBestRecipe() {
        DashboardStats stats = DashboardStats.compute(Collections.emptyList(), TODAY);
        assertEquals(0, stats.upcomingCount);
        assertTrue(stats.upcoming.isEmpty());
        assertEquals(0, stats.lateCount);
        assertEquals(0, stats.outstanding, DELTA);
        assertEquals(0, stats.monthRevenue, DELTA);
        assertEquals(0, stats.lossCount);
        assertNull(stats.bestRecipeName);
    }

    @Test
    public void bestRecipe_doesNotMixRecipesWithSameName() {
        // Deux recettes homonymes : seule la seconde (marge 100 %) doit l'emporter, sans moyenne commune.
        RecipeWithCost first = recipe(10, "Gâteau", 10);
        RecipeWithCost second = recipe(11, "Gâteau", 10);
        RecipeWithCost other = recipe(12, "Tarte", 10);
        DashboardStats stats = DashboardStats.compute(Arrays.asList(
                order(first, 1, 1, 10, 0, OrderStatus.A_PREPARER),    // marge 0 %
                order(second, 1, 1, 20, 0, OrderStatus.A_PREPARER),   // marge 100 %
                order(other, 1, 1, 18, 0, OrderStatus.A_PREPARER)),   // marge 80 %
                TODAY);
        assertEquals("Gâteau", stats.bestRecipeName);
        assertEquals(100, stats.bestRecipeMarginPercent, DELTA);
    }
}
