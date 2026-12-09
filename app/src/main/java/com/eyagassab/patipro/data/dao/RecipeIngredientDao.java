package com.eyagassab.patipro.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.eyagassab.patipro.data.entity.RecipeIngredient;
import com.eyagassab.patipro.data.model.RecipeIngredientDetail;

import java.util.List;

/** Accès aux lignes d'ingrédients des recettes. */
@Dao
public interface RecipeIngredientDao {

    String DETAIL_SELECT = "SELECT ri.id, ri.recipeId, ri.ingredientId, ri.quantity, "
            + "i.name AS ingredientName, i.unit, i.packQuantity, i.packPrice "
            + "FROM recipe_ingredients ri INNER JOIN ingredients i ON i.id = ri.ingredientId ";

    @Insert
    void insertAll(List<RecipeIngredient> lines);

    @Query("DELETE FROM recipe_ingredients WHERE recipeId = :recipeId")
    void deleteForRecipe(long recipeId);

    /** Lignes détaillées d'une recette (pour la décomposition des coûts). */
    @Query(DETAIL_SELECT + "WHERE ri.recipeId = :recipeId ORDER BY i.name")
    LiveData<List<RecipeIngredientDetail>> getDetailsForRecipe(long recipeId);

    /** Toutes les lignes détaillées, pour calculer à la volée le coût de chaque recette. */
    @Query(DETAIL_SELECT + "ORDER BY ri.recipeId")
    LiveData<List<RecipeIngredientDetail>> getAllDetails();
}
