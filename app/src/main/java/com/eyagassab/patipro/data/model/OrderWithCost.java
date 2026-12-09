package com.eyagassab.patipro.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.eyagassab.patipro.data.entity.CustomerOrder;
import com.eyagassab.patipro.data.entity.OrderStatus;
import com.eyagassab.patipro.domain.CostCalculator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Commande accompagnée de son gâteau et de ses montants calculés à la volée :
 * coût de revient, bénéfice, reste à payer, vente à perte.
 */
public class OrderWithCost {

    @NonNull
    public final CustomerOrder order;
    @NonNull
    public final String recipeName;
    /** Prix de revient d'un gâteau. */
    public final double unitCostPrice;
    /** Prix de revient de toute la commande (× quantité). */
    public final double totalCost;
    public final double profit;
    public final double remainingToPay;
    public final boolean loss;

    public OrderWithCost(@NonNull CustomerOrder order, @Nullable RecipeWithCost recipe) {
        this.order = order;
        this.recipeName = recipe == null ? "" : recipe.recipe.name;
        this.unitCostPrice = recipe == null ? 0 : recipe.costPrice;
        this.totalCost = CostCalculator.orderCost(unitCostPrice, order.quantity);
        this.profit = CostCalculator.orderProfit(order.salePrice, unitCostPrice, order.quantity);
        this.remainingToPay = CostCalculator.remainingToPay(order.salePrice, order.amountPaid);
        this.loss = CostCalculator.isLoss(profit);
    }

    /** Vrai si la commande est entièrement payée (au millime près). */
    public boolean isSettled() {
        return Math.round(remainingToPay * 1000) <= 0;
    }

    /** Vrai si la date de livraison est passée et que la commande n'est pas livrée. */
    public boolean isLate(long todayStart) {
        return order.deliveryDate < todayStart && order.status != OrderStatus.LIVRE;
    }

    /** Associe chaque commande à sa recette (et donc à son coût actuel). */
    @NonNull
    public static List<OrderWithCost> combine(@NonNull List<CustomerOrder> orders,
                                              @NonNull List<RecipeWithCost> recipes) {
        Map<Long, RecipeWithCost> recipesById = new HashMap<>();
        for (RecipeWithCost recipe : recipes) {
            recipesById.put(recipe.recipe.id, recipe);
        }
        List<OrderWithCost> result = new ArrayList<>(orders.size());
        for (CustomerOrder order : orders) {
            result.add(new OrderWithCost(order, recipesById.get(order.recipeId)));
        }
        return result;
    }

    /** Vrai si l'affichage de cette commande est identique à celui de {@code other}. */
    public boolean sameContentAs(@NonNull OrderWithCost other) {
        CustomerOrder o = other.order;
        return order.clientName.equals(o.clientName)
                && order.quantity == o.quantity
                && order.deliveryDate == o.deliveryDate
                && order.salePrice == o.salePrice
                && order.amountPaid == o.amountPaid
                && order.status == o.status
                && recipeName.equals(other.recipeName)
                && profit == other.profit;
    }
}
