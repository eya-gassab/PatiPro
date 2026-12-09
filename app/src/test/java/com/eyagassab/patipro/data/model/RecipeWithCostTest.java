package com.eyagassab.patipro.data.model;

import static org.junit.Assert.assertEquals;

import com.eyagassab.patipro.data.entity.Recipe;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Tests du calcul à la volée des coûts d'une liste de recettes. */
public class RecipeWithCostTest {

    private static final double DELTA = 1e-9;

    private static RecipeIngredientDetail line(long recipeId, double quantity, double packPrice,
                                               double packQuantity) {
        RecipeIngredientDetail line = new RecipeIngredientDetail();
        line.recipeId = recipeId;
        line.quantity = quantity;
        line.packPrice = packPrice;
        line.packQuantity = packQuantity;
        return line;
    }

    private static Recipe recipe(long id, int portions, double extraCosts, double margin) {
        Recipe recipe = new Recipe("Recette " + id, portions, extraCosts, margin, null);
        recipe.id = id;
        return recipe;
    }

    @Test
    public void combine_assignsLinesToTheirRecipe() {
        List<RecipeWithCost> result = RecipeWithCost.combine(
                Arrays.asList(recipe(1, 8, 2, 40), recipe(2, 4, 1, 50)),
                Arrays.asList(line(1, 200, 6.5, 200), line(2, 500, 1.2, 1000), line(1, 4, 13.5, 30)));

        RecipeWithCost first = result.get(0);
        assertEquals(2, first.ingredientCount);
        assertEquals(8.3, first.ingredientsCost, DELTA);       // 6,500 + 1,800
        assertEquals(10.3, first.costPrice, DELTA);            // + 2,000 de frais
        assertEquals(1.2875, first.costPerPortion, DELTA);
        assertEquals(14.5, first.suggestedPrice, DELTA);       // 14,42 → 14,500

        RecipeWithCost second = result.get(1);
        assertEquals(1, second.ingredientCount);
        assertEquals(1.6, second.costPrice, DELTA);            // 0,600 + 1,000
    }

    @Test
    public void recipeWithoutIngredient_costsItsExtraCosts() {
        List<RecipeWithCost> result = RecipeWithCost.combine(
                Collections.singletonList(recipe(1, 0, 2, 40)), Collections.emptyList());
        assertEquals(0, result.get(0).ingredientCount);
        assertEquals(2, result.get(0).costPrice, DELTA);
        assertEquals(0, result.get(0).costPerPortion, DELTA); // 0 part : pas de division par zéro
    }

    @Test
    public void changingAnIngredientPrice_updatesTheRecipeCost() {
        Recipe cake = recipe(1, 8, 2, 40);
        RecipeIngredientDetail chocolate = line(1, 200, 6.5, 200);
        assertEquals(8.5, new RecipeWithCost(cake, Collections.singletonList(chocolate)).costPrice, DELTA);

        chocolate.packPrice = 8.0; // le chocolat augmente
        RecipeWithCost updated = new RecipeWithCost(cake, Collections.singletonList(chocolate));
        assertEquals(10.0, updated.costPrice, DELTA);
        assertEquals(14.0, updated.suggestedPrice, DELTA);
    }
}
