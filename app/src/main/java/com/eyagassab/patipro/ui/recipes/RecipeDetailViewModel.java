package com.eyagassab.patipro.ui.recipes;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.eyagassab.patipro.data.entity.Recipe;
import com.eyagassab.patipro.data.model.RecipeIngredientDetail;
import com.eyagassab.patipro.data.model.RecipeWithCost;
import com.eyagassab.patipro.data.repository.PatisserieRepository;

import java.util.List;

/** ViewModel du détail d'une recette : coûts recalculés dès qu'un prix d'ingrédient change. */
public class RecipeDetailViewModel extends AndroidViewModel {

    /** Recette, ses coûts et ses lignes d'ingrédients ; {@code cost} est null si la recette n'existe plus. */
    public static final class Detail {
        @Nullable
        public final RecipeWithCost cost;
        @NonNull
        public final List<RecipeIngredientDetail> lines;

        Detail(@Nullable RecipeWithCost cost, @NonNull List<RecipeIngredientDetail> lines) {
            this.cost = cost;
            this.lines = lines;
        }
    }

    private final PatisserieRepository repository;
    private MediatorLiveData<Detail> detail;
    private Recipe recipe;

    public RecipeDetailViewModel(@NonNull Application application) {
        super(application);
        repository = PatisserieRepository.getInstance(application);
    }

    public LiveData<Detail> getDetail(long recipeId) {
        if (detail == null) {
            detail = new MediatorLiveData<>();
            LiveData<Recipe> recipeSource = repository.getRecipe(recipeId);
            LiveData<List<RecipeIngredientDetail>> linesSource = repository.getRecipeLines(recipeId);
            boolean[] recipeLoaded = {false};
            Runnable combine = () -> {
                List<RecipeIngredientDetail> lines = linesSource.getValue();
                if (recipeLoaded[0] && lines != null) {
                    recipe = recipeSource.getValue();
                    detail.setValue(new Detail(recipe == null ? null : new RecipeWithCost(recipe, lines), lines));
                }
            };
            detail.addSource(recipeSource, value -> {
                recipeLoaded[0] = true;
                combine.run();
            });
            detail.addSource(linesSource, value -> combine.run());
        }
        return detail;
    }

    /**
     * Supprime la recette affichée si aucune commande n'y est liée.
     *
     * @see PatisserieRepository#deleteRecipe
     */
    public void delete(PatisserieRepository.ResultCallback<Integer> callback) {
        if (recipe != null) {
            repository.deleteRecipe(recipe, callback);
        }
    }
}
