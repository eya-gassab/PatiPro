package com.eyagassab.patipro.ui.recipes;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.eyagassab.patipro.data.model.RecipeWithCost;
import com.eyagassab.patipro.data.repository.PatisserieRepository;

import java.util.List;

/** ViewModel de la liste des recettes, avec leurs coûts calculés à la volée. */
public class RecipesViewModel extends AndroidViewModel {

    private final LiveData<List<RecipeWithCost>> recipes;

    public RecipesViewModel(@NonNull Application application) {
        super(application);
        recipes = PatisserieRepository.getInstance(application).getRecipesWithCost();
    }

    public LiveData<List<RecipeWithCost>> getRecipes() {
        return recipes;
    }
}
