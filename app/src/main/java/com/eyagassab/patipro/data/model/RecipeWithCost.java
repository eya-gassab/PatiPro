package com.eyagassab.patipro.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.eyagassab.patipro.data.entity.Recipe;
import com.eyagassab.patipro.domain.CostCalculator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Recette accompagnée de ses coûts, calculés par {@link CostCalculator} à partir des
 * prix actuels des ingrédients (jamais stockés en base).
 */
public class RecipeWithCost {

    @NonNull
    public final Recipe recipe;
    public final int ingredientCount;
    public final double ingredientsCost;
    public final double costPrice;
    public final double costPerPortion;
    public final double suggestedPrice;

    public RecipeWithCost(@NonNull Recipe recipe, @Nullable List<? extends CostCalculator.CostLine> lines) {
        this.recipe = recipe;
        this.ingredientCount = lines == null ? 0 : lines.size();
        this.ingredientsCost = CostCalculator.ingredientsCost(lines);
        this.costPrice = CostCalculator.costPrice(ingredientsCost, recipe.extraCosts);
        this.costPerPortion = CostCalculator.costPerPortion(costPrice, recipe.portions);
        this.suggestedPrice = CostCalculator.suggestedPrice(costPrice, recipe.marginPercent);
    }

    /** Associe chaque recette à ses lignes d'ingrédients (toutes recettes confondues). */
    @NonNull
    public static List<RecipeWithCost> combine(@NonNull List<Recipe> recipes,
                                               @NonNull List<RecipeIngredientDetail> allLines) {
        Map<Long, List<RecipeIngredientDetail>> linesByRecipe = new HashMap<>();
        for (RecipeIngredientDetail line : allLines) {
            List<RecipeIngredientDetail> lines = linesByRecipe.get(line.recipeId);
            if (lines == null) {
                lines = new ArrayList<>();
                linesByRecipe.put(line.recipeId, lines);
            }
            lines.add(line);
        }
        List<RecipeWithCost> result = new ArrayList<>(recipes.size());
        for (Recipe recipe : recipes) {
            List<RecipeIngredientDetail> lines = linesByRecipe.get(recipe.id);
            result.add(new RecipeWithCost(recipe, lines == null ? Collections.emptyList() : lines));
        }
        return result;
    }

    /** Vrai si l'affichage de cette recette est identique à celui de {@code other}. */
    public boolean sameContentAs(@NonNull RecipeWithCost other) {
        return recipe.name.equals(other.recipe.name)
                && recipe.portions == other.recipe.portions
                && ingredientCount == other.ingredientCount
                && costPrice == other.costPrice
                && suggestedPrice == other.suggestedPrice;
    }
}
