package com.eyagassab.patipro.ui.recipes;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.eyagassab.patipro.data.entity.Ingredient;
import com.eyagassab.patipro.data.entity.Recipe;
import com.eyagassab.patipro.data.entity.RecipeIngredient;
import com.eyagassab.patipro.data.model.RecipeIngredientDetail;
import com.eyagassab.patipro.data.repository.PatisserieRepository;
import com.eyagassab.patipro.util.QuantityFormat;

import java.util.ArrayList;
import java.util.List;

/**
 * ViewModel du formulaire recette. Il conserve la liste dynamique des lignes d'ingrédients
 * en cours de saisie, pour qu'elle survive à la rotation de l'écran.
 */
public class RecipeFormViewModel extends AndroidViewModel {

    /** Ligne d'ingrédient en cours de saisie (ingrédient choisi + quantité telle que tapée). */
    public static final class Line {
        /** 0 tant qu'aucun ingrédient n'est choisi. */
        public long ingredientId;
        @NonNull
        public String quantityText = "";
    }

    /** Recette à modifier et ses lignes ; {@code recipe} est null si elle n'existe plus. */
    public static final class EditData {
        @Nullable
        public final Recipe recipe;
        @NonNull
        public final List<RecipeIngredientDetail> lines;

        EditData(@Nullable Recipe recipe, @NonNull List<RecipeIngredientDetail> lines) {
            this.recipe = recipe;
            this.lines = lines;
        }
    }

    private final PatisserieRepository repository;
    private final LiveData<List<Ingredient>> ingredients;
    private final List<Line> lines = new ArrayList<>();
    private MediatorLiveData<EditData> editData;
    private boolean formFilled;

    public RecipeFormViewModel(@NonNull Application application) {
        super(application);
        repository = PatisserieRepository.getInstance(application);
        ingredients = repository.getIngredients();
    }

    /** Ingrédients proposés dans les menus déroulants. */
    public LiveData<List<Ingredient>> getIngredients() {
        return ingredients;
    }

    /** Lignes d'ingrédients du formulaire (modifiées directement par l'écran). */
    public List<Line> getLines() {
        return lines;
    }

    public Line addLine() {
        Line line = new Line();
        lines.add(line);
        return line;
    }

    /** Recette à modifier, émise une fois la recette et ses lignes chargées. */
    public LiveData<EditData> getEditData(long recipeId) {
        if (editData == null) {
            editData = new MediatorLiveData<>();
            LiveData<Recipe> recipeSource = repository.getRecipe(recipeId);
            LiveData<List<RecipeIngredientDetail>> linesSource = repository.getRecipeLines(recipeId);
            boolean[] recipeLoaded = {false};
            Runnable combine = () -> {
                if (recipeLoaded[0] && linesSource.getValue() != null) {
                    editData.setValue(new EditData(recipeSource.getValue(), linesSource.getValue()));
                }
            };
            editData.addSource(recipeSource, value -> {
                recipeLoaded[0] = true;
                combine.run();
            });
            editData.addSource(linesSource, value -> combine.run());
        }
        return editData;
    }

    public boolean isFormFilled() {
        return formFilled;
    }

    /** Remplit les lignes avec celles de la recette à modifier (une seule fois). */
    public void fillLines(List<RecipeIngredientDetail> recipeLines) {
        lines.clear();
        for (RecipeIngredientDetail detail : recipeLines) {
            Line line = new Line();
            line.ingredientId = detail.ingredientId;
            line.quantityText = QuantityFormat.forInput(detail.quantity);
            lines.add(line);
        }
        formFilled = true;
    }

    /** @see PatisserieRepository#saveRecipe */
    public void save(Recipe recipe, List<RecipeIngredient> recipeLines,
                     PatisserieRepository.ResultCallback<Long> callback) {
        repository.saveRecipe(recipe, recipeLines, callback);
    }
}
