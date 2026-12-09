package com.eyagassab.patipro.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.eyagassab.patipro.data.entity.Recipe;

import java.util.List;

/** Accès aux recettes. */
@Dao
public interface RecipeDao {

    @Insert
    long insert(Recipe recipe);

    @Update
    void update(Recipe recipe);

    @Delete
    void delete(Recipe recipe);

    @Query("SELECT * FROM recipes ORDER BY name")
    LiveData<List<Recipe>> getAll();

    @Query("SELECT * FROM recipes WHERE id = :id")
    LiveData<Recipe> getById(long id);

    /** Nombre de commandes liées à cette recette. */
    @Query("SELECT COUNT(*) FROM orders WHERE recipeId = :recipeId")
    int countOrdersUsing(long recipeId);
}
