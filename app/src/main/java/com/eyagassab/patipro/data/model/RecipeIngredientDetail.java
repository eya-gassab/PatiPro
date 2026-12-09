package com.eyagassab.patipro.data.model;

import androidx.annotation.NonNull;

import com.eyagassab.patipro.domain.CostCalculator;

/**
 * Ligne de recette jointe à son ingrédient (nom, unité, prix du paquet),
 * directement utilisable par {@link CostCalculator}.
 */
public class RecipeIngredientDetail implements CostCalculator.CostLine {

    /** Identifiant de la ligne {@code recipe_ingredients}. */
    public long id;
    public long recipeId;
    public long ingredientId;
    public double quantity;

    @NonNull
    public String ingredientName = "";
    @NonNull
    public String unit = "";
    public double packQuantity;
    public double packPrice;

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

    /** Coût de cette ligne dans la recette (DT). */
    public double getCost() {
        return CostCalculator.lineCost(quantity, packPrice, packQuantity);
    }
}
