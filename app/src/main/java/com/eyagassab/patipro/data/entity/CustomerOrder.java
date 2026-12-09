package com.eyagassab.patipro.data.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Commande d'une cliente (nommée ainsi car {@code ORDER} est un mot réservé SQL).
 * Une recette liée à des commandes ne peut pas être supprimée.
 */
@Entity(tableName = "orders",
        foreignKeys = @ForeignKey(entity = Recipe.class, parentColumns = "id", childColumns = "recipeId",
                onDelete = ForeignKey.RESTRICT),
        indices = {@Index("recipeId"), @Index("deliveryDate")})
public class CustomerOrder {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String clientName = "";

    @Nullable
    public String clientPhone;

    public long recipeId;

    /** Nombre de gâteaux (≥ 1). */
    public int quantity = 1;

    /** Date de livraison : timestamp du début de la journée. */
    public long deliveryDate;

    /** Prix total convenu en DT. */
    public double salePrice;

    /** Acompte / montant déjà encaissé en DT (0 ≤ amountPaid ≤ salePrice). */
    public double amountPaid;

    @NonNull
    public OrderStatus status = OrderStatus.A_PREPARER;

    /** Date de création (timestamp). */
    public long createdAt;
}
