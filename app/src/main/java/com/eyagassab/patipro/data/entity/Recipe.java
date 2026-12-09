package com.eyagassab.patipro.data.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

import com.eyagassab.patipro.domain.CostCalculator;

/**
 * Recette (un gâteau). Ses coûts ne sont jamais stockés : ils sont recalculés à partir
 * des ingrédients ({@link RecipeIngredient}) pour suivre les changements de prix.
 */
@Entity(tableName = "recipes")
public class Recipe {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name = "";

    /** Nombre de parts (≥ 1). */
    public int portions = 1;

    /** Frais annexes en DT : emballage, boîte, gaz/électricité. */
    public double extraCosts;

    /** Marge souhaitée en %. */
    public double marginPercent = CostCalculator.DEFAULT_MARGIN_PERCENT;

    @Nullable
    public String notes;

    public Recipe() {
    }

    @Ignore
    public Recipe(@NonNull String name, int portions, double extraCosts, double marginPercent,
                  @Nullable String notes) {
        this.name = name;
        this.portions = portions;
        this.extraCosts = extraCosts;
        this.marginPercent = marginPercent;
        this.notes = notes;
    }
}
