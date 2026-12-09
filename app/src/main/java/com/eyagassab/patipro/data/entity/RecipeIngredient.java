package com.eyagassab.patipro.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Liaison recette ↔ ingrédient avec la quantité utilisée (dans l'unité de l'ingrédient).
 * Supprimer une recette supprime ses lignes ; un ingrédient utilisé ne peut pas être supprimé.
 */
@Entity(tableName = "recipe_ingredients",
        foreignKeys = {
                @ForeignKey(entity = Recipe.class, parentColumns = "id", childColumns = "recipeId",
                        onDelete = ForeignKey.CASCADE),
                @ForeignKey(entity = Ingredient.class, parentColumns = "id", childColumns = "ingredientId",
                        onDelete = ForeignKey.RESTRICT)
        },
        indices = {@Index("recipeId"), @Index("ingredientId")})
public class RecipeIngredient {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long recipeId;

    public long ingredientId;

    /** Quantité utilisée (> 0), dans l'unité de l'ingrédient. */
    public double quantity;

    public RecipeIngredient() {
    }

    @Ignore
    public RecipeIngredient(long recipeId, long ingredientId, double quantity) {
        this.recipeId = recipeId;
        this.ingredientId = ingredientId;
        this.quantity = quantity;
    }
}
