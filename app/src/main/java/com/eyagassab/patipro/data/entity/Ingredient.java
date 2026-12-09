package com.eyagassab.patipro.data.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Ingrédient acheté par paquet. Le coût unitaire vaut {@code packPrice / packQuantity}.
 * Le nom est unique sans tenir compte de la casse (colonne en collation NOCASE).
 */
@Entity(tableName = "ingredients", indices = {@Index(value = "name", unique = true)})
public class Ingredient {

    public static final String UNIT_GRAM = "g";
    public static final String UNIT_ML = "ml";
    public static final String UNIT_PIECE = "pièce";

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    @ColumnInfo(collate = ColumnInfo.NOCASE)
    public String name = "";

    /** {@link #UNIT_GRAM}, {@link #UNIT_ML} ou {@link #UNIT_PIECE}. */
    @NonNull
    public String unit = UNIT_GRAM;

    /** Quantité contenue dans le paquet acheté, exprimée dans {@link #unit}. */
    public double packQuantity;

    /** Prix du paquet en DT. */
    public double packPrice;

    public Ingredient() {
    }

    @Ignore
    public Ingredient(@NonNull String name, @NonNull String unit, double packQuantity, double packPrice) {
        this.name = name;
        this.unit = unit;
        this.packQuantity = packQuantity;
        this.packPrice = packPrice;
    }
}
