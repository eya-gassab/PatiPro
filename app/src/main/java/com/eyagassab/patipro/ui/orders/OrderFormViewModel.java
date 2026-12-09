package com.eyagassab.patipro.ui.orders;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.eyagassab.patipro.data.entity.CustomerOrder;
import com.eyagassab.patipro.data.model.RecipeWithCost;
import com.eyagassab.patipro.data.repository.PatisserieRepository;
import com.eyagassab.patipro.util.DateFormat;

import java.util.List;

/**
 * ViewModel du formulaire commande. Il garde ce que les champs texte ne conservent pas
 * eux-mêmes lors d'une rotation : recette choisie, date de livraison, prix pré-rempli.
 */
public class OrderFormViewModel extends AndroidViewModel {

    private final PatisserieRepository repository;
    private final LiveData<List<RecipeWithCost>> recipes;
    private LiveData<CustomerOrder> order;

    private long recipeId;
    /** Par défaut, livraison le lendemain. */
    private long deliveryDate = DateFormat.addDays(DateFormat.today(), 1);
    /** Dernier prix écrit automatiquement ; s'il diffère du champ, le prix a été saisi à la main. */
    @Nullable
    private String autoPriceText;
    private boolean formFilled;

    public OrderFormViewModel(@NonNull Application application) {
        super(application);
        repository = PatisserieRepository.getInstance(application);
        recipes = repository.getRecipesWithCost();
    }

    /** Recettes avec leur coût actuel, pour le menu déroulant et les calculs en direct. */
    public LiveData<List<RecipeWithCost>> getRecipes() {
        return recipes;
    }

    public LiveData<CustomerOrder> getOrder(long id) {
        if (order == null) {
            order = repository.getOrder(id);
        }
        return order;
    }

    public long getRecipeId() {
        return recipeId;
    }

    public void setRecipeId(long recipeId) {
        this.recipeId = recipeId;
    }

    public long getDeliveryDate() {
        return deliveryDate;
    }

    public void setDeliveryDate(long deliveryDate) {
        this.deliveryDate = deliveryDate;
    }

    @Nullable
    public String getAutoPriceText() {
        return autoPriceText;
    }

    public void setAutoPriceText(@Nullable String autoPriceText) {
        this.autoPriceText = autoPriceText;
    }

    public boolean isFormFilled() {
        return formFilled;
    }

    public void setFormFilled() {
        formFilled = true;
    }

    /** @see PatisserieRepository#saveOrder */
    public void save(CustomerOrder customerOrder, PatisserieRepository.ResultCallback<Long> callback) {
        repository.saveOrder(customerOrder, callback);
    }

    public void delete(CustomerOrder customerOrder) {
        repository.deleteOrder(customerOrder);
    }
}
