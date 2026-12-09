package com.eyagassab.patipro.ui.ingredients;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.eyagassab.patipro.data.entity.Ingredient;
import com.eyagassab.patipro.data.repository.PatisserieRepository;

import java.util.List;

/** ViewModel de la liste et du formulaire des ingrédients. */
public class IngredientsViewModel extends AndroidViewModel {

    private final PatisserieRepository repository;
    private final LiveData<List<Ingredient>> ingredients;
    /** Vrai une fois le formulaire rempli avec l'ingrédient à modifier (pas de re-remplissage après rotation). */
    private boolean formFilled;

    public IngredientsViewModel(@NonNull Application application) {
        super(application);
        repository = PatisserieRepository.getInstance(application);
        ingredients = repository.getIngredients();
    }

    public LiveData<List<Ingredient>> getIngredients() {
        return ingredients;
    }

    public LiveData<Ingredient> getIngredient(long id) {
        return repository.getIngredient(id);
    }

    public boolean isFormFilled() {
        return formFilled;
    }

    public void setFormFilled() {
        formFilled = true;
    }

    /** @see PatisserieRepository#saveIngredient */
    public void save(Ingredient ingredient, PatisserieRepository.ResultCallback<Boolean> callback) {
        repository.saveIngredient(ingredient, callback);
    }

    /** @see PatisserieRepository#deleteIngredient */
    public void delete(Ingredient ingredient, PatisserieRepository.ResultCallback<Integer> callback) {
        repository.deleteIngredient(ingredient, callback);
    }
}
