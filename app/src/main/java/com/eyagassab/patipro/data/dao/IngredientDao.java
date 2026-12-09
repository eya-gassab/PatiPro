package com.eyagassab.patipro.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.eyagassab.patipro.data.entity.Ingredient;

import java.util.List;

/** Accès aux ingrédients. */
@Dao
public interface IngredientDao {

    @Insert
    long insert(Ingredient ingredient);

    @Update
    void update(Ingredient ingredient);

    @Delete
    void delete(Ingredient ingredient);

    @Query("SELECT * FROM ingredients ORDER BY name")
    LiveData<List<Ingredient>> getAll();

    @Query("SELECT * FROM ingredients WHERE id = :id")
    LiveData<Ingredient> getById(long id);

    /** Nombre d'autres ingrédients portant déjà ce nom (casse ignorée). */
    @Query("SELECT COUNT(*) FROM ingredients WHERE name = :name COLLATE NOCASE AND id != :excludedId")
    int countWithName(String name, long excludedId);

    /** Nombre de recettes distinctes qui utilisent cet ingrédient. */
    @Query("SELECT COUNT(DISTINCT recipeId) FROM recipe_ingredients WHERE ingredientId = :ingredientId")
    int countRecipesUsing(long ingredientId);
}
